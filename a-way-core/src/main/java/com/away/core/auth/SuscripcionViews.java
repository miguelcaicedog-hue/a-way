package com.away.core.auth;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class SuscripcionViews {

    private SuscripcionViews() {
    }

    public static class PlanPublicoView {
        private final UUID id;
        private final String nombre;
        private final String periodoVigencia;
        private final BigDecimal precio;
        private final Integer orden;

        public PlanPublicoView(UUID id, String nombre, String periodoVigencia, BigDecimal precio, Integer orden) {
            this.id = id;
            this.nombre = nombre;
            this.periodoVigencia = periodoVigencia;
            this.precio = precio;
            this.orden = orden;
        }

        public UUID getId() {
            return id;
        }

        public String getNombre() {
            return nombre;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public Integer getOrden() {
            return orden;
        }
    }

    public static class IniciarView {
        private final UUID idSuscripcionPendiente;

        public IniciarView(UUID idSuscripcionPendiente) {
            this.idSuscripcionPendiente = idSuscripcionPendiente;
        }

        public UUID getIdSuscripcionPendiente() {
            return idSuscripcionPendiente;
        }
    }

    public static class ConfirmarRequest {
        @NotNull
        private UUID idSuscripcionPendiente;
        @NotBlank
        private String token;

        public UUID getIdSuscripcionPendiente() {
            return idSuscripcionPendiente;
        }

        public void setIdSuscripcionPendiente(UUID idSuscripcionPendiente) {
            this.idSuscripcionPendiente = idSuscripcionPendiente;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }
    }

    public static class ConfirmarView {
        private final UUID idSuscripcion;
        private final UUID idUsuario;
        private final UUID idLiga;
        private final String nombreUsuario;

        public ConfirmarView(UUID idSuscripcion, UUID idUsuario, UUID idLiga, String nombreUsuario) {
            this.idSuscripcion = idSuscripcion;
            this.idUsuario = idUsuario;
            this.idLiga = idLiga;
            this.nombreUsuario = nombreUsuario;
        }

        public UUID getIdSuscripcion() {
            return idSuscripcion;
        }

        public UUID getIdUsuario() {
            return idUsuario;
        }

        public UUID getIdLiga() {
            return idLiga;
        }

        public String getNombreUsuario() {
            return nombreUsuario;
        }
    }

    public static class ReenviarRequest {
        @NotNull
        private UUID idSuscripcionPendiente;

        public UUID getIdSuscripcionPendiente() {
            return idSuscripcionPendiente;
        }

        public void setIdSuscripcionPendiente(UUID idSuscripcionPendiente) {
            this.idSuscripcionPendiente = idSuscripcionPendiente;
        }
    }

    public static class RechazarRequest {
        private String motivo;

        public String getMotivo() {
            return motivo;
        }

        public void setMotivo(String motivo) {
            this.motivo = motivo;
        }
    }

    public static class SuscripcionView {
        private final UUID id;
        private final UUID idPlanSuscripcion;
        private final String nombres;
        private final String cedula;
        private final String correo;
        private final String telefono;
        private final String nombreLiga;
        private final String nombreUsuario;
        private final String metodoPago;
        private final BigDecimal precio;
        private final String periodoVigencia;
        private final String reciboTipo;
        private final String reciboNombre;
        private final String numeroComprobante;
        private final BigDecimal montoDeclarado;
        private final UUID idUsuario;
        private final UUID idLiga;
        private final boolean reciboValidado;
        private final OffsetDateTime fechaValidacion;
        private final String usuarioValidacion;
        private final boolean vigenciaAmpliada;
        private final OffsetDateTime fechaAmpliacion;
        private final boolean reciboRechazado;
        private final String motivoRechazo;
        private final OffsetDateTime fechaRechazo;
        private final String usuarioRechazo;
        private final OffsetDateTime fechaCreacion;
        private final OffsetDateTime fechaModificacion;
        private final String usuarioCreacion;
        private final String usuarioModificacion;
        private final String estado;
        private final LocalDate validUntil;
        private final List<PagoView> pagos;

        public SuscripcionView(UUID id, UUID idPlanSuscripcion, String nombres, String cedula, String correo,
                               String telefono, String nombreLiga, String nombreUsuario, String metodoPago, BigDecimal precio,
                               String periodoVigencia, String reciboTipo, String reciboNombre,
                               String numeroComprobante, BigDecimal montoDeclarado, UUID idUsuario,
                               UUID idLiga, boolean reciboValidado, OffsetDateTime fechaValidacion,
                               String usuarioValidacion, boolean vigenciaAmpliada, OffsetDateTime fechaAmpliacion,
                               boolean reciboRechazado, String motivoRechazo, OffsetDateTime fechaRechazo,
                               String usuarioRechazo, OffsetDateTime fechaCreacion, OffsetDateTime fechaModificacion,
                               String usuarioCreacion, String usuarioModificacion, String estado,
                               LocalDate validUntil, List<PagoView> pagos) {
            this.id = id;
            this.idPlanSuscripcion = idPlanSuscripcion;
            this.nombres = nombres;
            this.cedula = cedula;
            this.correo = correo;
            this.telefono = telefono;
            this.nombreLiga = nombreLiga;
            this.nombreUsuario = nombreUsuario;
            this.metodoPago = metodoPago;
            this.precio = precio;
            this.periodoVigencia = periodoVigencia;
            this.reciboTipo = reciboTipo;
            this.reciboNombre = reciboNombre;
            this.numeroComprobante = numeroComprobante;
            this.montoDeclarado = montoDeclarado;
            this.idUsuario = idUsuario;
            this.idLiga = idLiga;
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
            this.validUntil = validUntil;
            this.pagos = pagos == null ? Collections.emptyList() : pagos;
        }

        public UUID getId() {
            return id;
        }

        public UUID getIdPlanSuscripcion() {
            return idPlanSuscripcion;
        }

        public String getNombres() {
            return nombres;
        }

        public String getCedula() {
            return cedula;
        }

        public String getCorreo() {
            return correo;
        }

        public String getTelefono() {
            return telefono;
        }

        public String getNombreLiga() {
            return nombreLiga;
        }

        public String getNombreUsuario() {
            return nombreUsuario;
        }

        public String getMetodoPago() {
            return metodoPago;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public String getReciboTipo() {
            return reciboTipo;
        }

        public String getReciboNombre() {
            return reciboNombre;
        }

        public String getNumeroComprobante() {
            return numeroComprobante;
        }

        public BigDecimal getMontoDeclarado() {
            return montoDeclarado;
        }

        public UUID getIdUsuario() {
            return idUsuario;
        }

        public UUID getIdLiga() {
            return idLiga;
        }

        public boolean isReciboValidado() {
            return reciboValidado;
        }

        public OffsetDateTime getFechaValidacion() {
            return fechaValidacion;
        }

        public String getUsuarioValidacion() {
            return usuarioValidacion;
        }

        public boolean isVigenciaAmpliada() {
            return vigenciaAmpliada;
        }

        public OffsetDateTime getFechaAmpliacion() {
            return fechaAmpliacion;
        }

        public boolean isReciboRechazado() {
            return reciboRechazado;
        }

        public String getMotivoRechazo() {
            return motivoRechazo;
        }

        public OffsetDateTime getFechaRechazo() {
            return fechaRechazo;
        }

        public String getUsuarioRechazo() {
            return usuarioRechazo;
        }

        public OffsetDateTime getFechaCreacion() {
            return fechaCreacion;
        }

        public OffsetDateTime getFechaModificacion() {
            return fechaModificacion;
        }

        public String getUsuarioCreacion() {
            return usuarioCreacion;
        }

        public String getUsuarioModificacion() {
            return usuarioModificacion;
        }

        public String getEstado() {
            return estado;
        }

        public LocalDate getValidUntil() {
            return validUntil;
        }

        public List<PagoView> getPagos() {
            return pagos;
        }
    }

    public static class PagoView {
        private final UUID id;
        private final UUID idPlanSuscripcion;
        private final String metodoPago;
        private final BigDecimal precio;
        private final String periodoVigencia;
        private final String reciboTipo;
        private final String reciboNombre;
        private final String numeroComprobante;
        private final BigDecimal montoDeclarado;
        private final boolean reciboValidado;
        private final OffsetDateTime fechaValidacion;
        private final String usuarioValidacion;
        private final boolean vigenciaAmpliada;
        private final OffsetDateTime fechaAmpliacion;
        private final boolean reciboRechazado;
        private final String motivoRechazo;
        private final OffsetDateTime fechaRechazo;
        private final String usuarioRechazo;
        private final OffsetDateTime fechaCreacion;
        private final String estado;

        public PagoView(UUID id, UUID idPlanSuscripcion, String metodoPago, BigDecimal precio, String periodoVigencia,
                        String reciboTipo, String reciboNombre, String numeroComprobante, BigDecimal montoDeclarado,
                        boolean reciboValidado, OffsetDateTime fechaValidacion,
                        String usuarioValidacion, boolean vigenciaAmpliada, OffsetDateTime fechaAmpliacion,
                        boolean reciboRechazado, String motivoRechazo, OffsetDateTime fechaRechazo, String usuarioRechazo,
                        OffsetDateTime fechaCreacion, String estado) {
            this.id = id;
            this.idPlanSuscripcion = idPlanSuscripcion;
            this.metodoPago = metodoPago;
            this.precio = precio;
            this.periodoVigencia = periodoVigencia;
            this.reciboTipo = reciboTipo;
            this.reciboNombre = reciboNombre;
            this.numeroComprobante = numeroComprobante;
            this.montoDeclarado = montoDeclarado;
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
            this.estado = estado;
        }

        public UUID getId() {
            return id;
        }

        public UUID getIdPlanSuscripcion() {
            return idPlanSuscripcion;
        }

        public String getMetodoPago() {
            return metodoPago;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public String getReciboTipo() {
            return reciboTipo;
        }

        public String getReciboNombre() {
            return reciboNombre;
        }

        public String getNumeroComprobante() {
            return numeroComprobante;
        }

        public BigDecimal getMontoDeclarado() {
            return montoDeclarado;
        }

        public boolean isReciboValidado() {
            return reciboValidado;
        }

        public OffsetDateTime getFechaValidacion() {
            return fechaValidacion;
        }

        public String getUsuarioValidacion() {
            return usuarioValidacion;
        }

        public boolean isVigenciaAmpliada() {
            return vigenciaAmpliada;
        }

        public OffsetDateTime getFechaAmpliacion() {
            return fechaAmpliacion;
        }

        public boolean isReciboRechazado() {
            return reciboRechazado;
        }

        public String getMotivoRechazo() {
            return motivoRechazo;
        }

        public OffsetDateTime getFechaRechazo() {
            return fechaRechazo;
        }

        public String getUsuarioRechazo() {
            return usuarioRechazo;
        }

        public OffsetDateTime getFechaCreacion() {
            return fechaCreacion;
        }

        public String getEstado() {
            return estado;
        }
    }

    public static class MiaView {
        private final UUID id;
        private final String nombreLiga;
        private final UUID idPlanSuscripcion;
        private final String nombrePlan;
        private final String periodoVigencia;
        private final BigDecimal precio;
        private final java.time.LocalDate validFrom;
        private final java.time.LocalDate validUntil;
        private final boolean ligaVencida;
        private final boolean pagoPendiente;
        private final String motivoRechazo;
        private final String estado;

        public MiaView(UUID id, String nombreLiga, UUID idPlanSuscripcion, String nombrePlan, String periodoVigencia,
                       BigDecimal precio, java.time.LocalDate validFrom, java.time.LocalDate validUntil,
                       boolean ligaVencida, boolean pagoPendiente, String motivoRechazo, String estado) {
            this.id = id;
            this.nombreLiga = nombreLiga;
            this.idPlanSuscripcion = idPlanSuscripcion;
            this.nombrePlan = nombrePlan;
            this.periodoVigencia = periodoVigencia;
            this.precio = precio;
            this.validFrom = validFrom;
            this.validUntil = validUntil;
            this.ligaVencida = ligaVencida;
            this.pagoPendiente = pagoPendiente;
            this.motivoRechazo = motivoRechazo;
            this.estado = estado;
        }

        public UUID getId() {
            return id;
        }

        public String getNombreLiga() {
            return nombreLiga;
        }

        public UUID getIdPlanSuscripcion() {
            return idPlanSuscripcion;
        }

        public String getNombrePlan() {
            return nombrePlan;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public java.time.LocalDate getValidFrom() {
            return validFrom;
        }

        public java.time.LocalDate getValidUntil() {
            return validUntil;
        }

        public boolean isLigaVencida() {
            return ligaVencida;
        }

        public boolean isPagoPendiente() {
            return pagoPendiente;
        }

        public String getMotivoRechazo() {
            return motivoRechazo;
        }

        public String getEstado() {
            return estado;
        }
    }

    public static class PagoPendienteView {
        private final UUID idSuscripcion;
        private final UUID idPago;
        private final String nombreLiga;
        private final String periodoVigencia;
        private final java.time.OffsetDateTime fechaCreacion;

        public PagoPendienteView(UUID idSuscripcion, UUID idPago, String nombreLiga, String periodoVigencia,
                                 java.time.OffsetDateTime fechaCreacion) {
            this.idSuscripcion = idSuscripcion;
            this.idPago = idPago;
            this.nombreLiga = nombreLiga;
            this.periodoVigencia = periodoVigencia;
            this.fechaCreacion = fechaCreacion;
        }

        public UUID getIdSuscripcion() {
            return idSuscripcion;
        }

        public UUID getIdPago() {
            return idPago;
        }

        public String getNombreLiga() {
            return nombreLiga;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public java.time.OffsetDateTime getFechaCreacion() {
            return fechaCreacion;
        }
    }

    public static class ReciboView {
        private final byte[] contenido;
        private final String tipo;
        private final String nombre;

        public ReciboView(byte[] contenido, String tipo, String nombre) {
            this.contenido = contenido;
            this.tipo = tipo;
            this.nombre = nombre;
        }

        public byte[] getContenido() {
            return contenido;
        }

        public String getTipo() {
            return tipo;
        }

        public String getNombre() {
            return nombre;
        }
    }

    public static class HistorialPagoView {
        private final UUID id;
        private final OffsetDateTime fechaCreacion;
        private final String nombrePlan;
        private final String periodoVigencia;
        private final BigDecimal precio;
        private final String numeroComprobante;
        private final String reciboNombre;
        private final BigDecimal montoDeclarado;
        private final String estadoPago;
        private final String motivoRechazo;

        public HistorialPagoView(UUID id, OffsetDateTime fechaCreacion, String nombrePlan, String periodoVigencia,
                                 BigDecimal precio, String numeroComprobante, String reciboNombre,
                                 BigDecimal montoDeclarado, String estadoPago, String motivoRechazo) {
            this.id = id;
            this.fechaCreacion = fechaCreacion;
            this.nombrePlan = nombrePlan;
            this.periodoVigencia = periodoVigencia;
            this.precio = precio;
            this.numeroComprobante = numeroComprobante;
            this.reciboNombre = reciboNombre;
            this.montoDeclarado = montoDeclarado;
            this.estadoPago = estadoPago;
            this.motivoRechazo = motivoRechazo;
        }

        public UUID getId() {
            return id;
        }

        public OffsetDateTime getFechaCreacion() {
            return fechaCreacion;
        }

        public String getNombrePlan() {
            return nombrePlan;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public String getNumeroComprobante() {
            return numeroComprobante;
        }

        public String getReciboNombre() {
            return reciboNombre;
        }

        public BigDecimal getMontoDeclarado() {
            return montoDeclarado;
        }

        public String getEstadoPago() {
            return estadoPago;
        }

        public String getMotivoRechazo() {
            return motivoRechazo;
        }
    }

    public static class ReportePagoFilaView {
        private final UUID idPago;
        private final UUID idSuscripcion;
        private final OffsetDateTime fechaCreacion;
        private final String nombreLiga;
        private final String nombrePlan;
        private final String periodoVigencia;
        private final BigDecimal precio;
        private final BigDecimal montoDeclarado;
        private final String numeroComprobante;
        private final String estadoPago;
        private final String motivoRechazo;

        public ReportePagoFilaView(UUID idPago, UUID idSuscripcion, OffsetDateTime fechaCreacion, String nombreLiga,
                                   String nombrePlan, String periodoVigencia, BigDecimal precio, BigDecimal montoDeclarado,
                                   String numeroComprobante, String estadoPago, String motivoRechazo) {
            this.idPago = idPago;
            this.idSuscripcion = idSuscripcion;
            this.fechaCreacion = fechaCreacion;
            this.nombreLiga = nombreLiga;
            this.nombrePlan = nombrePlan;
            this.periodoVigencia = periodoVigencia;
            this.precio = precio;
            this.montoDeclarado = montoDeclarado;
            this.numeroComprobante = numeroComprobante;
            this.estadoPago = estadoPago;
            this.motivoRechazo = motivoRechazo;
        }

        public UUID getIdPago() {
            return idPago;
        }

        public UUID getIdSuscripcion() {
            return idSuscripcion;
        }

        public OffsetDateTime getFechaCreacion() {
            return fechaCreacion;
        }

        public String getNombreLiga() {
            return nombreLiga;
        }

        public String getNombrePlan() {
            return nombrePlan;
        }

        public String getPeriodoVigencia() {
            return periodoVigencia;
        }

        public BigDecimal getPrecio() {
            return precio;
        }

        public BigDecimal getMontoDeclarado() {
            return montoDeclarado;
        }

        public String getNumeroComprobante() {
            return numeroComprobante;
        }

        public String getEstadoPago() {
            return estadoPago;
        }

        public String getMotivoRechazo() {
            return motivoRechazo;
        }
    }

    public static class ReportePagosView {
        private final List<ReportePagoFilaView> pagos;
        private final int cantidad;
        private final BigDecimal totalValidado;

        public ReportePagosView(List<ReportePagoFilaView> pagos, int cantidad, BigDecimal totalValidado) {
            this.pagos = pagos == null ? Collections.emptyList() : pagos;
            this.cantidad = cantidad;
            this.totalValidado = totalValidado;
        }

        public List<ReportePagoFilaView> getPagos() {
            return pagos;
        }

        public int getCantidad() {
            return cantidad;
        }

        public BigDecimal getTotalValidado() {
            return totalValidado;
        }
    }
}
