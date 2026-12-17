package com.away.core.tiktok;

import com.away.core.auth.League;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class VideoWatermarkService {

    private final TikTokProperties properties;
    private final TikTokLeagueRepository leagues;

    public VideoWatermarkService(TikTokProperties properties, TikTokLeagueRepository leagues) {
        this.properties = properties;
        this.leagues = leagues;
    }

    public Path estampar(UUID leagueId, Path videoOrigen) throws IOException, InterruptedException {
        League league = leagues.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        byte[] logo = league.getLogo();
        if (logo == null || logo.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La liga no tiene logo para estampar en el video");
        }

        Path tempDir = Files.createTempDirectory("away-tiktok-");
        String extension = extensionLogo(league.getLogoContentType());
        Path logoPath = tempDir.resolve("logo" + extension);
        Files.write(logoPath, logo);

        String outName = stripExtension(videoOrigen.getFileName().toString()) + "-away.mp4";
        Path salida = tempDir.resolve(outName);

        int margin = Math.max(0, properties.getWatermarkMargin());
        double pct = properties.getWatermarkHeightPct() <= 0 ? 0.12 : properties.getWatermarkHeightPct();
        // scale2ref: escala el logo (input 1) usando la altura del video (input 0)
        String filter = String.format(Locale.US,
                "[1:v][0:v]scale2ref=w=oh*mdar:h=ih*%.4f[logo][base];[base][logo]overlay=%d:%d",
                pct, margin, margin);

        List<String> comando = new ArrayList<String>();
        comando.add(properties.getFfmpegPath());
        comando.add("-y");
        comando.add("-i");
        comando.add(videoOrigen.toAbsolutePath().toString());
        comando.add("-i");
        comando.add(logoPath.toAbsolutePath().toString());
        comando.add("-filter_complex");
        comando.add(filter);
        comando.add("-c:a");
        comando.add("copy");
        comando.add(salida.toAbsolutePath().toString());

        ProcessBuilder builder = new ProcessBuilder(comando);
        builder.redirectErrorStream(true);
        Process process = builder.start();
        String log = new String(process.getInputStream().readAllBytes());
        boolean finished = process.waitFor(30, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "ffmpeg excedió el tiempo de espera al estampar el logo");
        }
        if (process.exitValue() != 0 || !Files.isRegularFile(salida)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "ffmpeg no pudo estampar el logo: " + recortar(log));
        }
        return salida;
    }

    public void limpiarTemp(Path archivoEstampado) {
        if (archivoEstampado == null) {
            return;
        }
        try {
            Path dir = archivoEstampado.getParent();
            Files.deleteIfExists(archivoEstampado);
            if (dir != null) {
                try (java.util.stream.Stream<Path> stream = Files.list(dir)) {
                    stream.forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // best effort
                        }
                    });
                }
                Files.deleteIfExists(dir);
            }
        } catch (IOException ignored) {
            // best effort
        }
    }

    private static String extensionLogo(String contentType) {
        if (contentType == null) {
            return ".png";
        }
        String type = contentType.toLowerCase(Locale.ROOT);
        if (type.contains("jpeg") || type.contains("jpg")) {
            return ".jpg";
        }
        if (type.contains("webp")) {
            return ".webp";
        }
        if (type.contains("gif")) {
            return ".gif";
        }
        return ".png";
    }

    private static String stripExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim();
        return limpio.length() > 400 ? limpio.substring(limpio.length() - 400) : limpio;
    }
}
