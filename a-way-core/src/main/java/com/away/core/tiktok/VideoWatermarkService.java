package com.away.core.tiktok;

import com.away.core.auth.League;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class VideoWatermarkService {

    private final TikTokProperties properties;
    private final TikTokLeagueRepository leagues;
    private final String secretosDir;

    public VideoWatermarkService(
            TikTokProperties properties,
            TikTokLeagueRepository leagues,
            @Value("${app.secretos.directorio}") String secretosDir) {
        this.properties = properties;
        this.leagues = leagues;
        this.secretosDir = secretosDir;
    }

    public Path estampar(UUID leagueId, Path videoOrigen) throws IOException, InterruptedException {
        League league = leagues.findById(leagueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        byte[] logo = league.getLogo();
        if (logo == null || logo.length == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La liga no tiene logo para estampar en el video");
        }

        Path workRoot = resolverWorkDir();
        Files.createDirectories(workRoot);
        Path jobDir = Files.createDirectories(workRoot.resolve(UUID.randomUUID().toString()));

        String logoExt = extensionLogo(league.getLogoContentType());
        Path logoPath = jobDir.resolve("logo" + logoExt);
        Files.write(logoPath, logo);

        String videoName = videoOrigen.getFileName().toString();
        Path videoInJob = jobDir.resolve("input-" + videoName);
        Files.copy(videoOrigen, videoInJob, StandardCopyOption.REPLACE_EXISTING);

        String outName = stripExtension(videoName) + "-away.mp4";
        Path salida = jobDir.resolve(outName);

        int margin = Math.max(0, properties.getWatermarkMargin());
        double pct = properties.getWatermarkHeightPct() <= 0 ? 0.24 : properties.getWatermarkHeightPct();
        // Escala al % del alto; píxeles del logo quedan totalmente opacos (sin alpha parcial).
        String filter = String.format(Locale.US,
                "[1:v][0:v]scale2ref=w=oh*mdar:h=ih*%.4f[logo][base];"
                        + "[logo]format=rgba,geq=r='r(X,Y)':g='g(X,Y)':b='b(X,Y)':a='if(gt(alpha(X,Y)\\,0)\\,255\\,0)'[logoopaco];"
                        + "[base][logoopaco]overlay=%d:%d",
                pct, margin, margin);

        if (properties.isDockerExecMode()) {
            return estamparConDockerExec(jobDir, videoInJob, logoPath, salida, filter);
        }
        return estamparLocal(videoInJob, logoPath, salida, filter);
    }

    private Path estamparConDockerExec(
            Path jobDir,
            Path videoInJob,
            Path logoPath,
            Path salida,
            String filter) throws IOException, InterruptedException {
        String container = properties.getFfmpegContainer();
        if (container == null || container.trim().isEmpty()) {
            container = "away-ffmpeg";
        }
        String containerRoot = properties.getContainerWorkDir();
        if (containerRoot == null || containerRoot.trim().isEmpty()) {
            containerRoot = "/away-data/tiktok-work";
        }
        String jobName = jobDir.getFileName().toString();
        String cVideo = toPosix(containerRoot, jobName, videoInJob.getFileName().toString());
        String cLogo = toPosix(containerRoot, jobName, logoPath.getFileName().toString());
        String cOut = toPosix(containerRoot, jobName, salida.getFileName().toString());

        List<String> comando = new ArrayList<String>();
        comando.add(blankTo(properties.getDockerPath(), "docker"));
        comando.add("exec");
        comando.add(container.trim());
        comando.add("ffmpeg");
        comando.add("-y");
        comando.add("-i");
        comando.add(cVideo);
        comando.add("-i");
        comando.add(cLogo);
        comando.add("-filter_complex");
        comando.add(filter);
        comando.add("-c:a");
        comando.add("copy");
        comando.add(cOut);

        String log = ejecutar(comando);
        if (!Files.isRegularFile(salida)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "ffmpeg (docker exec " + container + ") no generó el video. "
                            + "Levanta el servicio con do_docker_up_away o do_vite_maven_up_away "
                            + "(contenedor away-ffmpeg). Detalle: " + recortar(log));
        }
        return salida;
    }

    private Path estamparLocal(Path videoInJob, Path logoPath, Path salida, String filter)
            throws IOException, InterruptedException {
        List<String> comando = new ArrayList<String>();
        comando.add(blankTo(properties.getFfmpegPath(), "ffmpeg"));
        comando.add("-y");
        comando.add("-i");
        comando.add(videoInJob.toAbsolutePath().toString());
        comando.add("-i");
        comando.add(logoPath.toAbsolutePath().toString());
        comando.add("-filter_complex");
        comando.add(filter);
        comando.add("-c:a");
        comando.add("copy");
        comando.add(salida.toAbsolutePath().toString());

        String log = ejecutar(comando);
        if (!Files.isRegularFile(salida)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "ffmpeg no pudo estampar el logo: " + recortar(log));
        }
        return salida;
    }

    private String ejecutar(List<String> comando) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(comando);
        builder.redirectErrorStream(true);
        Process process;
        try {
            process = builder.start();
        } catch (IOException ex) {
            if (properties.isDockerExecMode()) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "No se pudo ejecutar docker exec hacia "
                                + blankTo(properties.getFfmpegContainer(), "away-ffmpeg")
                                + ". Comprueba Docker Desktop y levanta con do_docker_up_away o "
                                + "do_vite_maven_up_away. " + recortar(ex.getMessage()),
                        ex);
            }
            throw ex;
        }
        String log = new String(process.getInputStream().readAllBytes());
        boolean finished = process.waitFor(30, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "ffmpeg excedió el tiempo de espera al estampar el logo");
        }
        if (process.exitValue() != 0) {
            String hint = properties.isDockerExecMode()
                    ? " Levanta away-ffmpeg con do_docker_up_away o do_vite_maven_up_away."
                    : "";
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "ffmpeg no pudo estampar el logo:" + hint + " " + recortar(log));
        }
        return log;
    }

    private Path resolverWorkDir() {
        String configured = properties.getWorkDir();
        if (configured != null && !configured.trim().isEmpty()) {
            return Path.of(configured.trim());
        }
        return Path.of(secretosDir, "tiktok-work");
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

    private static String toPosix(String root, String job, String file) {
        String base = root.replace('\\', '/');
        if (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/" + job + "/" + file;
    }

    private static String blankTo(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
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
