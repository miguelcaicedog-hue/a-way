package com.away.core.auth;

import javax.persistence.Basic;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "suscripciones")
public class Suscripcion {

    @Id
    @Column(name = "id_suscripcion")
    private UUID id;

    @Column(name = "id_plan_suscripcion", nullable = false)
    private UUID idPlanSuscripcion;

    @Column(nullable = false, length = 160)
    private String nombres;

    @Column(nullable = false, length = 20)
    private String cedula;

    @Column(nullable = false, length = 255)
    private String correo;

    @Column(name = "nombre_liga", nullable = false, length = 160)
    private String nombreLiga;

    @Column(name = "nombre_usuario", nullable = false, length = 80)
    private String nombreUsuario;

    @Column(name = "hash_clave", nullable = false, length = 255)
    private String hashClave;

    @Column(name = "metodo_pago", nullable = false, length = 20)
    private String metodoPago;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal precio;

    @Column(name = "periodo_vigencia", nullable = false, length = 20)
    private String periodoVigencia;

    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false)
    private byte[] recibo;

    @Column(name = "recibo_tipo", nullable = false, length = 80)
    private String reciboTipo;

    @Column(name = "recibo_nombre", nullable = false, length = 255)
    private String reciboNombre;

    @Column(name = "id_usuario", nullable = false)
    private UUID idUsuario;

    @Column(name = "id_liga", nullable = false)
    private UUID idLiga;

    @Column(name = "recibo_validado", nullable = false)
    private boolean reciboValidado;

    @Column(name = "fecha_validacion")
    private OffsetDateTime fechaValidacion;

    @Column(name = "usuario_validacion", length = 80)
    private String usuarioValidacion;

    @Column(name = "vigencia_ampliada", nullable = false)
    private boolean vigenciaAmpliada;

    @Column(name = "fecha_ampliacion")
    private OffsetDateTime fechaAmpliacion;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "fecha_modificacion", nullable = false)
    private OffsetDateTime fechaModificacion;

    @Column(name = "usuario_creacion", nullable = false, updatable = false, length = 80)
    private String usuarioCreacion;

    @Column(name = "usuario_modificacion", nullable = false, length = 80)
    private String usuarioModificacion;

    @Column(nullable = false, length = 20)
    private String estado;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getIdPlanSuscripcion() {
        return idPlanSuscripcion;
    }

    public void setIdPlanSuscripcion(UUID idPlanSuscripcion) {
        this.idPlanSuscripcion = idPlanSuscripcion;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getCedula() {
        return cedula;
    }

    public void setCedula(String cedula) {
        this.cedula = cedula;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getNombreLiga() {
        return nombreLiga;
    }

    public void setNombreLiga(String nombreLiga) {
        this.nombreLiga = nombreLiga;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getHashClave() {
        return hashClave;
    }

    public void setHashClave(String hashClave) {
        this.hashClave = hashClave;
    }

    public String getMetodoPago() {
        return metodoPago;
    }

    public void setMetodoPago(String metodoPago) {
        this.metodoPago = metodoPago;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public void setPrecio(BigDecimal precio) {
        this.precio = precio;
    }

    public String getPeriodoVigencia() {
        return periodoVigencia;
    }

    public void setPeriodoVigencia(String periodoVigencia) {
        this.periodoVigencia = periodoVigencia;
    }

    public byte[] getRecibo() {
        return recibo;
    }

    public void setRecibo(byte[] recibo) {
        this.recibo = recibo;
    }

    public String getReciboTipo() {
        return reciboTipo;
    }

    public void setReciboTipo(String reciboTipo) {
        this.reciboTipo = reciboTipo;
    }

    public String getReciboNombre() {
        return reciboNombre;
    }

    public void setReciboNombre(String reciboNombre) {
        this.reciboNombre = reciboNombre;
    }

    public UUID getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(UUID idUsuario) {
        this.idUsuario = idUsuario;
    }

    public UUID getIdLiga() {
        return idLiga;
    }

    public void setIdLiga(UUID idLiga) {
        this.idLiga = idLiga;
    }

    public boolean isReciboValidado() {
        return reciboValidado;
    }

    public void setReciboValidado(boolean reciboValidado) {
        this.reciboValidado = reciboValidado;
    }

    public OffsetDateTime getFechaValidacion() {
        return fechaValidacion;
    }

    public void setFechaValidacion(OffsetDateTime fechaValidacion) {
        this.fechaValidacion = fechaValidacion;
    }

    public String getUsuarioValidacion() {
        return usuarioValidacion;
    }

    public void setUsuarioValidacion(String usuarioValidacion) {
        this.usuarioValidacion = usuarioValidacion;
    }

    public boolean isVigenciaAmpliada() {
        return vigenciaAmpliada;
    }

    public void setVigenciaAmpliada(boolean vigenciaAmpliada) {
        this.vigenciaAmpliada = vigenciaAmpliada;
    }

    public OffsetDateTime getFechaAmpliacion() {
        return fechaAmpliacion;
    }

    public void setFechaAmpliacion(OffsetDateTime fechaAmpliacion) {
        this.fechaAmpliacion = fechaAmpliacion;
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
