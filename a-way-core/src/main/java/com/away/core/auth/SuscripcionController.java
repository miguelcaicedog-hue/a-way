package com.away.core.auth;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/suscripciones")
public class SuscripcionController {

    private final SuscripcionService suscripciones;

    public SuscripcionController(SuscripcionService suscripciones) {
        this.suscripciones = suscripciones;
    }

    @GetMapping("/planes")
    public List<SuscripcionViews.PlanPublicoView> planes() {
        return suscripciones.planesActivos();
    }

    @PostMapping(value = "/iniciar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SuscripcionViews.IniciarView iniciar(@RequestParam UUID idPlanSuscripcion,
                                               @RequestParam String nombres,
                                               @RequestParam String cedula,
                                               @RequestParam String correo,
                                               @RequestParam String telefono,
                                               @RequestParam String nombreLiga,
                                               @RequestParam String nombreUsuario,
                                               @RequestParam String password,
                                               @RequestParam String metodoPago,
                                               @RequestParam String numeroComprobante,
                                               @RequestParam String montoDeclarado,
                                               @RequestParam("recibo") MultipartFile recibo) {
        return suscripciones.iniciar(idPlanSuscripcion, nombres, cedula, correo, telefono, nombreLiga, nombreUsuario,
                password, metodoPago, numeroComprobante, montoDeclarado, recibo);
    }

    @PostMapping("/confirmar")
    public SuscripcionViews.ConfirmarView confirmar(@Valid @RequestBody SuscripcionViews.ConfirmarRequest request) {
        return suscripciones.confirmar(request.getIdSuscripcionPendiente(), request.getToken());
    }

    @PostMapping("/reenviar")
    public SuscripcionViews.IniciarView reenviar(@Valid @RequestBody SuscripcionViews.ReenviarRequest request) {
        return suscripciones.reenviar(request.getIdSuscripcionPendiente());
    }

    @GetMapping("/mia")
    public SuscripcionViews.MiaView mia() {
        return suscripciones.mia();
    }

    @GetMapping("/mia/pagos")
    public List<SuscripcionViews.HistorialPagoView> historialPagos() {
        return suscripciones.historialPagos();
    }

    @GetMapping("/mia/pagos/{idPago}/recibo")
    public ResponseEntity<byte[]> reciboPagoMio(@PathVariable UUID idPago) {
        return archivoRecibo(suscripciones.reciboPagoMio(idPago));
    }

    @PostMapping(value = "/mia/pagos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SuscripcionViews.MiaView pagar(@RequestParam UUID idPlanSuscripcion,
                                          @RequestParam String numeroComprobante,
                                          @RequestParam String montoDeclarado,
                                          @RequestParam("recibo") MultipartFile recibo) {
        return suscripciones.registrarPago(idPlanSuscripcion, numeroComprobante, montoDeclarado, recibo);
    }

    @PutMapping(value = "/mia/pagos/recibo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SuscripcionViews.MiaView reemplazarRecibo(@RequestParam String numeroComprobante,
                                                    @RequestParam String montoDeclarado,
                                                    @RequestParam("recibo") MultipartFile recibo) {
        return suscripciones.reemplazarRecibo(numeroComprobante, montoDeclarado, recibo);
    }

    @GetMapping("/pagos-pendientes")
    public List<SuscripcionViews.PagoPendienteView> pagosPendientes() {
        return suscripciones.pagosPendientes();
    }

    @GetMapping("/reporte-pagos")
    public SuscripcionViews.ReportePagosView reportePagos(@RequestParam(required = false) String desde,
                                                         @RequestParam(required = false) String hasta,
                                                         @RequestParam(required = false) String nombreLiga,
                                                         @RequestParam(required = false) String estado,
                                                         @RequestParam(required = false) String periodo) {
        return suscripciones.reportePagos(desde, hasta, nombreLiga, estado, periodo);
    }

    @GetMapping
    public List<SuscripcionViews.SuscripcionView> listar(@RequestParam(required = false) String nombreLiga,
                                                         @RequestParam(required = false) String cedula,
                                                         @RequestParam(required = false) String correo,
                                                         @RequestParam(required = false) String estado) {
        return suscripciones.listar(nombreLiga, cedula, correo, estado);
    }

    @GetMapping("/{id}")
    public SuscripcionViews.SuscripcionView detalle(@PathVariable UUID id) {
        return suscripciones.detalle(id);
    }

    @GetMapping("/{id}/recibo")
    public ResponseEntity<byte[]> recibo(@PathVariable UUID id) {
        return archivoRecibo(suscripciones.recibo(id));
    }

    @GetMapping("/{id}/pagos/{idPago}/recibo")
    public ResponseEntity<byte[]> reciboPago(@PathVariable UUID id, @PathVariable UUID idPago) {
        return archivoRecibo(suscripciones.reciboPago(id, idPago));
    }

    private ResponseEntity<byte[]> archivoRecibo(SuscripcionViews.ReciboView recibo) {
        if (recibo.getContenido() == null || recibo.getTipo() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(recibo.getTipo()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + recibo.getNombre() + "\"")
                .body(recibo.getContenido());
    }

    @PostMapping(value = "/{id}/pagos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SuscripcionViews.SuscripcionView registrarPago(@PathVariable UUID id,
                                                         @RequestParam UUID idPlanSuscripcion,
                                                         @RequestParam String metodoPago,
                                                         @RequestParam(required = false) String numeroComprobante,
                                                         @RequestParam String montoDeclarado,
                                                         @RequestParam(value = "recibo", required = false) MultipartFile recibo) {
        return suscripciones.registrarPagoMaster(id, idPlanSuscripcion, metodoPago, numeroComprobante, montoDeclarado, recibo);
    }

    @PostMapping("/{id}/validar")
    public SuscripcionViews.SuscripcionView validar(@PathVariable UUID id) {
        return suscripciones.validar(id);
    }

    @PostMapping("/{id}/pagos/{idPago}/validar")
    public SuscripcionViews.SuscripcionView validarPago(@PathVariable UUID id, @PathVariable UUID idPago) {
        return suscripciones.validar(id, idPago);
    }

    @PostMapping("/{id}/rechazar")
    public SuscripcionViews.SuscripcionView rechazar(@PathVariable UUID id,
                                                     @RequestBody SuscripcionViews.RechazarRequest request) {
        return suscripciones.rechazar(id, request == null ? null : request.getMotivo());
    }

    @PostMapping("/{id}/pagos/{idPago}/rechazar")
    public SuscripcionViews.SuscripcionView rechazarPago(@PathVariable UUID id, @PathVariable UUID idPago,
                                                        @RequestBody SuscripcionViews.RechazarRequest request) {
        return suscripciones.rechazar(id, idPago, request == null ? null : request.getMotivo());
    }

    @PostMapping("/{id}/ampliar")
    public SuscripcionViews.SuscripcionView ampliar(@PathVariable UUID id) {
        return suscripciones.ampliar(id);
    }

    @PostMapping("/{id}/inactivar")
    public SuscripcionViews.SuscripcionView inactivar(@PathVariable UUID id) {
        return suscripciones.inactivar(id);
    }

    @PostMapping("/{id}/activar")
    public SuscripcionViews.SuscripcionView activar(@PathVariable UUID id) {
        return suscripciones.activar(id);
    }
}
