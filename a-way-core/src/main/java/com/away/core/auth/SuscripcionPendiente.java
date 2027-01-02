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
@Table(name = "suscripciones_pendientes")
public class SuscripcionPendiente {

    @Id
    @Column(name = "id_suscripcion_pendiente")
    private UUID id;

    @Column(name = "id_plan_suscripcion", nullable = false)
    private UUID idPlanSuscripcion;

    @Column(nullable = false, length = 160)
    private String nombres;

    @Column(nullable = false, length = 20)
    private String cedula;

    @Column(nullable = false, length = 255)
    private String correo;

    @Column(length = 30)
    private String telefono;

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

    @Column(name = "numero_comprobante", nullable = false, length = 80)
    private String numeroComprobante;

    @Column(name = "monto_declarado", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoDeclarado;

    @Basic(fetch = FetchType.LAZY)
    @Column(nullable = false)
    private byte[] recibo;

    @Column(name = "recibo_tipo", nullable = false, length = 80)
    private String reciboTipo;

    @Column(name = "recibo_nombre", nullable = false, length = 255)
    private String reciboNombre;

    @Column(name = "hash_token", nullable = false, length = 255)
    private String hashToken;

    @Column(name = "fecha_vence_token", nullable = false)
    private OffsetDateTime fechaVenceToken;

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

    public SuscripcionPendiente() {
    }

    public SuscripcionPendiente(UUID id, UUID idPlanSuscripcion, String nombres, String cedula, String correo,
                                String nombreLiga, String nombreUsuario, String hashClave, String metodoPago,
                                BigDecimal precio, String periodoVigencia, String numeroComprobante,
                                BigDecimal montoDeclarado, String reciboTipo, String reciboNombre, String hashToken,
                                OffsetDateTime fechaVenceToken, OffsetDateTime fechaCreacion,
                                OffsetDateTime fechaModificacion, String usuarioCreacion, String usuarioModificacion,
                                String estado) {
        this.id = id;
        this.idPlanSuscripcion = idPlanSuscripcion;
        this.nombres = nombres;
        this.cedula = cedula;
        this.correo = correo;
        this.nombreLiga = nombreLiga;
        this.nombreUsuario = nombreUsuario;
        this.hashClave = hashClave;
        this.metodoPago = metodoPago;
        this.precio = precio;
        this.periodoVigencia = periodoVigencia;
        this.numeroComprobante = numeroComprobante;
        this.montoDeclarado = montoDeclarado;
        this.reciboTipo = reciboTipo;
        this.reciboNombre = reciboNombre;
        this.hashToken = hashToken;
        this.fechaVenceToken = fechaVenceToken;
        this.fechaCreacion = fechaCreacion;
        this.fechaModificacion = fechaModificacion;
        this.usuarioCreacion = usuarioCreacion;
        this.usuarioModificacion = usuarioModificacion;
        this.estado = estado;
    }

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

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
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

    public String getNumeroComprobante() {
        return numeroComprobante;
    }

    public void setNumeroComprobante(String numeroComprobante) {
        this.numeroComprobante = numeroComprobante;
    }

    public BigDecimal getMontoDeclarado() {
        return montoDeclarado;
    }

    public void setMontoDeclarado(BigDecimal montoDeclarado) {
        this.montoDeclarado = montoDeclarado;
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

    public String getHashToken() {
        return hashToken;
    }

    public void setHashToken(String hashToken) {
        this.hashToken = hashToken;
    }

    public OffsetDateTime getFechaVenceToken() {
        return fechaVenceToken;
    }

    public void setFechaVenceToken(OffsetDateTime fechaVenceToken) {
        this.fechaVenceToken = fechaVenceToken;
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
