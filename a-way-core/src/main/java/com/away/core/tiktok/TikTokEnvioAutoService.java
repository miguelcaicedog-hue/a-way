package com.away.core.tiktok;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TikTokEnvioAutoService {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final TikTokTrabajoEnvioRepository trabajos;
    private final TikTokCargaRepository cargas;
    private final TikTokVideoColaRepository cola;
    private final TikTokAccess access;
    private final TikTokProperties properties;
    private final TikTokVideoService videos;
    private final TransactionTemplate tx;

    public TikTokEnvioAutoService(TikTokTrabajoEnvioRepository trabajos,
                                  TikTokCargaRepository cargas,
                                  TikTokVideoColaRepository cola,
                                  TikTokAccess access,
                                  TikTokProperties properties,
                                  TikTokVideoService videos,
                                  PlatformTransactionManager transactionManager) {
        this.trabajos = trabajos;
        this.cargas = cargas;
        this.cola = cola;
        this.access = access;
        this.properties = properties;
        this.videos = videos;
        this.tx = new TransactionTemplate(transactionManager);
    }

    @Transactional(readOnly = true)
    public TikTokViews.TrabajoEnvioView obtener(UUID idCarga) {
        TikTokCarga carga = carga(idCarga);
        access.assertRead(carga.getIdLiga());
        Optional<TikTokTrabajoEnvio> activo = trabajos.findActivoPorCarga(idCarga);
        if (activo.isPresent()) {
            return vista(activo.get());
        }
        List<TikTokTrabajoEnvio> historial = trabajos.listarPorCarga(idCarga);
        if (historial.isEmpty()) {
            return null;
        }
        return vista(historial.get(0));
    }

    @Transactional
    public TikTokViews.TrabajoEnvioView iniciar(UUID idCarga, TikTokViews.EnvioAutoIniciarRequest request) {
        TikTokCarga carga = carga(idCarga);
        access.assertWrite(carga.getIdLiga());
        String usuario = access.usuario();

        Optional<TikTokTrabajoEnvio> activoOpt = trabajos.findActivoPorCarga(idCarga);
        TikTokTrabajoEnvio trabajo;
        if (activoOpt.isPresent()) {
            trabajo = activoOpt.get();
            if ("CORRIENDO".equals(trabajo.getEstadoTrabajo())) {
                return vista(trabajo);
            }
            trabajo.setEstadoTrabajo("CORRIENDO");
            trabajo.setFechaFin(null);
            trabajo.setMensaje(null);
            if (request != null && request.getIds() != null && !request.getIds().isEmpty()) {
                trabajo.setIdsObjetivo(serializarIds(request.getIds()));
            }
            access.auditar(trabajo, usuario);
        } else {
            List<UUID> ids = request == null ? null : request.getIds();
            List<TikTokVideoCola> pendientes = pendientesObjetivo(carga.getId(), ids);
            if (pendientes.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No hay videos pendientes para enviar en esta carga");
            }
            trabajo = new TikTokTrabajoEnvio();
            trabajo.setId(UUID.randomUUID());
            trabajo.setIdTiktokCarga(carga.getId());
            trabajo.setIdLiga(carga.getIdLiga());
            trabajo.setIdEdicion(carga.getIdEdicion());
            trabajo.setEstadoTrabajo("CORRIENDO");
            trabajo.setIdsObjetivo(ids == null || ids.isEmpty() ? null : serializarIds(ids));
            trabajo.setFechaInicio(OffsetDateTime.now());
            trabajo.setEstado("ACTIVO");
            access.auditarNuevo(trabajo, usuario);
        }
        trabajos.save(trabajo);
        return vista(trabajo);
    }

    @Transactional
    public TikTokViews.TrabajoEnvioView pausar(UUID idCarga) {
        TikTokTrabajoEnvio trabajo = activoWritable(idCarga);
        if (!"CORRIENDO".equals(trabajo.getEstadoTrabajo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se puede pausar un trabajo en curso");
        }
        trabajo.setEstadoTrabajo("PAUSADO");
        trabajo.setMensaje("Pausado por el usuario");
        access.auditar(trabajo, access.usuario());
        return vista(trabajos.save(trabajo));
    }

    @Transactional
    public TikTokViews.TrabajoEnvioView reanudar(UUID idCarga) {
        TikTokTrabajoEnvio trabajo = activoWritable(idCarga);
        if (!"PAUSADO".equals(trabajo.getEstadoTrabajo())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se puede reanudar un trabajo pausado");
        }
        trabajo.setEstadoTrabajo("CORRIENDO");
        trabajo.setMensaje(null);
        trabajo.setFechaFin(null);
        access.auditar(trabajo, access.usuario());
        return vista(trabajos.save(trabajo));
    }

    @Transactional
    public TikTokViews.TrabajoEnvioView cancelar(UUID idCarga) {
        TikTokTrabajoEnvio trabajo = activoWritable(idCarga);
        trabajo.setEstadoTrabajo("CANCELADO");
        trabajo.setFechaFin(OffsetDateTime.now());
        trabajo.setMensaje("Cancelado por el usuario");
        access.auditar(trabajo, access.usuario());
        return vista(trabajos.save(trabajo));
    }

    public void procesarCorriendo() {
        List<TikTokTrabajoEnvio> lista = trabajos.listarCorriendo();
        for (TikTokTrabajoEnvio trabajo : lista) {
            try {
                procesarUno(trabajo.getId());
            } catch (Exception ex) {
                marcarMensaje(trabajo.getId(), recortar(ex.getMessage()));
            }
        }
    }

    public void procesarUno(UUID idTrabajo) {
        TikTokTrabajoEnvio trabajo = tx.execute(status -> leerTrabajo(idTrabajo));
        if (trabajo == null || !"CORRIENDO".equals(trabajo.getEstadoTrabajo())) {
            return;
        }

        try {
            videos.sincronizarEstadosCarga(trabajo.getIdTiktokCarga());
        } catch (Exception ex) {
            guardarMensaje(idTrabajo, "Sync: " + recortar(ex.getMessage()));
        }

        trabajo = tx.execute(status -> leerTrabajo(idTrabajo));
        if (trabajo == null || !"CORRIENDO".equals(trabajo.getEstadoTrabajo())) {
            return;
        }

        List<UUID> objetivo = parseIds(trabajo.getIdsObjetivo());
        List<TikTokVideoCola> pendientes = pendientesObjetivo(trabajo.getIdTiktokCarga(), objetivo);
        if (pendientes.isEmpty()) {
            cerrarTrabajo(idTrabajo, "TERMINADO", null);
            return;
        }

        int limite = Math.max(1, properties.getMaxPendingDrafts());
        int enBorrador = (int) cola.countByIdLigaAndEstadoTiktokAndEstado(
                trabajo.getIdLiga(), "EN_BORRADOR", "ACTIVO");
        int cupos = Math.max(0, limite - enBorrador);
        if (cupos <= 0) {
            guardarMensaje(idTrabajo, "Esperando PUBLISH_COMPLETE para liberar cupo ("
                    + enBorrador + "/" + limite + " en borrador)");
            return;
        }

        int enviados = 0;
        for (TikTokVideoCola fila : pendientes) {
            if (enviados >= cupos) {
                break;
            }
            TikTokTrabajoEnvio actual = tx.execute(status -> leerTrabajo(idTrabajo));
            if (actual == null || !"CORRIENDO".equals(actual.getEstadoTrabajo())) {
                return;
            }
            TikTokViews.EnvioResultadoView resultado = videos.enviarUno(fila.getId());
            enviados++;
            if (!resultado.isOk()) {
                guardarMensaje(idTrabajo, "Error en " + fila.getNombreArchivo() + ": " + resultado.getMensaje());
            }
            try {
                Thread.sleep(1200L);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        trabajo = tx.execute(status -> leerTrabajo(idTrabajo));
        if (trabajo == null || !"CORRIENDO".equals(trabajo.getEstadoTrabajo())) {
            return;
        }
        pendientes = pendientesObjetivo(trabajo.getIdTiktokCarga(), objetivo);
        if (pendientes.isEmpty()) {
            cerrarTrabajo(idTrabajo, "TERMINADO", null);
            return;
        }
        int enBorrador2 = (int) cola.countByIdLigaAndEstadoTiktokAndEstado(
                trabajo.getIdLiga(), "EN_BORRADOR", "ACTIVO");
        guardarMensaje(idTrabajo, "En curso: " + pendientes.size() + " pendientes · "
                + enBorrador2 + "/" + limite + " en borrador TikTok");
    }

    private TikTokTrabajoEnvio leerTrabajo(UUID idTrabajo) {
        return trabajos.findById(idTrabajo)
                .filter(t -> !"ELIMINADO".equals(t.getEstado()))
                .orElse(null);
    }

    private void guardarMensaje(UUID idTrabajo, String mensaje) {
        tx.executeWithoutResult(status -> {
            TikTokTrabajoEnvio trabajo = leerTrabajo(idTrabajo);
            if (trabajo == null) {
                return;
            }
            trabajo.setMensaje(mensaje);
            access.auditar(trabajo, "sistema");
            trabajos.save(trabajo);
        });
    }

    private void cerrarTrabajo(UUID idTrabajo, String estadoTrabajo, String mensaje) {
        tx.executeWithoutResult(status -> {
            TikTokTrabajoEnvio trabajo = leerTrabajo(idTrabajo);
            if (trabajo == null) {
                return;
            }
            trabajo.setEstadoTrabajo(estadoTrabajo);
            trabajo.setFechaFin(OffsetDateTime.now());
            trabajo.setMensaje(mensaje);
            access.auditar(trabajo, "sistema");
            trabajos.save(trabajo);
        });
    }

    private TikTokTrabajoEnvio activoWritable(UUID idCarga) {
        TikTokCarga carga = carga(idCarga);
        access.assertWrite(carga.getIdLiga());
        return trabajos.findActivoPorCarga(idCarga)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "No hay un trabajo activo de envío automático para esta carga"));
    }

    private TikTokCarga carga(UUID id) {
        return cargas.findById(id)
                .filter(c -> !"ELIMINADO".equals(c.getEstado()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La carga no existe"));
    }

    private List<TikTokVideoCola> pendientesObjetivo(UUID idCarga, List<UUID> idsFiltro) {
        List<TikTokVideoCola> todos = cola.listarPorCarga(idCarga);
        Set<UUID> filtro = idsFiltro == null || idsFiltro.isEmpty()
                ? null
                : new HashSet<UUID>(idsFiltro);
        List<TikTokVideoCola> out = new ArrayList<TikTokVideoCola>();
        for (TikTokVideoCola fila : todos) {
            if (!"PENDIENTE".equals(fila.getEstadoTiktok())
                    && !"ERROR".equals(fila.getEstadoTiktok())
                    && !"ELIMINADO_EN_TIKTOK".equals(fila.getEstadoTiktok())) {
                continue;
            }
            if (filtro != null && !filtro.contains(fila.getId())) {
                continue;
            }
            out.add(fila);
        }
        return out;
    }

    private void marcarMensaje(UUID idTrabajo, String mensaje) {
        trabajos.findById(idTrabajo).ifPresent(trabajo -> {
            trabajo.setMensaje(mensaje);
            access.auditar(trabajo, "sistema");
            trabajos.save(trabajo);
        });
    }

    private TikTokViews.TrabajoEnvioView vista(TikTokTrabajoEnvio trabajo) {
        return new TikTokViews.TrabajoEnvioView(
                trabajo.getId(),
                trabajo.getIdTiktokCarga(),
                trabajo.getEstadoTrabajo(),
                trabajo.getMensaje(),
                formatear(trabajo.getFechaInicio()),
                formatear(trabajo.getFechaFin())
        );
    }

    private static String serializarIds(List<UUID> ids) {
        return ids.stream().map(UUID::toString).collect(Collectors.joining(","));
    }

    private static List<UUID> parseIds(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        List<UUID> out = new ArrayList<UUID>();
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(UUID.fromString(trimmed));
            }
        }
        return out;
    }

    private static String formatear(OffsetDateTime fecha) {
        return fecha == null ? null : ISO.format(fecha);
    }

    private static String recortar(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim();
        return limpio.length() > 240 ? limpio.substring(0, 240) : limpio;
    }
}
