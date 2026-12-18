package com.away.core.tiktok;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

final class TikTokViews {

    private TikTokViews() {
    }

    static class CargaCreateRequest {
        @NotNull
        private UUID leagueId;
        @NotNull
        private UUID editionId;
        @NotBlank
        private String descripcion;

        public UUID getLeagueId() {
            return leagueId;
        }

        public void setLeagueId(UUID leagueId) {
            this.leagueId = leagueId;
        }

        public UUID getEditionId() {
            return editionId;
        }

        public void setEditionId(UUID editionId) {
            this.editionId = editionId;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }
    }

    static class EscaneoRequest {
        @NotNull
        private UUID idCarga;
        @NotBlank
        private String ruta;

        public UUID getIdCarga() {
            return idCarga;
        }

        public void setIdCarga(UUID idCarga) {
            this.idCarga = idCarga;
        }

        public String getRuta() {
            return ruta;
        }

        public void setRuta(String ruta) {
            this.ruta = ruta;
        }
    }

    static class DescripcionRequest {
        private String descripcion;

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }
    }

    static class IdsRequest {
        @NotEmpty
        private List<UUID> ids;

        public List<UUID> getIds() {
            return ids;
        }

        public void setIds(List<UUID> ids) {
            this.ids = ids;
        }
    }

    static class EnvioAutoIniciarRequest {
        private List<UUID> ids;

        public List<UUID> getIds() {
            return ids;
        }

        public void setIds(List<UUID> ids) {
            this.ids = ids;
        }
    }

    static class TrabajoEnvioView {
        private final UUID id;
        private final UUID idCarga;
        private final String estadoTrabajo;
        private final String mensaje;
        private final String fechaInicio;
        private final String fechaFin;

        TrabajoEnvioView(UUID id, UUID idCarga, String estadoTrabajo, String mensaje,
                         String fechaInicio, String fechaFin) {
            this.id = id;
            this.idCarga = idCarga;
            this.estadoTrabajo = estadoTrabajo;
            this.mensaje = mensaje;
            this.fechaInicio = fechaInicio;
            this.fechaFin = fechaFin;
        }

        public UUID getId() {
            return id;
        }

        public UUID getIdCarga() {
            return idCarga;
        }

        public String getEstadoTrabajo() {
            return estadoTrabajo;
        }

        public String getMensaje() {
            return mensaje;
        }

        public String getFechaInicio() {
            return fechaInicio;
        }

        public String getFechaFin() {
            return fechaFin;
        }
    }

    static class OauthEstadoView {
        private final boolean conectada;
        private final String openId;
        private final String displayName;
        private final String username;
        private final String avatarUrl;
        private final String scopes;

        OauthEstadoView(boolean conectada, String openId, String displayName, String username,
                        String avatarUrl, String scopes) {
            this.conectada = conectada;
            this.openId = openId;
            this.displayName = displayName;
            this.username = username;
            this.avatarUrl = avatarUrl;
            this.scopes = scopes;
        }

        public boolean isConectada() {
            return conectada;
        }

        public String getOpenId() {
            return openId;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getUsername() {
            return username;
        }

        public String getAvatarUrl() {
            return avatarUrl;
        }

        public String getScopes() {
            return scopes;
        }
    }

    static class OauthUrlView {
        private final String url;

        OauthUrlView(String url) {
            this.url = url;
        }

        public String getUrl() {
            return url;
        }
    }

    static class CuposView {
        private final int enBorrador;
        private final int limite;
        private final int disponibles;
        private final long pendientesLocales;

        CuposView(int enBorrador, int limite, int disponibles, long pendientesLocales) {
            this.enBorrador = enBorrador;
            this.limite = limite;
            this.disponibles = disponibles;
            this.pendientesLocales = pendientesLocales;
        }

        public int getEnBorrador() {
            return enBorrador;
        }

        public int getLimite() {
            return limite;
        }

        public int getDisponibles() {
            return disponibles;
        }

        public long getPendientesLocales() {
            return pendientesLocales;
        }
    }

    static class ResumenCargaView {
        private final int cargados;
        private final int pendientes;
        private final int publicados;
        private final int fallidos;

        ResumenCargaView(int cargados, int pendientes, int publicados, int fallidos) {
            this.cargados = cargados;
            this.pendientes = pendientes;
            this.publicados = publicados;
            this.fallidos = fallidos;
        }

        public int getCargados() {
            return cargados;
        }

        public int getPendientes() {
            return pendientes;
        }

        public int getPublicados() {
            return publicados;
        }

        public int getFallidos() {
            return fallidos;
        }
    }

    static class CargaView {
        private final UUID id;
        private final UUID leagueId;
        private final UUID editionId;
        private final String descripcion;
        private final String rutaEscaneo;
        private final String fechaCreacion;
        private final String estado;
        private final ResumenCargaView resumen;
        private final List<VideoView> videos;

        CargaView(UUID id, UUID leagueId, UUID editionId, String descripcion, String rutaEscaneo,
                  String fechaCreacion, String estado, ResumenCargaView resumen, List<VideoView> videos) {
            this.id = id;
            this.leagueId = leagueId;
            this.editionId = editionId;
            this.descripcion = descripcion;
            this.rutaEscaneo = rutaEscaneo;
            this.fechaCreacion = fechaCreacion;
            this.estado = estado;
            this.resumen = resumen;
            this.videos = videos;
        }

        public UUID getId() {
            return id;
        }

        public UUID getLeagueId() {
            return leagueId;
        }

        public UUID getEditionId() {
            return editionId;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public String getRutaEscaneo() {
            return rutaEscaneo;
        }

        public String getFechaCreacion() {
            return fechaCreacion;
        }

        public String getEstado() {
            return estado;
        }

        public ResumenCargaView getResumen() {
            return resumen;
        }

        public List<VideoView> getVideos() {
            return videos;
        }
    }

    static class VideoView {
        private final UUID id;
        private final UUID leagueId;
        private final UUID editionId;
        private final UUID idCarga;
        private final String nombreArchivo;
        private final String rutaArchivo;
        private final String hashArchivo;
        private final String descripcion;
        private final Long tamanoBytes;
        private final String estadoTiktok;
        private final String estadoRemotoTiktok;
        private final String etiquetaEstadoRemoto;
        private final String publishId;
        private final String mensajeError;
        private final boolean yaProcesadoAntes;
        private final String fechaEnvio;
        private final String fechaPublicadoApp;

        VideoView(UUID id, UUID leagueId, UUID editionId, UUID idCarga, String nombreArchivo, String rutaArchivo,
                  String hashArchivo, String descripcion, Long tamanoBytes, String estadoTiktok,
                  String estadoRemotoTiktok, String etiquetaEstadoRemoto, String publishId,
                  String mensajeError, boolean yaProcesadoAntes, String fechaEnvio, String fechaPublicadoApp) {
            this.id = id;
            this.leagueId = leagueId;
            this.editionId = editionId;
            this.idCarga = idCarga;
            this.nombreArchivo = nombreArchivo;
            this.rutaArchivo = rutaArchivo;
            this.hashArchivo = hashArchivo;
            this.descripcion = descripcion;
            this.tamanoBytes = tamanoBytes;
            this.estadoTiktok = estadoTiktok;
            this.estadoRemotoTiktok = estadoRemotoTiktok;
            this.etiquetaEstadoRemoto = etiquetaEstadoRemoto;
            this.publishId = publishId;
            this.mensajeError = mensajeError;
            this.yaProcesadoAntes = yaProcesadoAntes;
            this.fechaEnvio = fechaEnvio;
            this.fechaPublicadoApp = fechaPublicadoApp;
        }

        public UUID getId() {
            return id;
        }

        public UUID getLeagueId() {
            return leagueId;
        }

        public UUID getEditionId() {
            return editionId;
        }

        public UUID getIdCarga() {
            return idCarga;
        }

        public String getNombreArchivo() {
            return nombreArchivo;
        }

        public String getRutaArchivo() {
            return rutaArchivo;
        }

        public String getHashArchivo() {
            return hashArchivo;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public Long getTamanoBytes() {
            return tamanoBytes;
        }

        public String getEstadoTiktok() {
            return estadoTiktok;
        }

        public String getEstadoRemotoTiktok() {
            return estadoRemotoTiktok;
        }

        public String getEtiquetaEstadoRemoto() {
            return etiquetaEstadoRemoto;
        }

        public String getPublishId() {
            return publishId;
        }

        public String getMensajeError() {
            return mensajeError;
        }

        public boolean isYaProcesadoAntes() {
            return yaProcesadoAntes;
        }

        public String getFechaEnvio() {
            return fechaEnvio;
        }

        public String getFechaPublicadoApp() {
            return fechaPublicadoApp;
        }
    }

    static class EnvioResultadoView {
        private final UUID id;
        private final String nombreArchivo;
        private final boolean ok;
        private final String estadoTiktok;
        private final String mensaje;

        EnvioResultadoView(UUID id, String nombreArchivo, boolean ok, String estadoTiktok, String mensaje) {
            this.id = id;
            this.nombreArchivo = nombreArchivo;
            this.ok = ok;
            this.estadoTiktok = estadoTiktok;
            this.mensaje = mensaje;
        }

        public UUID getId() {
            return id;
        }

        public String getNombreArchivo() {
            return nombreArchivo;
        }

        public boolean isOk() {
            return ok;
        }

        public String getEstadoTiktok() {
            return estadoTiktok;
        }

        public String getMensaje() {
            return mensaje;
        }
    }
}
