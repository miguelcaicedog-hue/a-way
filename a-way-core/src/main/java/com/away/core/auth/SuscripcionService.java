package com.away.core.auth;

import com.away.core.competition.CompetitionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class SuscripcionService {

    private static final int MAX_RECIBO = 10_000_000;
    private static final ZoneId GUAYAQUIL = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Logger LOG = LoggerFactory.getLogger(SuscripcionService.class);

    private final PlanSuscripcionRepository planes;
    private final SuscripcionPendienteRepository pendientes;
    private final SuscripcionRepository suscripciones;
    private final PagoSuscripcionRepository pagos;
    private final AppUserRepository users;
    private final LeagueMembershipRepository memberships;
    private final UsuarioLeagueRepository leagues;
    private final CompetitionService competition;
    private final ClaveService claves;
    private final CorreoService correo;
    private final PasswordEncoder passwords;
    private final SuscripcionProperties propiedades;
    private final SecureRandom random = new SecureRandom();

    public SuscripcionService(PlanSuscripcionRepository planes,
                              SuscripcionPendienteRepository pendientes,
                              SuscripcionRepository suscripciones,
                              PagoSuscripcionRepository pagos,
                              AppUserRepository users,
                              LeagueMembershipRepository memberships,
                              UsuarioLeagueRepository leagues,
                              CompetitionService competition,
                              ClaveService claves,
                              CorreoService correo,
                              PasswordEncoder passwords,
                              SuscripcionProperties propiedades) {
        this.planes = planes;
        this.pendientes = pendientes;
        this.suscripciones = suscripciones;
        this.pagos = pagos;
        this.users = users;
        this.memberships = memberships;
        this.leagues = leagues;
        this.competition = competition;
        this.claves = claves;
        this.correo = correo;
        this.passwords = passwords;
        this.propiedades = propiedades;
    }

    @Transactional(readOnly = true)
    public List<SuscripcionViews.PlanPublicoView> planesActivos() {
        return planes.findByEstadoOrderByOrdenAscNombreAsc("ACTIVO").stream()
                .sorted(Comparator.comparing(PlanSuscripcion::getOrden, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(PlanSuscripcion::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(plan -> new SuscripcionViews.PlanPublicoView(
                        plan.getId(), plan.getNombre(), plan.getPeriodoVigencia(), plan.getPrecio(), plan.getOrden()))
                .collect(Collectors.toList());
    }

    @Transactional
    public SuscripcionViews.IniciarView iniciar(UUID idPlanSuscripcion,
                                               String nombres,
                                               String cedula,
                                               String correoTexto,
                                               String telefonoTexto,
                                               String nombreLiga,
                                               String nombreUsuario,
                                               String password,
                                               String metodoPago,
                                               String numeroComprobante,
                                               String montoDeclarado,
                                               MultipartFile recibo) {
        PlanSuscripcion plan = planActivo(idPlanSuscripcion);
        String nombresOk = textoObligatorio(nombres, 160, "Los nombres son obligatorios");
        String cedulaOk = cedula(cedula);
        String correoOk = correo(correoTexto);
        String telefonoOk = telefono(telefonoTexto);
        String ligaOk = textoObligatorio(nombreLiga, 160, "El nombre de la liga es obligatorio")
                .toUpperCase(Locale.ROOT);
        String usuarioOk = usuario(nombreUsuario);
        String clave = password == null ? "" : password;
        claves.validarNueva(clave);
        String metodo = metodo(metodoPago);
        String comprobanteOk = numeroComprobante(numeroComprobante);
        BigDecimal montoOk = montoDeclarado(montoDeclarado);
        ReciboLeido archivo = leerRecibo(recibo);

        SuscripcionPendiente reutilizar = asegurarUnicidad(correoOk, cedulaOk, usuarioOk, null);
        String token = generarToken();
        OffsetDateTime ahora = OffsetDateTime.now();
        SuscripcionPendiente pendiente = reutilizar == null ? new SuscripcionPendiente() : reutilizar;
        if (pendiente.getId() == null) {
            pendiente.setId(UUID.randomUUID());
            pendiente.setFechaCreacion(ahora);
            pendiente.setUsuarioCreacion(usuarioOk);
        }
        pendiente.setIdPlanSuscripcion(plan.getId());
        pendiente.setNombres(nombresOk);
        pendiente.setCedula(cedulaOk);
        pendiente.setCorreo(correoOk);
        pendiente.setTelefono(telefonoOk);
        pendiente.setNombreLiga(ligaOk);
        pendiente.setNombreUsuario(usuarioOk);
        pendiente.setHashClave(passwords.encode(clave));
        pendiente.setMetodoPago(metodo);
        pendiente.setPrecio(plan.getPrecio());
        pendiente.setPeriodoVigencia(plan.getPeriodoVigencia());
        pendiente.setNumeroComprobante(comprobanteOk);
        pendiente.setMontoDeclarado(montoOk);
        pendiente.setRecibo(archivo.contenido);
        pendiente.setReciboTipo(archivo.tipo);
        pendiente.setReciboNombre(archivo.nombre);
        pendiente.setHashToken(passwords.encode(token));
        pendiente.setFechaVenceToken(ahora.plusMinutes(30));
        pendiente.setFechaModificacion(ahora);
        pendiente.setUsuarioModificacion(usuarioOk);
        pendiente.setEstado("ACTIVO");
        pendientes.save(pendiente);
        if (!correo.enviarTokenSuscripcion(correoOk, nombresOk, token)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo enviar el correo de confirmación");
        }
        return new SuscripcionViews.IniciarView(pendiente.getId());
    }

    @Transactional
    public SuscripcionViews.ConfirmarView confirmar(UUID idSuscripcionPendiente, String token) {
        if (idSuscripcionPendiente == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción pendiente es obligatoria");
        }
        SuscripcionPendiente pendiente = pendientes.findById(idSuscripcionPendiente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción pendiente no existe"));
        if (!"ACTIVO".equals(pendiente.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción pendiente ya no está disponible");
        }
        String codigo = token == null ? "" : token.trim();
        if (!codigo.matches("\\d{4}")
                || pendiente.getHashToken() == null
                || !passwords.matches(codigo, pendiente.getHashToken())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El token no es válido");
        }
        if (pendiente.getFechaVenceToken() == null
                || !pendiente.getFechaVenceToken().isAfter(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El token venció");
        }
        asegurarUnicidad(pendiente.getCorreo(), pendiente.getCedula(), pendiente.getNombreUsuario(), pendiente.getId());

        String actor = pendiente.getNombreUsuario();
        OffsetDateTime ahora = OffsetDateTime.now();
        AppUser user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setUsername(actor);
        user.setEmail(pendiente.getCorreo());
        user.setPasswordHash(pendiente.getHashClave());
        user.setDisplayName(pendiente.getNombres());
        user.setMaster(false);
        user.setEstado("ACTIVO");
        user.setClaveTemporal(false);
        user.setFechaCreacion(ahora);
        user.setFechaModificacion(ahora);
        user.setUsuarioCreacion(actor);
        user.setUsuarioModificacion(actor);
        users.save(user);

        LocalDate hoy = LocalDate.now();
        League league = competition.crearLigaParaSuscripcion(
                pendiente.getNombreLiga(), hoy, hoy.plusDays(14), actor);

        LeagueMembership membership = new LeagueMembership();
        membership.setId(UUID.randomUUID());
        membership.setUser(user);
        membership.setLeague(league);
        membership.setRole("ADMINISTRATIVO");
        memberships.save(membership);

        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setId(UUID.randomUUID());
        suscripcion.setIdPlanSuscripcion(pendiente.getIdPlanSuscripcion());
        suscripcion.setNombres(pendiente.getNombres());
        suscripcion.setCedula(pendiente.getCedula());
        suscripcion.setCorreo(pendiente.getCorreo());
        suscripcion.setTelefono(pendiente.getTelefono());
        suscripcion.setNombreLiga(pendiente.getNombreLiga());
        suscripcion.setNombreUsuario(pendiente.getNombreUsuario());
        suscripcion.setHashClave(pendiente.getHashClave());
        suscripcion.setMetodoPago(pendiente.getMetodoPago());
        suscripcion.setPrecio(pendiente.getPrecio());
        suscripcion.setPeriodoVigencia(pendiente.getPeriodoVigencia());
        suscripcion.setIdUsuario(user.getId());
        suscripcion.setIdLiga(league.getId());
        suscripcion.setFechaCreacion(ahora);
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioCreacion(actor);
        suscripcion.setUsuarioModificacion(actor);
        suscripcion.setEstado("PENDIENTE");
        suscripciones.save(suscripcion);

        PagoSuscripcion pago = new PagoSuscripcion();
        pago.setId(UUID.randomUUID());
        pago.setIdSuscripcion(suscripcion.getId());
        pago.setIdPlanSuscripcion(pendiente.getIdPlanSuscripcion());
        pago.setMetodoPago(pendiente.getMetodoPago());
        pago.setPrecio(pendiente.getPrecio());
        pago.setPeriodoVigencia(pendiente.getPeriodoVigencia());
        pago.setNumeroComprobante(pendiente.getNumeroComprobante() == null ? "" : pendiente.getNumeroComprobante());
        pago.setMontoDeclarado(pendiente.getMontoDeclarado() == null ? pendiente.getPrecio() : pendiente.getMontoDeclarado());
        pago.setRecibo(pendiente.getRecibo());
        pago.setReciboTipo(pendiente.getReciboTipo());
        pago.setReciboNombre(pendiente.getReciboNombre());
        pago.setReciboValidado(false);
        pago.setReciboRechazado(false);
        pago.setVigenciaAmpliada(false);
        pago.setFechaCreacion(ahora);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioCreacion(actor);
        pago.setUsuarioModificacion(actor);
        pago.setEstado("ACTIVO");
        pagos.save(pago);

        pendiente.setEstado("ELIMINADO");
        pendiente.setFechaModificacion(ahora);
        pendiente.setUsuarioModificacion(actor);
        pendientes.save(pendiente);
        avisarMasterPagoNuevo(suscripcion.getNombreLiga(), pago.getPeriodoVigencia());

        return new SuscripcionViews.ConfirmarView(suscripcion.getId(), user.getId(), league.getId(), actor);
    }

    @Transactional
    public SuscripcionViews.IniciarView reenviar(UUID idSuscripcionPendiente) {
        if (idSuscripcionPendiente == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción pendiente es obligatoria");
        }
        SuscripcionPendiente pendiente = pendientes.findById(idSuscripcionPendiente)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción pendiente no existe"));
        if (!"ACTIVO".equals(pendiente.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción pendiente ya no está disponible");
        }
        String token = generarToken();
        OffsetDateTime ahora = OffsetDateTime.now();
        pendiente.setHashToken(passwords.encode(token));
        pendiente.setFechaVenceToken(ahora.plusMinutes(30));
        pendiente.setFechaModificacion(ahora);
        pendiente.setUsuarioModificacion(pendiente.getNombreUsuario());
        pendientes.save(pendiente);
        if (!correo.enviarTokenSuscripcion(pendiente.getCorreo(), pendiente.getNombres(), token)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo enviar el correo de confirmación");
        }
        return new SuscripcionViews.IniciarView(pendiente.getId());
    }

    @Transactional(readOnly = true)
    public List<SuscripcionViews.SuscripcionView> listar(String nombreLiga, String cedula, String correo, String estado) {
        exigirMaster();
        String liga = like(nombreLiga);
        String cedulaFiltro = like(cedula);
        String correoFiltro = like(correo);
        Boolean validado = validadoDe(estado);
        boolean filtrarValidado = validado != null;
        boolean valorValidado = Boolean.TRUE.equals(validado);
        return suscripciones.buscar(liga, cedulaFiltro, correoFiltro, filtrarValidado, valorValidado).stream()
                .map(this::vista)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<SuscripcionViews.PagoPendienteView> pagosPendientes() {
        exigirMaster();
        List<SuscripcionViews.PagoPendienteView> vista = new java.util.ArrayList<SuscripcionViews.PagoPendienteView>();
        for (PagoSuscripcion pago : pagos.buscarPendientesVista()) {
            Suscripcion suscripcion = suscripciones.findById(pago.getIdSuscripcion()).orElse(null);
            if (suscripcion == null || "ELIMINADO".equals(suscripcion.getEstado())) {
                continue;
            }
            vista.add(new SuscripcionViews.PagoPendienteView(
                    suscripcion.getId(),
                    pago.getId(),
                    suscripcion.getNombreLiga(),
                    pago.getPeriodoVigencia(),
                    pago.getFechaCreacion()));
        }
        return vista;
    }

    @Transactional(readOnly = true)
    public SuscripcionViews.SuscripcionView detalle(UUID id) {
        exigirMaster();
        return vista(suscripcion(id));
    }

    @Transactional(readOnly = true)
    public SuscripcionViews.ReciboView recibo(UUID id) {
        exigirMaster();
        suscripcion(id);
        PagoSuscripcion actual = pagoActualVista(id);
        return reciboPago(id, actual.getId());
    }

    @Transactional(readOnly = true)
    public SuscripcionViews.ReciboView reciboPago(UUID id, UUID idPago) {
        exigirMaster();
        suscripcion(id);
        PagoSuscripcion pago = pagos.buscarDeSuscripcion(id, idPago)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pago no existe"));
        return new SuscripcionViews.ReciboView(pago.getRecibo(), pago.getReciboTipo(), pago.getReciboNombre());
    }

    @Transactional
    public SuscripcionViews.SuscripcionView validar(UUID id) {
        return validar(id, null);
    }

    @Transactional
    public SuscripcionViews.SuscripcionView validar(UUID id, UUID idPago) {
        String actor = exigirMaster();
        Suscripcion suscripcion = suscripcion(id);
        PagoSuscripcion pago = pagoParaRevision(id, idPago);
        if (pago == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El recibo ya está validado");
        }
        if (!"PENDIENTE".equals(suscripcion.getEstado()) && !"ACTIVO".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción no está pendiente de validación");
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        pago.setReciboValidado(true);
        pago.setFechaValidacion(ahora);
        pago.setUsuarioValidacion(actor);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioModificacion(actor);
        pagos.save(pago);
        suscripcion.setIdPlanSuscripcion(pago.getIdPlanSuscripcion());
        suscripcion.setMetodoPago(pago.getMetodoPago());
        suscripcion.setPrecio(pago.getPrecio());
        suscripcion.setPeriodoVigencia(pago.getPeriodoVigencia());
        suscripcion.setEstado("ACTIVO");
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor);
        aplicarVigenciaPago(suscripcion, pago, ahora, actor);
        Suscripcion guardada = suscripciones.save(suscripcion);
        avisarAdministrativoValidado(guardada);
        return vista(guardada);
    }

    @Transactional
    public SuscripcionViews.SuscripcionView rechazar(UUID id, String motivo) {
        return rechazar(id, null, motivo);
    }

    @Transactional
    public SuscripcionViews.SuscripcionView rechazar(UUID id, UUID idPago, String motivo) {
        String actor = exigirMaster();
        Suscripcion suscripcion = suscripcion(id);
        PagoSuscripcion pago = pagoParaRevision(id, idPago);
        if (pago == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay un recibo pendiente de validación");
        }
        if (!"PENDIENTE".equals(suscripcion.getEstado()) && !"ACTIVO".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción no está pendiente de validación");
        }
        String motivoOk = textoObligatorio(motivo, 500, "El motivo del rechazo es obligatorio");
        OffsetDateTime ahora = OffsetDateTime.now();
        pago.setReciboRechazado(true);
        pago.setMotivoRechazo(motivoOk);
        pago.setFechaRechazo(ahora);
        pago.setUsuarioRechazo(actor);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioModificacion(actor);
        pagos.save(pago);
        suscripcion.setEstado(tienePagoValidado(id) ? "ACTIVO" : "PENDIENTE");
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor);
        Suscripcion guardada = suscripciones.save(suscripcion);
        avisarAdministrativoRechazado(guardada, motivoOk);
        return vista(guardada);
    }

    @Transactional(readOnly = true)
    public SuscripcionViews.MiaView mia() {
        return vistaMia(suscripcionMia(exigirAdministrativo()));
    }

    @Transactional(readOnly = true)
    public SuscripcionViews.ReciboView reciboPagoMio(UUID idPago) {
        Suscripcion suscripcion = suscripcionMia(exigirAdministrativo());
        PagoSuscripcion pago = pagos.buscarDeSuscripcion(suscripcion.getId(), idPago)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pago no existe"));
        return new SuscripcionViews.ReciboView(pago.getRecibo(), pago.getReciboTipo(), pago.getReciboNombre());
    }

    @Transactional(readOnly = true)
    public List<SuscripcionViews.HistorialPagoView> historialPagos() {
        Suscripcion suscripcion = suscripcionMia(exigirAdministrativo());
        List<SuscripcionViews.HistorialPagoView> vista = new ArrayList<SuscripcionViews.HistorialPagoView>();
        for (PagoSuscripcion pago : pagos.buscarVistaPorSuscripcion(suscripcion.getId())) {
            vista.add(new SuscripcionViews.HistorialPagoView(
                    pago.getId(),
                    pago.getFechaCreacion(),
                    nombrePlan(pago.getIdPlanSuscripcion(), pago.getPeriodoVigencia()),
                    pago.getPeriodoVigencia(),
                    pago.getPrecio(),
                    pago.getNumeroComprobante(),
                    pago.getReciboNombre(),
                    pago.getMontoDeclarado(),
                    estadoPago(pago),
                    pago.getMotivoRechazo()));
        }
        return vista;
    }

    @Transactional(readOnly = true)
    public SuscripcionViews.ReportePagosView reportePagos(String desde, String hasta, String nombreLiga,
                                                          String estado, String periodo) {
        exigirMaster();
        LocalDate desdeFecha = fechaFiltro(desde, "La fecha desde no es válida");
        LocalDate hastaFecha = fechaFiltro(hasta, "La fecha hasta no es válida");
        if (desdeFecha != null && hastaFecha != null && desdeFecha.isAfter(hastaFecha)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha desde no puede ser posterior a la fecha hasta");
        }
        String liga = like(nombreLiga);
        String estadoPago = estadoPagoFiltro(estado);
        String periodoOk = periodoFiltro(periodo);
        List<SuscripcionViews.ReportePagoFilaView> filas = new ArrayList<SuscripcionViews.ReportePagoFilaView>();
        BigDecimal totalValidado = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (PagoSuscripcion pago : pagos.buscarTodosVista()) {
            Suscripcion suscripcion = suscripciones.findById(pago.getIdSuscripcion()).orElse(null);
            if (suscripcion == null || "ELIMINADO".equals(suscripcion.getEstado())) {
                continue;
            }
            if (!liga.isEmpty() && (suscripcion.getNombreLiga() == null
                    || !suscripcion.getNombreLiga().toLowerCase(Locale.ROOT).contains(liga.substring(1, liga.length() - 1)))) {
                continue;
            }
            String estadoActual = estadoPago(pago);
            if (estadoPago != null && !estadoPago.equals(estadoActual)) {
                continue;
            }
            if (periodoOk != null && !periodoOk.equals(pago.getPeriodoVigencia())) {
                continue;
            }
            LocalDate fechaPago = pago.getFechaCreacion() == null
                    ? null
                    : pago.getFechaCreacion().atZoneSameInstant(GUAYAQUIL).toLocalDate();
            if (desdeFecha != null && (fechaPago == null || fechaPago.isBefore(desdeFecha))) {
                continue;
            }
            if (hastaFecha != null && (fechaPago == null || fechaPago.isAfter(hastaFecha))) {
                continue;
            }
            filas.add(new SuscripcionViews.ReportePagoFilaView(
                    pago.getId(),
                    suscripcion.getId(),
                    pago.getFechaCreacion(),
                    suscripcion.getNombreLiga(),
                    nombrePlan(pago.getIdPlanSuscripcion(), pago.getPeriodoVigencia()),
                    pago.getPeriodoVigencia(),
                    pago.getPrecio(),
                    pago.getMontoDeclarado(),
                    pago.getNumeroComprobante(),
                    estadoActual,
                    pago.getMotivoRechazo()));
            if ("VALIDADO".equals(estadoActual) && pago.getMontoDeclarado() != null) {
                totalValidado = totalValidado.add(pago.getMontoDeclarado());
            }
        }
        return new SuscripcionViews.ReportePagosView(filas, filas.size(), totalValidado);
    }

    @Transactional
    public SuscripcionViews.SuscripcionView registrarPagoMaster(UUID id, UUID idPlanSuscripcion, String metodoPago,
                                                               String numeroComprobante, String montoDeclarado,
                                                               MultipartFile recibo) {
        String actor = exigirMaster();
        Suscripcion suscripcion = suscripcion(id);
        if (!"ACTIVO".equals(suscripcion.getEstado()) && !"PENDIENTE".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción no admite un nuevo pago");
        }
        PlanSuscripcion plan = planActivo(idPlanSuscripcion);
        String metodo = metodoMaster(metodoPago);
        BigDecimal montoOk = montoDeclarado(montoDeclarado);
        String comprobanteOk = "";
        ReciboLeido archivo = null;
        if ("TRANSFERENCIA".equals(metodo)) {
            comprobanteOk = numeroComprobante(numeroComprobante);
            archivo = leerRecibo(recibo);
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        PagoSuscripcion pago = new PagoSuscripcion();
        pago.setId(UUID.randomUUID());
        pago.setIdSuscripcion(suscripcion.getId());
        pago.setIdPlanSuscripcion(plan.getId());
        pago.setMetodoPago(metodo);
        pago.setPrecio(plan.getPrecio());
        pago.setPeriodoVigencia(plan.getPeriodoVigencia());
        pago.setNumeroComprobante(comprobanteOk);
        pago.setMontoDeclarado(montoOk);
        if (archivo != null) {
            pago.setRecibo(archivo.contenido);
            pago.setReciboTipo(archivo.tipo);
            pago.setReciboNombre(archivo.nombre);
        }
        pago.setReciboValidado(true);
        pago.setFechaValidacion(ahora);
        pago.setUsuarioValidacion(actor);
        pago.setReciboRechazado(false);
        pago.setVigenciaAmpliada(false);
        pago.setFechaCreacion(ahora);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioCreacion(actor);
        pago.setUsuarioModificacion(actor);
        pago.setEstado("ACTIVO");
        pagos.save(pago);
        suscripcion.setIdPlanSuscripcion(plan.getId());
        suscripcion.setMetodoPago(metodo);
        suscripcion.setPrecio(plan.getPrecio());
        suscripcion.setPeriodoVigencia(plan.getPeriodoVigencia());
        suscripcion.setEstado("ACTIVO");
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor);
        aplicarVigenciaPago(suscripcion, pago, ahora, actor);
        Suscripcion guardada = suscripciones.save(suscripcion);
        avisarAdministrativoValidado(guardada);
        return vista(guardada);
    }

    @Transactional
    public SuscripcionViews.MiaView registrarPago(UUID idPlanSuscripcion, String numeroComprobante,
                                                 String montoDeclarado, MultipartFile recibo) {
        AppUser actor = exigirAdministrativo();
        Suscripcion suscripcion = suscripcionMia(actor);
        if (!"ACTIVO".equals(suscripcion.getEstado()) && !"PENDIENTE".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción no admite un nuevo pago");
        }
        if (pagoPendienteVista(suscripcion.getId()) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya hay un pago pendiente de validación");
        }
        PlanSuscripcion plan = planActivo(idPlanSuscripcion);
        String comprobanteOk = numeroComprobante(numeroComprobante);
        BigDecimal montoOk = montoDeclarado(montoDeclarado);
        ReciboLeido archivo = leerRecibo(recibo);
        OffsetDateTime ahora = OffsetDateTime.now();
        PagoSuscripcion pago = new PagoSuscripcion();
        pago.setId(UUID.randomUUID());
        pago.setIdSuscripcion(suscripcion.getId());
        pago.setIdPlanSuscripcion(plan.getId());
        pago.setMetodoPago("TRANSFERENCIA");
        pago.setPrecio(plan.getPrecio());
        pago.setPeriodoVigencia(plan.getPeriodoVigencia());
        pago.setNumeroComprobante(comprobanteOk);
        pago.setMontoDeclarado(montoOk);
        pago.setRecibo(archivo.contenido);
        pago.setReciboTipo(archivo.tipo);
        pago.setReciboNombre(archivo.nombre);
        pago.setReciboValidado(false);
        pago.setReciboRechazado(false);
        pago.setVigenciaAmpliada(false);
        pago.setFechaCreacion(ahora);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioCreacion(actor.getUsername());
        pago.setUsuarioModificacion(actor.getUsername());
        pago.setEstado("ACTIVO");
        pagos.save(pago);
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor.getUsername());
        suscripciones.save(suscripcion);
        avisarMasterPagoNuevo(suscripcion.getNombreLiga(), pago.getPeriodoVigencia());
        return vistaMia(suscripcion);
    }

    @Transactional
    public SuscripcionViews.MiaView reemplazarRecibo(String numeroComprobante, String montoDeclarado,
                                                    MultipartFile recibo) {
        AppUser actor = exigirAdministrativo();
        Suscripcion suscripcion = suscripcionMia(actor);
        PagoSuscripcion pago = pagoPendiente(suscripcion.getId());
        if (pago == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay un pago pendiente para reemplazar el recibo");
        }
        String comprobanteOk = numeroComprobante(numeroComprobante);
        BigDecimal montoOk = montoDeclarado(montoDeclarado);
        ReciboLeido archivo = leerRecibo(recibo);
        OffsetDateTime ahora = OffsetDateTime.now();
        pago.setNumeroComprobante(comprobanteOk);
        pago.setMontoDeclarado(montoOk);
        pago.setRecibo(archivo.contenido);
        pago.setReciboTipo(archivo.tipo);
        pago.setReciboNombre(archivo.nombre);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioModificacion(actor.getUsername());
        pagos.save(pago);
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor.getUsername());
        suscripciones.save(suscripcion);
        avisarMasterPagoNuevo(suscripcion.getNombreLiga(), pago.getPeriodoVigencia());
        return vistaMia(suscripcion);
    }

    @Transactional
    public void avisarVencimientos() {
        LocalDate hoy = LocalDate.now(GUAYAQUIL);
        int diasPrevios = propiedades.getAvisoDiasPrevios();
        for (Suscripcion suscripcion : suscripciones.buscarActivas()) {
            League league = leagues.findById(suscripcion.getIdLiga()).orElse(null);
            if (league == null || !league.isActive() || league.getValidUntil() == null) {
                continue;
            }
            LocalDate hasta = league.getValidUntil();
            if (diasPrevios > 0 && hoy.equals(hasta.minusDays(diasPrevios))
                    && !hasta.equals(suscripcion.getFechaHastaAvisoPrevio())) {
                UUID idSuscripcion = suscripcion.getId();
                LocalDate hastaAviso = hasta;
                if (!correo.enviarAvisoVencimientoPrevio(suscripcion.getCorreo(), suscripcion.getNombres(),
                        suscripcion.getNombreLiga(), hasta.format(FECHA), diasPrevios,
                        () -> marcarAvisoPrevio(idSuscripcion, hastaAviso))) {
                    LOG.warn("No se pudo enviar el recordatorio previo de la liga {}", suscripcion.getNombreLiga());
                }
            }
            if (hoy.equals(hasta) && !hasta.equals(suscripcion.getFechaHastaAvisoVencimiento())) {
                UUID idSuscripcion = suscripcion.getId();
                LocalDate hastaAviso = hasta;
                if (!correo.enviarAvisoVencimiento(suscripcion.getCorreo(), suscripcion.getNombres(),
                        suscripcion.getNombreLiga(), hasta.format(FECHA),
                        () -> marcarAvisoVencimiento(idSuscripcion, hastaAviso))) {
                    LOG.warn("No se pudo enviar el aviso de vencimiento de la liga {}", suscripcion.getNombreLiga());
                }
            }
        }
    }

    @Transactional
    public SuscripcionViews.SuscripcionView ampliar(UUID id) {
        String actor = exigirMaster();
        Suscripcion suscripcion = suscripcion(id);
        PagoSuscripcion pago = pagoActual(id);
        if (!pago.isReciboValidado()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Primero valida el recibo");
        }
        if (pago.isVigenciaAmpliada()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La vigencia ya fue ampliada");
        }
        League league = leagues.findById(suscripcion.getIdLiga())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        league.setValidUntil(sumarPeriodo(league.getValidUntil(), pago.getPeriodoVigencia()));
        leagues.save(league);
        OffsetDateTime ahora = OffsetDateTime.now();
        pago.setVigenciaAmpliada(true);
        pago.setFechaAmpliacion(ahora);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioModificacion(actor);
        pagos.save(pago);
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor);
        return vista(suscripciones.save(suscripcion));
    }

    @Transactional
    public SuscripcionViews.SuscripcionView inactivar(UUID id) {
        String actor = exigirMaster();
        Suscripcion suscripcion = suscripcion(id);
        if (!"ACTIVO".equals(suscripcion.getEstado()) && !"PENDIENTE".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción ya no está activa");
        }
        League league = leagues.findById(suscripcion.getIdLiga())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        LocalDate ayer = LocalDate.now().minusDays(1);
        if (league.getValidFrom() == null || league.getValidFrom().isAfter(ayer)) {
            league.setValidFrom(ayer);
        }
        league.setValidUntil(ayer);
        leagues.save(league);
        OffsetDateTime ahora = OffsetDateTime.now();
        suscripcion.setEstado("INACTIVO");
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor);
        return vista(suscripciones.save(suscripcion));
    }

    @Transactional
    public SuscripcionViews.SuscripcionView activar(UUID id) {
        String actor = exigirMaster();
        Suscripcion suscripcion = suscripcion(id);
        if (!"INACTIVO".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La suscripción no está inactiva");
        }
        List<Suscripcion> deLiga = suscripciones.buscarPorLiga(suscripcion.getIdLiga());
        Suscripcion ultima = deLiga.isEmpty() ? suscripcion : deLiga.get(0);
        League league = leagues.findById(suscripcion.getIdLiga())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        restaurarVigencia(league, ultima);
        leagues.save(league);
        OffsetDateTime ahora = OffsetDateTime.now();
        suscripcion.setEstado(pagoPendienteVista(suscripcion.getId()) == null && tienePagoValidado(suscripcion.getId())
                ? "ACTIVO" : "PENDIENTE");
        suscripcion.setFechaModificacion(ahora);
        suscripcion.setUsuarioModificacion(actor);
        return vista(suscripciones.save(suscripcion));
    }

    private void aplicarVigenciaPago(Suscripcion suscripcion, PagoSuscripcion pago, OffsetDateTime ahora, String actor) {
        League league = leagues.findById(suscripcion.getIdLiga())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        LocalDate hoy = ahora.toLocalDate();
        if (league.getValidUntil() != null && !hoy.isAfter(league.getValidUntil())) {
            league.setValidUntil(sumarPeriodo(league.getValidUntil(), pago.getPeriodoVigencia()));
        } else {
            league.setValidFrom(hoy);
            league.setValidUntil(sumarPeriodo(hoy, pago.getPeriodoVigencia()));
        }
        leagues.save(league);
        pago.setVigenciaAmpliada(true);
        pago.setFechaAmpliacion(ahora);
        pago.setFechaModificacion(ahora);
        pago.setUsuarioModificacion(actor);
        pagos.save(pago);
    }

    private AppUser exigirAdministrativo() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        AppUser actor = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (actor.isMaster()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrativo registra el pago");
        }
        boolean administrativo = actor.getMemberships() != null && actor.getMemberships().stream()
                .anyMatch(membership -> "ADMINISTRATIVO".equals(membership.getRole()));
        if (!administrativo) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrativo registra el pago");
        }
        return actor;
    }

    private Suscripcion suscripcionMia(AppUser actor) {
        Suscripcion suscripcion = suscripciones.buscarVigentePorUsuario(actor.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La suscripción no existe"));
        if (!actor.getId().equals(suscripcion.getIdUsuario())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La suscripción no pertenece a este usuario");
        }
        return suscripcion;
    }

    private SuscripcionViews.MiaView vistaMia(Suscripcion suscripcion) {
        League league = leagues.findById(suscripcion.getIdLiga())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        String nombrePlan = planes.findById(suscripcion.getIdPlanSuscripcion())
                .map(PlanSuscripcion::getNombre)
                .orElse(suscripcion.getPeriodoVigencia());
        LocalDate hoy = LocalDate.now();
        boolean vencida = league.getValidUntil() == null || hoy.isAfter(league.getValidUntil());
        return new SuscripcionViews.MiaView(
                suscripcion.getId(),
                suscripcion.getNombreLiga(),
                suscripcion.getIdPlanSuscripcion(),
                nombrePlan,
                suscripcion.getPeriodoVigencia(),
                suscripcion.getPrecio(),
                league.getValidFrom(),
                league.getValidUntil(),
                vencida,
                pagoPendienteVista(suscripcion.getId()) != null,
                motivoRechazoVisible(suscripcion.getId()),
                suscripcion.getEstado());
    }

    private void restaurarVigencia(League league, Suscripcion ultima) {
        if (ultima.getFechaCreacion() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La suscripción no tiene fecha de confirmación");
        }
        PagoSuscripcion pago = pagoActual(ultima.getId());
        LocalDate inicio = ultima.getFechaCreacion().toLocalDate();
        LocalDate pruebaHasta = inicio.plusDays(14);
        LocalDate hasta = pago.isVigenciaAmpliada()
                ? sumarPeriodo(pruebaHasta, pago.getPeriodoVigencia())
                : pruebaHasta;
        league.setValidFrom(inicio);
        league.setValidUntil(hasta);
    }

    private SuscripcionPendiente asegurarUnicidad(String correo, String cedula, String usuario, UUID pendienteActual) {
        if (users.existsByEmailIgnoreCase(correo) || suscripciones.buscarVigentePorCorreo(correo).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado");
        }
        if (suscripciones.buscarVigentePorCedula(cedula).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esa cédula ya está registrada");
        }
        if (users.existsByUsernameIgnoreCase(usuario) || suscripciones.buscarVigentePorUsuario(usuario).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese usuario ya existe");
        }

        Optional<SuscripcionPendiente> porCorreo = pendientes.buscarVigentePorCorreo(correo);
        Optional<SuscripcionPendiente> porCedula = pendientes.buscarVigentePorCedula(cedula);
        Optional<SuscripcionPendiente> porUsuario = pendientes.buscarVigentePorUsuario(usuario);

        if (porCorreo.isPresent() && porCedula.isPresent()
                && porCorreo.get().getId().equals(porCedula.get().getId())
                && (pendienteActual == null || pendienteActual.equals(porCorreo.get().getId()))) {
            SuscripcionPendiente propio = porCorreo.get();
            if (porUsuario.isPresent() && !propio.getId().equals(porUsuario.get().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese usuario ya existe");
            }
            return propio;
        }
        if (pendienteActual != null) {
            if (porCorreo.isPresent() && !pendienteActual.equals(porCorreo.get().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya está registrado");
            }
            if (porCedula.isPresent() && !pendienteActual.equals(porCedula.get().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Esa cédula ya está registrada");
            }
            if (porUsuario.isPresent() && !pendienteActual.equals(porUsuario.get().getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese usuario ya existe");
            }
            return null;
        }
        if (porCorreo.isPresent() || porCedula.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El correo o la cédula ya pertenecen a otra suscripción pendiente");
        }
        if (porUsuario.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese usuario ya existe");
        }
        return null;
    }

    private PlanSuscripcion planActivo(UUID id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un plan");
        }
        PlanSuscripcion plan = planes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un plan"));
        if (!"ACTIVO".equals(plan.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un plan activo");
        }
        return plan;
    }

    private String metodo(String valor) {
        String texto = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!"TRANSFERENCIA".equals(texto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El método de pago debe ser transferencia");
        }
        return texto;
    }

    private String metodoMaster(String valor) {
        String texto = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!"TRANSFERENCIA".equals(texto) && !"EFECTIVO".equals(texto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El método de pago debe ser efectivo o transferencia");
        }
        return texto;
    }

    private String numeroComprobante(String valor) {
        return textoObligatorio(valor, 80, "El número de comprobante es obligatorio");
    }

    private BigDecimal montoDeclarado(String valor) {
        String texto = valor == null ? "" : valor.trim().replace(',', '.');
        if (texto.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto declarado es obligatorio");
        }
        try {
            BigDecimal monto = new BigDecimal(texto).setScale(2, RoundingMode.HALF_UP);
            if (monto.compareTo(BigDecimal.ZERO) < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto declarado no es válido");
            }
            return monto;
        } catch (NumberFormatException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El monto declarado no es válido");
        }
    }

    private String nombrePlan(UUID idPlan, String periodo) {
        if (idPlan == null) {
            return periodo;
        }
        return planes.findById(idPlan).map(PlanSuscripcion::getNombre).orElse(periodo);
    }

    private String estadoPago(PagoSuscripcion pago) {
        if (pago.isReciboRechazado()) {
            return "RECHAZADO";
        }
        if (pago.isReciboValidado()) {
            return "VALIDADO";
        }
        return "PENDIENTE";
    }

    private String estadoPagoFiltro(String estado) {
        if (estado == null || estado.trim().isEmpty() || "TODOS".equalsIgnoreCase(estado.trim())) {
            return null;
        }
        String texto = estado.trim().toUpperCase(Locale.ROOT);
        if ("PENDIENTE".equals(texto) || "VALIDADO".equals(texto) || "RECHAZADO".equals(texto)) {
            return texto;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "El estado debe ser pendiente, validado, rechazado o todos");
    }

    private String periodoFiltro(String periodo) {
        if (periodo == null || periodo.trim().isEmpty() || "TODOS".equalsIgnoreCase(periodo.trim())) {
            return null;
        }
        String texto = periodo.trim().toUpperCase(Locale.ROOT);
        if ("MENSUAL".equals(texto) || "TRIMESTRAL".equals(texto) || "SEMESTRAL".equals(texto) || "ANUAL".equals(texto)) {
            return texto;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El periodo de vigencia del plan no es válido");
    }

    private LocalDate fechaFiltro(String valor, String mensaje) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(valor.trim());
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
    }

    private ReciboLeido leerRecibo(MultipartFile recibo) {
        if (recibo == null || recibo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Adjunta el recibo de transferencia");
        }
        byte[] contenido;
        try {
            contenido = recibo.getBytes();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El recibo no se pudo leer");
        }
        if (contenido.length == 0 || contenido.length > MAX_RECIBO) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El recibo debe pesar menos de 10 MB");
        }
        String tipo = tipoRecibo(recibo.getContentType(), recibo.getOriginalFilename(), contenido);
        String nombre = recibo.getOriginalFilename() == null || recibo.getOriginalFilename().trim().isEmpty()
                ? "recibo"
                : recibo.getOriginalFilename().trim();
        if (nombre.length() > 255) {
            nombre = nombre.substring(0, 255);
        }
        return new ReciboLeido(contenido, tipo, nombre);
    }

    private String tipoRecibo(String declarado, String nombre, byte[] contenido) {
        String tipo = declarado == null ? "" : declarado.trim().toLowerCase(Locale.ROOT);
        if ("image/jpg".equals(tipo) || "image/pjpeg".equals(tipo)) {
            tipo = "image/jpeg";
        }
        String archivo = nombre == null ? "" : nombre.trim().toLowerCase(Locale.ROOT);
        boolean pdf = empieza(contenido, new byte[] {0x25, 0x50, 0x44, 0x46});
        boolean jpeg = contenido.length >= 3
                && (contenido[0] & 0xFF) == 0xFF
                && (contenido[1] & 0xFF) == 0xD8
                && (contenido[2] & 0xFF) == 0xFF;
        boolean png = empieza(contenido, new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47});
        if (pdf && (tipo.isEmpty() || "application/pdf".equals(tipo) || archivo.endsWith(".pdf"))) {
            return "application/pdf";
        }
        if (jpeg && (tipo.isEmpty() || "image/jpeg".equals(tipo) || archivo.endsWith(".jpg") || archivo.endsWith(".jpeg"))) {
            return "image/jpeg";
        }
        if (png && (tipo.isEmpty() || "image/png".equals(tipo) || archivo.endsWith(".png"))) {
            return "image/png";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El recibo debe ser PDF, JPG o PNG");
    }

    private boolean empieza(byte[] contenido, byte[] firma) {
        if (contenido.length < firma.length) {
            return false;
        }
        for (int i = 0; i < firma.length; i++) {
            if (contenido[i] != firma[i]) {
                return false;
            }
        }
        return true;
    }

    private String generarToken() {
        return String.format("%04d", random.nextInt(10000));
    }

    private LocalDate sumarPeriodo(LocalDate actual, String periodo) {
        if (actual == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La liga no tiene vigencia");
        }
        if ("MENSUAL".equals(periodo)) {
            return actual.plusMonths(1);
        }
        if ("TRIMESTRAL".equals(periodo)) {
            return actual.plusMonths(3);
        }
        if ("SEMESTRAL".equals(periodo)) {
            return actual.plusMonths(6);
        }
        if ("ANUAL".equals(periodo)) {
            return actual.plusYears(1);
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El periodo de vigencia del plan no es válido");
    }

    private Suscripcion suscripcion(UUID id) {
        Suscripcion suscripcion = suscripciones.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La suscripción no existe"));
        if ("ELIMINADO".equals(suscripcion.getEstado())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La suscripción no existe");
        }
        return suscripcion;
    }

    private PagoSuscripcion pagoActual(UUID idSuscripcion) {
        return elegirPagoActual(pagos.buscarPorSuscripcion(idSuscripcion));
    }

    private PagoSuscripcion pagoActualVista(UUID idSuscripcion) {
        return elegirPagoActual(pagos.buscarVistaPorSuscripcion(idSuscripcion));
    }

    private PagoSuscripcion elegirPagoActual(List<PagoSuscripcion> lista) {
        if (lista.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La suscripción no tiene pagos");
        }
        for (PagoSuscripcion pago : lista) {
            if (esPendiente(pago)) {
                return pago;
            }
        }
        return lista.get(0);
    }

    private PagoSuscripcion pagoPendiente(UUID idSuscripcion) {
        return pagoPendienteEn(pagos.buscarPorSuscripcion(idSuscripcion));
    }

    private PagoSuscripcion pagoPendienteVista(UUID idSuscripcion) {
        return pagoPendienteEn(pagos.buscarVistaPorSuscripcion(idSuscripcion));
    }

    private PagoSuscripcion pagoPendienteEn(List<PagoSuscripcion> lista) {
        for (PagoSuscripcion pago : lista) {
            if (esPendiente(pago)) {
                return pago;
            }
        }
        return null;
    }

    private PagoSuscripcion pagoParaRevision(UUID idSuscripcion, UUID idPago) {
        if (idPago == null) {
            return pagoPendiente(idSuscripcion);
        }
        PagoSuscripcion pago = pagos.buscarDeSuscripcion(idSuscripcion, idPago)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El pago no existe"));
        if (!esPendiente(pago)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El recibo ya está validado o rechazado");
        }
        return pago;
    }

    private boolean esPendiente(PagoSuscripcion pago) {
        return !pago.isReciboValidado() && !pago.isReciboRechazado();
    }

    private boolean tienePagoValidado(UUID idSuscripcion) {
        for (PagoSuscripcion pago : pagos.buscarVistaPorSuscripcion(idSuscripcion)) {
            if (pago.isReciboValidado()) {
                return true;
            }
        }
        return false;
    }

    private String motivoRechazoVisible(UUID idSuscripcion) {
        if (pagoPendienteVista(idSuscripcion) != null) {
            return null;
        }
        List<PagoSuscripcion> lista = pagos.buscarVistaPorSuscripcion(idSuscripcion);
        if (lista.isEmpty() || !lista.get(0).isReciboRechazado()) {
            return null;
        }
        return lista.get(0).getMotivoRechazo();
    }

    @Transactional
    public void marcarAvisoPrevio(UUID idSuscripcion, LocalDate hasta) {
        Suscripcion suscripcion = suscripciones.findById(idSuscripcion).orElse(null);
        if (suscripcion == null) {
            return;
        }
        suscripcion.setFechaHastaAvisoPrevio(hasta);
        suscripcion.setFechaModificacion(OffsetDateTime.now());
        suscripciones.save(suscripcion);
    }

    @Transactional
    public void marcarAvisoVencimiento(UUID idSuscripcion, LocalDate hasta) {
        Suscripcion suscripcion = suscripciones.findById(idSuscripcion).orElse(null);
        if (suscripcion == null) {
            return;
        }
        suscripcion.setFechaHastaAvisoVencimiento(hasta);
        suscripcion.setFechaModificacion(OffsetDateTime.now());
        suscripciones.save(suscripcion);
    }

    private void avisarAdministrativoValidado(Suscripcion suscripcion) {
        League league = leagues.findById(suscripcion.getIdLiga()).orElse(null);
        String hasta = league == null || league.getValidUntil() == null ? "" : league.getValidUntil().format(FECHA);
        if (!correo.enviarPagoValidado(suscripcion.getCorreo(), suscripcion.getNombres(),
                suscripcion.getNombreLiga(), hasta)) {
            LOG.warn("No se pudo avisar la validación del pago de la liga {}", suscripcion.getNombreLiga());
        }
    }

    private void avisarAdministrativoRechazado(Suscripcion suscripcion, String motivo) {
        if (!correo.enviarPagoRechazado(suscripcion.getCorreo(), suscripcion.getNombres(),
                suscripcion.getNombreLiga(), motivo)) {
            LOG.warn("No se pudo avisar el rechazo del pago de la liga {}", suscripcion.getNombreLiga());
        }
    }

    private void avisarMasterPagoNuevo(String nombreLiga, String periodo) {
        for (AppUser master : users.buscarMastersActivos()) {
            if (master.getEmail() == null || master.getEmail().trim().isEmpty()) {
                continue;
            }
            if (!correo.enviarPagoNuevoMaster(master.getEmail(), nombreLiga, periodo)) {
                LOG.warn("No se pudo avisar al master {} del pago nuevo de la liga {}",
                        master.getUsername(), nombreLiga);
            }
        }
    }

    private SuscripcionViews.PagoView vistaPago(PagoSuscripcion pago) {
        return new SuscripcionViews.PagoView(
                pago.getId(),
                pago.getIdPlanSuscripcion(),
                pago.getMetodoPago(),
                pago.getPrecio(),
                pago.getPeriodoVigencia(),
                pago.getReciboTipo(),
                pago.getReciboNombre(),
                pago.getNumeroComprobante(),
                pago.getMontoDeclarado(),
                pago.isReciboValidado(),
                pago.getFechaValidacion(),
                pago.getUsuarioValidacion(),
                pago.isVigenciaAmpliada(),
                pago.getFechaAmpliacion(),
                pago.isReciboRechazado(),
                pago.getMotivoRechazo(),
                pago.getFechaRechazo(),
                pago.getUsuarioRechazo(),
                pago.getFechaCreacion(),
                pago.getEstado());
    }

    private SuscripcionViews.SuscripcionView vista(Suscripcion suscripcion) {
        List<PagoSuscripcion> lista = pagos.buscarVistaPorSuscripcion(suscripcion.getId());
        PagoSuscripcion actual = null;
        for (PagoSuscripcion pago : lista) {
            if (esPendiente(pago)) {
                actual = pago;
                break;
            }
        }
        if (actual == null && !lista.isEmpty()) {
            actual = lista.get(0);
        }
        List<SuscripcionViews.PagoView> pagosVista = lista.stream()
                .map(this::vistaPago)
                .collect(Collectors.toList());
        League liga = suscripcion.getIdLiga() == null
                ? null
                : leagues.findById(suscripcion.getIdLiga()).orElse(null);
        return new SuscripcionViews.SuscripcionView(
                suscripcion.getId(),
                suscripcion.getIdPlanSuscripcion(),
                suscripcion.getNombres(),
                suscripcion.getCedula(),
                suscripcion.getCorreo(),
                suscripcion.getTelefono(),
                suscripcion.getNombreLiga(),
                suscripcion.getNombreUsuario(),
                actual == null ? suscripcion.getMetodoPago() : actual.getMetodoPago(),
                actual == null ? suscripcion.getPrecio() : actual.getPrecio(),
                actual == null ? suscripcion.getPeriodoVigencia() : actual.getPeriodoVigencia(),
                actual == null ? null : actual.getReciboTipo(),
                actual == null ? null : actual.getReciboNombre(),
                actual == null ? null : actual.getNumeroComprobante(),
                actual == null ? null : actual.getMontoDeclarado(),
                suscripcion.getIdUsuario(),
                suscripcion.getIdLiga(),
                actual != null && actual.isReciboValidado(),
                actual == null ? null : actual.getFechaValidacion(),
                actual == null ? null : actual.getUsuarioValidacion(),
                actual != null && actual.isVigenciaAmpliada(),
                actual == null ? null : actual.getFechaAmpliacion(),
                actual != null && actual.isReciboRechazado(),
                actual == null ? null : actual.getMotivoRechazo(),
                actual == null ? null : actual.getFechaRechazo(),
                actual == null ? null : actual.getUsuarioRechazo(),
                suscripcion.getFechaCreacion(),
                suscripcion.getFechaModificacion(),
                suscripcion.getUsuarioCreacion(),
                suscripcion.getUsuarioModificacion(),
                suscripcion.getEstado(),
                liga == null ? null : liga.getValidUntil(),
                pagosVista);
    }

    private String like(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return "";
        }
        return "%" + valor.trim().toLowerCase(Locale.ROOT) + "%";
    }

    private Boolean validadoDe(String estado) {
        if (estado == null || estado.trim().isEmpty()) {
            return Boolean.FALSE;
        }
        String texto = estado.trim().toUpperCase(Locale.ROOT);
        if ("PENDIENTE".equals(texto) || "FALSE".equals(texto)) {
            return Boolean.FALSE;
        }
        if ("VALIDADO".equals(texto) || "TRUE".equals(texto)) {
            return Boolean.TRUE;
        }
        if ("TODOS".equals(texto)) {
            return null;
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado debe ser pendiente, validado o todos");
    }

    private String exigirMaster() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        AppUser actor = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!actor.isMaster()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el master valida las suscripciones");
        }
        return actor.getUsername();
    }

    private String textoObligatorio(String valor, int maximo, String mensaje) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > maximo) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
        }
        return texto;
    }

    private String telefono(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > 30 || !texto.matches("^[0-9+()\\-\\s]{7,30}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El número de teléfono es obligatorio");
        }
        return texto;
    }

    private String cedula(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > 20) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cédula es obligatoria");
        }
        return texto;
    }

    private String correo(String valor) {
        String texto = valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
        if (texto.isEmpty() || texto.length() > 255 || !texto.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo es obligatorio");
        }
        return texto;
    }

    private String usuario(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El usuario es obligatorio");
        }
        return texto.toLowerCase(Locale.ROOT);
    }

    private static final class ReciboLeido {
        private final byte[] contenido;
        private final String tipo;
        private final String nombre;

        private ReciboLeido(byte[] contenido, String tipo, String nombre) {
            this.contenido = contenido;
            this.tipo = tipo;
            this.nombre = nombre;
        }
    }
}
