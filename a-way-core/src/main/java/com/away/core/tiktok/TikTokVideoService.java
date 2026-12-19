package com.away.core.tiktok;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TikTokVideoService {

    private static final Set<String> EXTENSIONES = new HashSet<String>(Arrays.asList(
            ".mp4", ".mov", ".webm", ".mkv", ".m4v", ".avi"
    ));
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final TikTokVideoColaRepository cola;
    private final TikTokCargaRepository cargas;
    private final TikTokTrabajoEnvioRepository trabajos;
    private final TikTokAccess access;
    private final TikTokProperties properties;
    private final TikTokOAuthService oauth;
    private final VideoWatermarkService watermark;
    private final TikTokUploadService upload;

    public TikTokVideoService(TikTokVideoColaRepository cola,
                              TikTokCargaRepository cargas,
                              TikTokTrabajoEnvioRepository trabajos,
                              TikTokAccess access,
                              TikTokProperties properties,
                              TikTokOAuthService oauth,
                              VideoWatermarkService watermark,
                              TikTokUploadService upload) {
        this.cola = cola;
        this.cargas = cargas;
        this.trabajos = trabajos;
        this.access = access;
        this.properties = properties;
        this.oauth = oauth;
        this.watermark = watermark;
        this.upload = upload;
    }

    @Transactional(readOnly = true)
    public List<TikTokViews.CargaView> listarCargas(UUID leagueId, UUID editionId) {
        access.assertRead(leagueId);
        access.editionOfLeague(editionId, leagueId);
        return cargas.listarPorLigaYEdicion(leagueId, editionId).stream()
                .map(this::vistaCarga)
                .collect(Collectors.toList());
    }

    @Transactional
    public TikTokViews.CargaView crearCarga(TikTokViews.CargaCreateRequest request) {
        UUID leagueId = request.getLeagueId();
        UUID editionId = request.getEditionId();
        access.assertWrite(leagueId);
        access.league(leagueId);
        access.editionOfLeague(editionId, leagueId);

        String descripcion = request.getDescripcion() == null ? "" : request.getDescripcion().trim();
        if (descripcion.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La descripción de la carga es obligatoria");
        }

        String usuario = access.usuario();
        TikTokCarga carga = new TikTokCarga();
        carga.setId(UUID.randomUUID());
        carga.setIdLiga(leagueId);
        carga.setIdEdicion(editionId);
        carga.setDescripcion(descripcion);
        carga.setEstado("ACTIVO");
        access.auditarNuevo(carga, usuario);
        return vistaCarga(cargas.save(carga));
    }

    @Transactional
    public TikTokViews.CargaView actualizarDescripcionCarga(UUID id, TikTokViews.DescripcionRequest request) {
        TikTokCarga carga = carga(id);
        access.assertWrite(carga.getIdLiga());
        String texto = request.getDescripcion() == null ? "" : request.getDescripcion().trim();
        if (texto.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La descripción de la carga es obligatoria");
        }
        String usuario = access.usuario();
        carga.setDescripcion(texto);
        access.auditar(carga, usuario);
        cargas.save(carga);
        for (TikTokVideoCola fila : cola.listarPorCarga(carga.getId())) {
            fila.setDescripcion(texto);
            access.auditar(fila, usuario);
            cola.save(fila);
        }
        return vistaCarga(carga);
    }

    @Transactional
    public void eliminarCarga(UUID id) {
        TikTokCarga carga = carga(id);
        access.assertWrite(carga.getIdLiga());
        if ("INACTIVO".equals(carga.getEstado())) {
            return;
        }
        String usuario = access.usuario();
        carga.setEstado("INACTIVO");
        access.auditar(carga, usuario);
        cargas.save(carga);
        // Libera el hash: los videos quedan ELIMINADO y pueden reescanearse en otra carga.
        for (TikTokVideoCola fila : cola.listarPorCarga(carga.getId())) {
            fila.setEstado("ELIMINADO");
            access.auditar(fila, usuario);
            cola.save(fila);
        }
        trabajos.findActivoPorCarga(carga.getId()).ifPresent(trabajo -> {
            trabajo.setEstadoTrabajo("CANCELADO");
            trabajo.setFechaFin(OffsetDateTime.now());
            trabajo.setMensaje("Cancelado al inactivar la carga");
            access.auditar(trabajo, usuario);
            trabajos.save(trabajo);
        });
    }

    @Transactional(readOnly = true)
    public List<TikTokViews.VideoView> listar(UUID leagueId) {
        access.assertRead(leagueId);
        return cola.listarPorLiga(leagueId).stream().map(this::vista).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TikTokViews.CuposView cupos(UUID leagueId) {
        access.assertRead(leagueId);
        int limite = Math.max(1, properties.getMaxPendingDrafts());
        int enBorrador = (int) cola.countByIdLigaAndEstadoTiktokAndEstado(leagueId, "EN_BORRADOR", "ACTIVO");
        long pendientes = cola.listarPorLiga(leagueId).stream()
                .filter(v -> esReenviable(v.getEstadoTiktok()))
                .count();
        return new TikTokViews.CuposView(enBorrador, limite, Math.max(0, limite - enBorrador), pendientes);
    }

    @Transactional
    public TikTokViews.CargaView escanear(TikTokViews.EscaneoRequest request) {
        TikTokCarga carga = carga(request.getIdCarga());
        access.assertWrite(carga.getIdLiga());
        if (!"ACTIVO".equals(carga.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se puede escanear una carga activa");
        }
        if (carga.getDescripcion() == null || carga.getDescripcion().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Asigna una descripción a la carga antes de escanear");
        }

        Path carpeta = Paths.get(request.getRuta().trim());
        if (!Files.isDirectory(carpeta)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La ruta no es una carpeta válida");
        }

        String usuario = access.usuario();
        String rutaAbsCarpeta = carpeta.toAbsolutePath().normalize().toString();
        int nuevos = 0;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(carpeta)) {
            for (Path archivo : stream) {
                if (!Files.isRegularFile(archivo) || !esVideo(archivo)) {
                    continue;
                }
                String hash = sha256(archivo);
                long size = Files.size(archivo);
                String nombre = archivo.getFileName().toString();
                String rutaAbs = archivo.toAbsolutePath().normalize().toString();

                TikTokVideoCola existente = cola
                        .findByIdLigaAndIdEdicionAndHashArchivoAndEstadoNot(
                                carga.getIdLiga(), carga.getIdEdicion(), hash, "ELIMINADO")
                        .orElse(null);
                if (existente != null) {
                    if (videoDeCargaInactiva(existente)) {
                        existente.setEstado("ELIMINADO");
                        access.auditar(existente, usuario);
                        cola.save(existente);
                    } else {
                        access.auditar(existente, usuario);
                        existente.setNombreArchivo(nombre);
                        existente.setRutaArchivo(rutaAbs);
                        existente.setTamanoBytes(size);
                        cola.save(existente);
                        continue;
                    }
                }

                TikTokVideoCola fila = new TikTokVideoCola();
                fila.setId(UUID.randomUUID());
                fila.setIdLiga(carga.getIdLiga());
                fila.setIdEdicion(carga.getIdEdicion());
                fila.setIdTiktokCarga(carga.getId());
                fila.setHashArchivo(hash);
                fila.setNombreArchivo(nombre);
                fila.setRutaArchivo(rutaAbs);
                fila.setTamanoBytes(size);
                fila.setEstadoTiktok("PENDIENTE");
                fila.setEstado("ACTIVO");
                fila.setDescripcion(carga.getDescripcion());
                access.auditarNuevo(fila, usuario);
                cola.save(fila);
                nuevos++;
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No se pudo leer la carpeta: " + ex.getMessage());
        }

        if (nuevos == 0 && (carga.getRutaEscaneo() == null || carga.getRutaEscaneo().trim().isEmpty())) {
            // Primer escaneo sin archivos nuevos: igual guarda la ruta intentada.
        }
        carga.setRutaEscaneo(rutaAbsCarpeta);
        access.auditar(carga, usuario);
        cargas.save(carga);
        return vistaCarga(carga);
    }

    @Transactional
    public TikTokViews.VideoView actualizarDescripcion(UUID id, TikTokViews.DescripcionRequest request) {
        TikTokVideoCola fila = video(id);
        access.assertWrite(fila.getIdLiga());
        String texto = request.getDescripcion() == null ? "" : request.getDescripcion().trim();
        fila.setDescripcion(texto.isEmpty() ? null : texto);
        access.auditar(fila, access.usuario());
        return vista(cola.save(fila));
    }

    @Transactional
    public void eliminarVideo(UUID id) {
        TikTokVideoCola fila = video(id);
        access.assertWrite(fila.getIdLiga());
        fila.setEstado("ELIMINADO");
        access.auditar(fila, access.usuario());
        cola.save(fila);
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Resource> preview(UUID id) {
        TikTokVideoCola fila = video(id);
        access.assertRead(fila.getIdLiga());
        Path path = Paths.get(fila.getRutaArchivo());
        if (!Files.isRegularFile(path)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El archivo de video ya no existe en disco");
        }
        MediaType media = mediaType(path.getFileName().toString());
        return ResponseEntity.ok()
                .contentType(media)
                .header("Content-Disposition", "inline; filename=\"" + fila.getNombreArchivo() + "\"")
                .body(new FileSystemResource(path));
    }

    @Transactional
    public TikTokViews.EnvioResultadoView enviarUno(UUID id) {
        TikTokVideoCola fila = video(id);
        UUID leagueId = fila.getIdLiga();
        access.assertWrite(leagueId);
        if (!esReenviable(fila.getEstadoTiktok())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se pueden enviar videos pendientes, con error o eliminados en TikTok: "
                            + fila.getNombreArchivo());
        }

        int limite = Math.max(1, properties.getMaxPendingDrafts());
        int enBorrador = (int) cola.countByIdLigaAndEstadoTiktokAndEstado(leagueId, "EN_BORRADOR", "ACTIVO");
        if (enBorrador >= limite) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ya hay " + limite + " borradores pendientes en TikTok. Márcalos como publicados para liberar cupo.");
        }

        String accessToken = oauth.accessTokenVigente(leagueId);
        String usuario = access.usuario();
        Path estampado = null;
        try {
            Path origen = Paths.get(fila.getRutaArchivo());
            if (!Files.isRegularFile(origen)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No se encuentra el archivo: " + fila.getNombreArchivo());
            }
            estampado = watermark.estampar(leagueId, origen);
            TikTokUploadService.ResultadoSubida subida = upload.subirBorrador(accessToken, estampado);
            aplicarEstadoRemoto(fila, subida.getEstadoRemoto(), null);
            fila.setPublishId(subida.getPublishId());
            fila.setFechaEnvio(OffsetDateTime.now());
            if (!"FAILED".equals(subida.getEstadoRemoto())) {
                fila.setMensajeError(null);
            }
            access.auditar(fila, usuario);
            cola.save(fila);
            return new TikTokViews.EnvioResultadoView(fila.getId(), fila.getNombreArchivo(),
                    true, fila.getEstadoTiktok(), mensajeEnvio(fila.getEstadoRemotoTiktok()));
        } catch (Exception ex) {
            String mensaje = mensajeError(ex);
            fila.setEstadoTiktok("ERROR");
            fila.setEstadoRemotoTiktok("FAILED");
            fila.setMensajeError(mensaje);
            access.auditar(fila, usuario);
            cola.save(fila);
            return new TikTokViews.EnvioResultadoView(fila.getId(), fila.getNombreArchivo(),
                    false, fila.getEstadoTiktok(), mensaje);
        } finally {
            watermark.limpiarTemp(estampado);
        }
    }

    @Transactional
    public TikTokViews.CargaView sincronizarEstadosCarga(UUID idCarga) {
        TikTokCarga carga = carga(idCarga);
        access.assertWrite(carga.getIdLiga());
        String accessToken = oauth.accessTokenVigente(carga.getIdLiga());
        String usuario = access.usuario();
        for (TikTokVideoCola fila : cola.listarPorCarga(carga.getId())) {
            if (fila.getPublishId() == null || fila.getPublishId().trim().isEmpty()) {
                continue;
            }
            try {
                TikTokUploadService.EstadoRemoto remoto = upload.consultarEstado(accessToken, fila.getPublishId());
                aplicarEstadoRemoto(fila, remoto.getStatus(), remoto.getFailReason());
                access.auditar(fila, usuario);
                cola.save(fila);
            } catch (Exception ex) {
                String msg = mensajeError(ex);
                if ("EN_BORRADOR".equals(fila.getEstadoTiktok())
                        && TikTokUploadService.parecePublishIdInaccesible("", msg)) {
                    aplicarEstadoRemoto(fila, "NOT_FOUND", msg);
                } else {
                    fila.setMensajeError(msg);
                }
                access.auditar(fila, usuario);
                cola.save(fila);
            }
        }
        return vistaCarga(carga);
    }

    @Transactional
    public List<TikTokViews.EnvioResultadoView> enviar(TikTokViews.IdsRequest request) {
        if (request.getIds() == null || request.getIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona al menos un video");
        }
        List<TikTokVideoCola> seleccion = new ArrayList<TikTokVideoCola>();
        UUID leagueId = null;
        for (UUID id : request.getIds()) {
            TikTokVideoCola fila = video(id);
            if (leagueId == null) {
                leagueId = fila.getIdLiga();
                access.assertWrite(leagueId);
            } else if (!leagueId.equals(fila.getIdLiga())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Todos los videos deben ser de la misma liga");
            }
            if (!esReenviable(fila.getEstadoTiktok())) {
                continue;
            }
            seleccion.add(fila);
        }
        if (seleccion.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No hay videos pendientes para enviar");
        }

        seleccion.sort(Comparator
                .comparing(TikTokVideoCola::getFechaCreacion, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(TikTokVideoCola::getNombreArchivo, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

        int limite = Math.max(1, properties.getMaxPendingDrafts());
        int enBorrador = (int) cola.countByIdLigaAndEstadoTiktokAndEstado(leagueId, "EN_BORRADOR", "ACTIVO");
        int cupos = Math.max(0, limite - enBorrador);
        if (cupos <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Ya hay " + limite + " borradores pendientes en TikTok. Márcalos como publicados para liberar cupo.");
        }
        if (seleccion.size() > cupos) {
            seleccion = new ArrayList<TikTokVideoCola>(seleccion.subList(0, cupos));
        }

        List<TikTokViews.EnvioResultadoView> resultados = new ArrayList<TikTokViews.EnvioResultadoView>();
        for (TikTokVideoCola fila : seleccion) {
            resultados.add(enviarUno(fila.getId()));
            try {
                Thread.sleep(1200L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return resultados;
    }

    @Transactional
    public List<TikTokViews.VideoView> marcarPublicado(TikTokViews.IdsRequest request) {
        if (request.getIds() == null || request.getIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona al menos un video");
        }
        String usuario = access.usuario();
        List<TikTokViews.VideoView> out = new ArrayList<TikTokViews.VideoView>();
        for (UUID id : request.getIds()) {
            TikTokVideoCola fila = video(id);
            access.assertWrite(fila.getIdLiga());
            if (!"EN_BORRADOR".equals(fila.getEstadoTiktok())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Solo se pueden marcar videos en borrador: " + fila.getNombreArchivo());
            }
            fila.setEstadoTiktok("PUBLICADO_EN_APP");
            fila.setFechaPublicadoApp(OffsetDateTime.now());
            moverAPublicado(fila);
            access.auditar(fila, usuario);
            out.add(vista(cola.save(fila)));
        }
        return out;
    }

    private TikTokViews.CargaView vistaCarga(TikTokCarga carga) {
        List<TikTokViews.VideoView> videos = cola.listarPorCarga(carga.getId()).stream()
                .map(this::vista)
                .collect(Collectors.toList());
        return new TikTokViews.CargaView(
                carga.getId(),
                carga.getIdLiga(),
                carga.getIdEdicion(),
                carga.getDescripcion(),
                carga.getRutaEscaneo(),
                formatear(carga.getFechaCreacion()),
                carga.getEstado(),
                resumenDe(videos),
                videos
        );
    }

    private TikTokViews.VideoView vista(TikTokVideoCola fila) {
        boolean warning = "EN_BORRADOR".equals(fila.getEstadoTiktok())
                || "PUBLICADO_EN_APP".equals(fila.getEstadoTiktok())
                || fila.getFechaEnvio() != null;
        return new TikTokViews.VideoView(
                fila.getId(),
                fila.getIdLiga(),
                fila.getIdEdicion(),
                fila.getIdTiktokCarga(),
                fila.getNombreArchivo(),
                fila.getRutaArchivo(),
                fila.getHashArchivo(),
                fila.getDescripcion(),
                fila.getTamanoBytes(),
                fila.getEstadoTiktok(),
                fila.getEstadoRemotoTiktok(),
                etiquetaEstadoRemoto(fila.getEstadoRemotoTiktok()),
                fila.getPublishId(),
                fila.getMensajeError(),
                warning,
                formatear(fila.getFechaEnvio()),
                formatear(fila.getFechaPublicadoApp())
        );
    }

    private void aplicarEstadoRemoto(TikTokVideoCola fila, String status, String failReason) {
        if (status == null || status.trim().isEmpty()) {
            return;
        }
        if ("NOT_FOUND".equals(status)) {
            // Borrador eliminado en TikTok: libera cupo (ya no cuenta como EN_BORRADOR).
            if ("EN_BORRADOR".equals(fila.getEstadoTiktok()) || "ERROR".equals(fila.getEstadoTiktok())) {
                fila.setEstadoTiktok("ELIMINADO_EN_TIKTOK");
                fila.setEstadoRemotoTiktok("NOT_FOUND");
                fila.setMensajeError(failReason != null && !failReason.trim().isEmpty()
                        ? failReason.trim()
                        : "Eliminado de borradores TikTok (publish_id no encontrado)");
            }
            return;
        }
        fila.setEstadoRemotoTiktok(status.trim());
        if ("PUBLISH_COMPLETE".equals(status)) {
            fila.setEstadoTiktok("PUBLICADO_EN_APP");
            if (fila.getFechaPublicadoApp() == null) {
                fila.setFechaPublicadoApp(OffsetDateTime.now());
            }
            fila.setMensajeError(null);
            moverAPublicado(fila);
        } else if ("SEND_TO_USER_INBOX".equals(status)) {
            fila.setEstadoTiktok("EN_BORRADOR");
            fila.setMensajeError(null);
        } else if ("FAILED".equals(status)) {
            fila.setEstadoTiktok("ERROR");
            if (failReason != null && !failReason.trim().isEmpty()) {
                fila.setMensajeError(failReason.trim());
            }
        }
    }

    /**
     * Saca el archivo de la carpeta escaneada y lo deja en {@code <carpeta>/PUBLICADO}.
     * No revierte el estado publicado si el movimiento falla.
     */
    private void moverAPublicado(TikTokVideoCola fila) {
        String ruta = fila.getRutaArchivo();
        if (ruta == null || ruta.trim().isEmpty()) {
            fila.setMensajeError("No hay ruta de archivo para mover a PUBLICADO");
            return;
        }
        Path origen = Paths.get(ruta.trim()).toAbsolutePath().normalize();
        Path carpetaOrigen = origen.getParent();
        if (carpetaOrigen == null) {
            fila.setMensajeError("No se pudo determinar la carpeta del video para moverlo a PUBLICADO");
            return;
        }
        Path nombreCarpeta = carpetaOrigen.getFileName();
        if (nombreCarpeta != null && "PUBLICADO".equalsIgnoreCase(nombreCarpeta.toString())) {
            return;
        }
        if (!Files.isRegularFile(origen)) {
            fila.setMensajeError("El archivo de video ya no está en la ruta original; no se pudo mover a PUBLICADO");
            return;
        }
        try {
            Path carpetaPublicado = carpetaOrigen.resolve("PUBLICADO");
            Files.createDirectories(carpetaPublicado);
            Path destino = destinoUnico(carpetaPublicado, origen.getFileName().toString());
            Files.move(origen, destino);
            fila.setRutaArchivo(destino.toAbsolutePath().normalize().toString());
            fila.setNombreArchivo(destino.getFileName().toString());
        } catch (IOException ex) {
            fila.setMensajeError("No se pudo mover el video a PUBLICADO: " + ex.getMessage());
        }
    }

    private static Path destinoUnico(Path carpeta, String nombre) {
        Path candidato = carpeta.resolve(nombre);
        if (!Files.exists(candidato)) {
            return candidato;
        }
        String base = nombre;
        String ext = "";
        int punto = nombre.lastIndexOf('.');
        if (punto > 0) {
            base = nombre.substring(0, punto);
            ext = nombre.substring(punto);
        }
        int n = 2;
        while (true) {
            candidato = carpeta.resolve(base + "-" + n + ext);
            if (!Files.exists(candidato)) {
                return candidato;
            }
            n++;
        }
    }

    private static boolean esReenviable(String estadoTiktok) {
        return "PENDIENTE".equals(estadoTiktok)
                || "ERROR".equals(estadoTiktok)
                || "ELIMINADO_EN_TIKTOK".equals(estadoTiktok);
    }

    private static TikTokViews.ResumenCargaView resumenDe(List<TikTokViews.VideoView> videos) {
        int cargados = videos.size();
        int pendientes = 0;
        int publicados = 0;
        int fallidos = 0;
        for (TikTokViews.VideoView video : videos) {
            String remoto = video.getEstadoRemotoTiktok();
            if ("PUBLISH_COMPLETE".equals(remoto) || "PUBLICADO_EN_APP".equals(video.getEstadoTiktok())) {
                publicados++;
            } else if ("FAILED".equals(remoto)
                    || "NOT_FOUND".equals(remoto)
                    || "ERROR".equals(video.getEstadoTiktok())
                    || "ELIMINADO_EN_TIKTOK".equals(video.getEstadoTiktok())) {
                fallidos++;
            } else if ("SEND_TO_USER_INBOX".equals(remoto) || "EN_BORRADOR".equals(video.getEstadoTiktok())) {
                pendientes++;
            }
        }
        return new TikTokViews.ResumenCargaView(cargados, pendientes, publicados, fallidos);
    }

    private static String etiquetaEstadoRemoto(String status) {
        if (status == null || status.trim().isEmpty()) {
            return null;
        }
        if ("SEND_TO_USER_INBOX".equals(status)) {
            return "Pendiente de edición/publicación";
        }
        if ("PUBLISH_COMPLETE".equals(status)) {
            return "Publicado";
        }
        if ("FAILED".equals(status)) {
            return "Error en el envío";
        }
        if ("NOT_FOUND".equals(status)) {
            return "Eliminado en TikTok";
        }
        if ("PROCESSING_UPLOAD".equals(status) || "PROCESSING_DOWNLOAD".equals(status)) {
            return "Procesando en TikTok";
        }
        return status;
    }

    private static String mensajeEnvio(String estadoRemoto) {
        if ("PUBLISH_COMPLETE".equals(estadoRemoto)) {
            return "Publicado en TikTok";
        }
        if ("SEND_TO_USER_INBOX".equals(estadoRemoto)) {
            return "Enviado a borradores TikTok";
        }
        return "Enviado a TikTok";
    }

    private boolean videoDeCargaInactiva(TikTokVideoCola video) {
        UUID idCarga = video.getIdTiktokCarga();
        if (idCarga == null) {
            return false;
        }
        return cargas.findById(idCarga)
                .map(c -> !"ACTIVO".equals(c.getEstado()))
                .orElse(true);
    }

    private TikTokCarga carga(UUID id) {
        return cargas.findById(id)
                .filter(c -> !"ELIMINADO".equals(c.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La carga no existe"));
    }

    private TikTokVideoCola video(UUID id) {
        return cola.findById(id)
                .filter(v -> !"ELIMINADO".equals(v.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El video no existe en la cola"));
    }

    private static boolean esVideo(Path archivo) {
        String name = archivo.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        return EXTENSIONES.contains(name.substring(dot));
    }

    private static String sha256(Path archivo) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = Files.newInputStream(archivo);
                 DigestInputStream din = new DigestInputStream(in, digest)) {
                byte[] buffer = new byte[8192];
                while (din.read(buffer) != -1) {
                    // drain
                }
            }
            byte[] hash = digest.digest();
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IOException("No se pudo calcular hash de " + archivo, ex);
        }
    }

    private static MediaType mediaType(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".webm")) {
            return MediaType.valueOf("video/webm");
        }
        if (lower.endsWith(".mov")) {
            return MediaType.valueOf("video/quicktime");
        }
        if (lower.endsWith(".mkv")) {
            return MediaType.valueOf("video/x-matroska");
        }
        if (lower.endsWith(".avi")) {
            return MediaType.valueOf("video/x-msvideo");
        }
        return MediaType.valueOf("video/mp4");
    }

    private static String formatear(OffsetDateTime fecha) {
        return fecha == null ? null : ISO.format(fecha);
    }

    private static String mensajeError(Exception ex) {
        if (ex instanceof ResponseStatusException) {
            ResponseStatusException rse = (ResponseStatusException) ex;
            return rse.getReason() == null ? rse.getMessage() : rse.getReason();
        }
        String msg = ex.getMessage();
        return msg == null || msg.trim().isEmpty() ? ex.getClass().getSimpleName() : msg;
    }
}
