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
@Table(name = "pagos_suscripcion")
public class PagoSuscripcion {

    @Id
    @Column(name = "id_pago_suscripcion")
    private UUID id;

    @Column(name = "id_suscripcion", nullable = false)
    private UUID idSuscripcion;

    @Column(name = "id_plan_suscripcion", nullable = false)
    private UUID idPlanSuscripcion;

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

    @Column(name = "recibo_rechazado", nullable = false)
    private boolean reciboRechazado;

    @Column(name = "motivo_rechazo", length = 500)
    private String motivoRechazo;

    @Column(name = "fecha_rechazo")
    private OffsetDateTime fechaRechazo;

    @Column(name = "usuario_rechazo", length = 80)
    private String usuarioRechazo;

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

    public PagoSuscripcion() {
    }

    public PagoSuscripcion(UUID id, UUID idSuscripcion, UUID idPlanSuscripcion, String metodoPago, BigDecimal precio,
                           String periodoVigencia, String numeroComprobante, BigDecimal montoDeclarado,
                           String reciboTipo, String reciboNombre, boolean reciboValidado,
                           OffsetDateTime fechaValidacion, String usuarioValidacion, boolean vigenciaAmpliada,
                           OffsetDateTime fechaAmpliacion, boolean reciboRechazado, String motivoRechazo,
                           OffsetDateTime fechaRechazo, String usuarioRechazo, OffsetDateTime fechaCreacion,
                           OffsetDateTime fechaModificacion, String usuarioCreacion, String usuarioModificacion,
                           String estado) {
        this.id = id;
        this.idSuscripcion = idSuscripcion;
        this.idPlanSuscripcion = idPlanSuscripcion;
        this.metodoPago = metodoPago;
        this.precio = precio;
        this.periodoVigencia = periodoVigencia;
        this.numeroComprobante = numeroComprobante;
        this.montoDeclarado = montoDeclarado;
        this.reciboTipo = reciboTipo;
        this.reciboNombre = reciboNombre;
        this.reciboValidado = reciboValidado;
        this.fechaValidacion = fechaValidacion;
        this.usuarioValidacion = usuarioValidacion;
        this.vigenciaAmpliada = vigenciaAmpliada;
        this.fechaAmpliacion = fechaAmpliacion;
        this.reciboRechazado = reciboRechazado;
        this.motivoRechazo = motivoRechazo;
        this.fechaRechazo = fechaRechazo;
        this.usuarioRechazo = usuarioRechazo;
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

    public UUID getIdSuscripcion() {
        return idSuscripcion;
    }

    public void setIdSuscripcion(UUID idSuscripcion) {
        this.idSuscripcion = idSuscripcion;
    }

    public UUID getIdPlanSuscripcion() {
        return idPlanSuscripcion;
    }

    public void setIdPlanSuscripcion(UUID idPlanSuscripcion) {
        this.idPlanSuscripcion = idPlanSuscripcion;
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

    public boolean isReciboRechazado() {
        return reciboRechazado;
    }

    public void setReciboRechazado(boolean reciboRechazado) {
        this.reciboRechazado = reciboRechazado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public void setMotivoRechazo(String motivoRechazo) {
        this.motivoRechazo = motivoRechazo;
    }

    public OffsetDateTime getFechaRechazo() {
        return fechaRechazo;
    }

    public void setFechaRechazo(OffsetDateTime fechaRechazo) {
        this.fechaRechazo = fechaRechazo;
    }

    public String getUsuarioRechazo() {
        return usuarioRechazo;
    }

    public void setUsuarioRechazo(String usuarioRechazo) {
        this.usuarioRechazo = usuarioRechazo;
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
