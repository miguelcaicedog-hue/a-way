package com.away.core.tiktok;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "tiktok_videos_cola")
public class TikTokVideoCola {

    @Id
    @Column(name = "id_tiktok_video")
    private UUID id;

    @Column(name = "id_liga", nullable = false)
    private UUID idLiga;

    @Column(name = "id_edicion", nullable = false)
    private UUID idEdicion;

    @Column(name = "id_tiktok_carga")
    private UUID idTiktokCarga;

    @Column(name = "ruta_archivo", nullable = false, length = 1024)
    private String rutaArchivo;

    @Column(name = "nombre_archivo", nullable = false, length = 260)
    private String nombreArchivo;

    @Column(name = "hash_archivo", nullable = false, length = 64)
    private String hashArchivo;

    @Column(columnDefinition = "text")
    private String descripcion;

    @Column(name = "tamano_bytes")
    private Long tamanoBytes;

    @Column(name = "estado_tiktok", nullable = false, length = 30)
    private String estadoTiktok;

    @Column(name = "fecha_envio")
    private OffsetDateTime fechaEnvio;

    @Column(name = "fecha_publicado_app")
    private OffsetDateTime fechaPublicadoApp;

    @Column(name = "publish_id", length = 80)
    private String publishId;

    @Column(name = "estado_remoto_tiktok", length = 40)
    private String estadoRemotoTiktok;

    @Column(name = "mensaje_error", columnDefinition = "text")
    private String mensajeError;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "fecha_modificacion", nullable = false)
    private OffsetDateTime fechaModificacion;

    @Column(name = "usuario_creacion", nullable = false, updatable = false)
    private String usuarioCreacion;

    @Column(name = "usuario_modificacion", nullable = false)
    private String usuarioModificacion;

    @Column(nullable = false)
    private String estado;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getIdLiga() {
        return idLiga;
    }

    public void setIdLiga(UUID idLiga) {
        this.idLiga = idLiga;
    }

    public UUID getIdEdicion() {
        return idEdicion;
    }

    public void setIdEdicion(UUID idEdicion) {
        this.idEdicion = idEdicion;
    }

    public UUID getIdTiktokCarga() {
        return idTiktokCarga;
    }

    public void setIdTiktokCarga(UUID idTiktokCarga) {
        this.idTiktokCarga = idTiktokCarga;
    }

    public String getRutaArchivo() {
        return rutaArchivo;
    }

    public void setRutaArchivo(String rutaArchivo) {
        this.rutaArchivo = rutaArchivo;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }

    public void setNombreArchivo(String nombreArchivo) {
        this.nombreArchivo = nombreArchivo;
    }

    public String getHashArchivo() {
        return hashArchivo;
    }

    public void setHashArchivo(String hashArchivo) {
        this.hashArchivo = hashArchivo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Long getTamanoBytes() {
        return tamanoBytes;
    }

    public void setTamanoBytes(Long tamanoBytes) {
        this.tamanoBytes = tamanoBytes;
    }

    public String getEstadoTiktok() {
        return estadoTiktok;
    }

    public void setEstadoTiktok(String estadoTiktok) {
        this.estadoTiktok = estadoTiktok;
    }

    public OffsetDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(OffsetDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }

    public OffsetDateTime getFechaPublicadoApp() {
        return fechaPublicadoApp;
    }

    public void setFechaPublicadoApp(OffsetDateTime fechaPublicadoApp) {
        this.fechaPublicadoApp = fechaPublicadoApp;
    }

    public String getPublishId() {
        return publishId;
    }

    public void setPublishId(String publishId) {
        this.publishId = publishId;
    }

    public String getEstadoRemotoTiktok() {
        return estadoRemotoTiktok;
    }

    public void setEstadoRemotoTiktok(String estadoRemotoTiktok) {
        this.estadoRemotoTiktok = estadoRemotoTiktok;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public OffsetDateTime getFechaModificacion() {
        return fechaModificacion;
    }

    public void setFechaModificacion(OffsetDateTime fechaModificacion) {
        this.fechaModificacion = fechaModificacion;
    }

    public String getUsuarioCreacion() {
        return usuarioCreacion;
    }

    public void setUsuarioCreacion(String usuarioCreacion) {
        this.usuarioCreacion = usuarioCreacion;
    }

    public String getUsuarioModificacion() {
        return usuarioModificacion;
    }

    public void setUsuarioModificacion(String usuarioModificacion) {
        this.usuarioModificacion = usuarioModificacion;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }
}
