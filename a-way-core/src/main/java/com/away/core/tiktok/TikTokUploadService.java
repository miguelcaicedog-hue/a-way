package com.away.core.tiktok;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class TikTokUploadService {

    private static final long CHUNK_LIMIT = 64L * 1024L * 1024L;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public ResultadoSubida subirBorrador(String accessToken, Path video) throws IOException, InterruptedException {
        long size = Files.size(video);
        if (size <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El video está vacío");
        }

        long chunkSize = size <= CHUNK_LIMIT ? size : CHUNK_LIMIT;
        long totalChunks = (size + chunkSize - 1) / chunkSize;

        Map<String, Object> source = new HashMap<String, Object>();
        source.put("source", "FILE_UPLOAD");
        source.put("video_size", size);
        source.put("chunk_size", chunkSize);
        source.put("total_chunk_count", totalChunks);
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("source_info", source);

        HttpRequest init = HttpRequest.newBuilder()
                .uri(URI.create("https://open.tiktokapis.com/v2/post/publish/inbox/video/init/"))
                .timeout(Duration.ofMinutes(2))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> initResponse = http.send(init, HttpResponse.BodyHandlers.ofString());
        JsonNode initJson = mapper.readTree(initResponse.body());
        asegurarOk(initJson, "No se pudo iniciar la subida a TikTok");

        String publishId = text(initJson, "data", "publish_id");
        String uploadUrl = text(initJson, "data", "upload_url");
        if (publishId == null || uploadUrl == null) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "TikTok no devolvió publish_id/upload_url");
        }

        byte[] bytes = Files.readAllBytes(video);
        long offset = 0;
        int chunkIndex = 0;
        while (offset < size) {
            int endExclusive = (int) Math.min(offset + chunkSize, size);
            byte[] chunk = new byte[endExclusive - (int) offset];
            System.arraycopy(bytes, (int) offset, chunk, 0, chunk.length);
            String range = "bytes " + offset + "-" + (endExclusive - 1) + "/" + size;

            // Content-Length lo pone HttpClient solo; no se puede fijar a mano (restricted header).
            HttpRequest put = HttpRequest.newBuilder()
                    .uri(URI.create(uploadUrl))
                    .timeout(Duration.ofMinutes(10))
                    .header("Content-Type", "video/mp4")
                    .header("Content-Range", range)
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(chunk))
                    .build();
            HttpResponse<String> putResponse = http.send(put, HttpResponse.BodyHandlers.ofString());
            int code = putResponse.statusCode();
            if (code != 200 && code != 201 && code != 206) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Error al subir el archivo a TikTok (HTTP " + code + "): " + recortar(putResponse.body()));
            }
            offset = endExclusive;
            chunkIndex++;
            if (chunkIndex > totalChunks + 1) {
                break;
            }
        }

        String estadoRemoto = esperarProcesado(accessToken, publishId);
        return new ResultadoSubida(publishId, estadoRemoto);
    }

    public EstadoRemoto consultarEstado(String accessToken, String publishId) throws IOException, InterruptedException {
        Map<String, Object> body = new HashMap<String, Object>();
        body.put("publish_id", publishId);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://open.tiktokapis.com/v2/post/publish/status/fetch/"))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = mapper.readTree(response.body());
        String code = text(json, "error", "code");
        String detail = text(json, "error", "message");
        if (code != null && !"ok".equalsIgnoreCase(code)) {
            if (parecePublishIdInaccesible(code, detail)) {
                return new EstadoRemoto("NOT_FOUND", detail == null || detail.isEmpty() ? code : detail);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo consultar el estado en TikTok"
                            + (detail == null || detail.isEmpty() ? " (" + code + ")" : ": " + detail));
        }
        String status = text(json, "data", "status");
        String fail = text(json, "data", "fail_reason");
        return new EstadoRemoto(status, fail);
    }

    /** publish_id ya no existe / borrador eliminado en TikTok. */
    static boolean parecePublishIdInaccesible(String code, String detail) {
        String c = code == null ? "" : code.toLowerCase();
        String d = detail == null ? "" : detail.toLowerCase();
        if (c.contains("not_found") || c.contains("invalid_publish") || c.contains("publish_id")) {
            return true;
        }
        return d.contains("not found")
                || d.contains("does not exist")
                || d.contains("invalid publish")
                || d.contains("publish_id")
                || d.contains("no longer")
                || d.contains("deleted");
    }

    private String esperarProcesado(String accessToken, String publishId) throws IOException, InterruptedException {
        for (int i = 0; i < 40; i++) {
            EstadoRemoto remoto = consultarEstado(accessToken, publishId);
            String status = remoto.getStatus();
            if ("PUBLISH_COMPLETE".equals(status) || "SEND_TO_USER_INBOX".equals(status)) {
                return status;
            }
            if ("FAILED".equals(status)) {
                String fail = remoto.getFailReason();
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "TikTok rechazó el video" + (fail == null ? "" : ": " + fail));
            }
            Thread.sleep(3000L);
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "TikTok no terminó de procesar el video a tiempo");
    }

    public static final class ResultadoSubida {
        private final String publishId;
        private final String estadoRemoto;

        public ResultadoSubida(String publishId, String estadoRemoto) {
            this.publishId = publishId;
            this.estadoRemoto = estadoRemoto;
        }

        public String getPublishId() {
            return publishId;
        }

        public String getEstadoRemoto() {
            return estadoRemoto;
        }
    }

    public static final class EstadoRemoto {
        private final String status;
        private final String failReason;

        public EstadoRemoto(String status, String failReason) {
            this.status = status;
            this.failReason = failReason;
        }

        public String getStatus() {
            return status;
        }

        public String getFailReason() {
            return failReason;
        }
    }

    private void asegurarOk(JsonNode json, String mensaje) {
        String code = text(json, "error", "code");
        if (code == null || "ok".equalsIgnoreCase(code)) {
            return;
        }
        String detail = text(json, "error", "message");
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                mensaje + (detail == null || detail.isEmpty() ? " (" + code + ")" : ": " + detail));
    }

    private static String text(JsonNode root, String... path) {
        JsonNode node = root;
        for (String key : path) {
            if (node == null) {
                return null;
            }
            node = node.get(key);
        }
        return node == null || node.isNull() ? null : node.asText();
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim();
        return limpio.length() > 300 ? limpio.substring(0, 300) : limpio;
    }
}
