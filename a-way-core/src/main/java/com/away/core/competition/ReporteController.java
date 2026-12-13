package com.away.core.competition;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/reportes")
public class ReporteController {

    private final ReporteTarjetasService tarjetas;
    private final ReporteJugadoresService jugadores;
    private final ReporteCobrosService reporteCobros;
    private final ReportePagoArbitrosService pagoArbitros;
    private final ReporteHorariosService reporteHorarios;
    private final ReporteGoleadoresService reporteGoleadores;
    private final ReporteCalendarioService reporteCalendario;

    public ReporteController(ReporteTarjetasService tarjetas, ReporteJugadoresService jugadores,
                             ReporteCobrosService reporteCobros, ReportePagoArbitrosService pagoArbitros,
                             ReporteHorariosService reporteHorarios, ReporteGoleadoresService reporteGoleadores,
                             ReporteCalendarioService reporteCalendario) {
        this.tarjetas = tarjetas;
        this.jugadores = jugadores;
        this.reporteCobros = reporteCobros;
        this.pagoArbitros = pagoArbitros;
        this.reporteHorarios = reporteHorarios;
        this.reporteGoleadores = reporteGoleadores;
        this.reporteCalendario = reporteCalendario;
    }

    @GetMapping(value = "/tarjetas-suspensiones", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> tarjetas(@RequestParam UUID editionId,
                                           @RequestParam(required = false) UUID categoryId,
                                           @RequestParam String fecha) {
        byte[] pdf = tarjetas.tarjetasYSuspensiones(editionId, categoryId, LocalDate.parse(fecha));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"amonestados-suspendidos.pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/cobros", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> cobros(@RequestParam UUID editionId,
                                         @RequestParam(required = false) UUID categoryId,
                                         @RequestParam String fecha) {
        byte[] pdf = reporteCobros.cobros(editionId, categoryId, LocalDate.parse(fecha));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"cobros.pdf\"")
                .body(pdf);
    }

    @GetMapping("/cobros/vista")
    public ReporteCobrosService.CobrosVista cobrosVista(@RequestParam UUID editionId,
                                                        @RequestParam(required = false) UUID categoryId,
                                                        @RequestParam String fecha) {
        return reporteCobros.vista(editionId, categoryId, LocalDate.parse(fecha));
    }

    @GetMapping(value = "/pago-arbitros", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pagoArbitros(@RequestParam UUID editionId,
                                               @RequestParam(required = false) UUID categoryId,
                                               @RequestParam String fecha) {
        byte[] pdf = pagoArbitros.pago(editionId, categoryId, LocalDate.parse(fecha));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"pago-arbitros.pdf\"")
                .body(pdf);
    }

    @GetMapping("/pago-arbitros/vista")
    public ReportePagoArbitrosService.PagoArbitrosVista pagoArbitrosVista(@RequestParam UUID editionId,
                                                                          @RequestParam(required = false) UUID categoryId,
                                                                          @RequestParam String fecha) {
        return pagoArbitros.vista(editionId, categoryId, LocalDate.parse(fecha));
    }

    @GetMapping(value = "/horarios", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> horarios(@RequestParam UUID editionId,
                                           @RequestParam(required = false) UUID categoryId,
                                           @RequestParam(required = false) String fecha,
                                           @RequestParam(required = false, defaultValue = "JORNADA") String orden) {
        LocalDate dia = fecha == null || fecha.isBlank() ? null : LocalDate.parse(fecha);
        byte[] pdf = reporteHorarios.horarios(editionId, categoryId, dia, orden);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"horarios.pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/goleadores", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> goleadores(@RequestParam UUID editionId,
                                             @RequestParam UUID categoryId,
                                             @RequestParam String fecha,
                                             @RequestParam(required = false) UUID teamId,
                                             @RequestParam(required = false) String numero,
                                             @RequestParam(required = false) String nombre) {
        byte[] pdf = reporteGoleadores.pdf(editionId, categoryId, LocalDate.parse(fecha), teamId, numero, nombre);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"goleadores.pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/goleadores/detalle", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> goleadoresDetalle(@RequestParam UUID editionId,
                                                    @RequestParam UUID categoryId,
                                                    @RequestParam String fecha,
                                                    @RequestParam(required = false) UUID teamId,
                                                    @RequestParam(required = false) String numero,
                                                    @RequestParam(required = false) String nombre) {
        byte[] pdf = reporteGoleadores.detalle(editionId, categoryId, LocalDate.parse(fecha), teamId, numero, nombre);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"goleadores-detalle.pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/jugadores-por-equipo", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> jugadores(@RequestParam UUID editionId, @RequestParam UUID categoryId) {
        byte[] pdf = jugadores.jugadoresPorEquipo(editionId, categoryId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"jugadores-por-equipo.pdf\"")
                .body(pdf);
    }

    @GetMapping(value = "/calendario", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> calendario(@RequestParam UUID categoryId,
                                             @RequestParam(required = false) UUID groupId,
                                             @RequestParam(defaultValue = "false") boolean todos,
                                             @RequestParam(required = false) String desde) {
        LocalDate fechaDesde = desde == null || desde.isBlank() ? null : LocalDate.parse(desde);
        byte[] pdf = reporteCalendario.calendario(categoryId, groupId, todos, fechaDesde);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"calendario.pdf\"")
                .body(pdf);
    }
}
