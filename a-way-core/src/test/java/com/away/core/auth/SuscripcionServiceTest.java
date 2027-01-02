package com.away.core.auth;

import com.away.core.competition.CompetitionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SuscripcionServiceTest {

    private static final UUID PLAN_ID = UUID.fromString("22222222-2222-2222-2222-222222222221");
    private static final UUID PENDIENTE_ID = UUID.fromString("33333333-3333-3333-3333-333333333331");
    private static final UUID SUSCRIPCION_ID = UUID.fromString("44444444-4444-4444-4444-444444444441");
    private static final UUID LIGA_ID = UUID.fromString("55555555-5555-5555-5555-555555555551");
    private static final UUID PAGO_ID = UUID.fromString("66666666-6666-6666-6666-666666666661");
    private static final UUID PAGO_NUEVO_ID = UUID.fromString("66666666-6666-6666-6666-666666666662");
    private static final UUID USUARIO_ID = UUID.fromString("77777777-7777-7777-7777-777777777771");

    private PlanSuscripcionRepository planes;
    private SuscripcionPendienteRepository pendientes;
    private SuscripcionRepository suscripciones;
    private PagoSuscripcionRepository pagos;
    private AppUserRepository users;
    private LeagueMembershipRepository memberships;
    private UsuarioLeagueRepository leagues;
    private CompetitionService competition;
    private ClaveService claves;
    private CorreoService correo;
    private PasswordEncoder passwords;
    private SuscripcionProperties propiedades;
    private SuscripcionService service;
    private AppUser master;
    private PlanSuscripcion plan;

    @BeforeEach
    void preparar() {
        planes = mock(PlanSuscripcionRepository.class);
        pendientes = mock(SuscripcionPendienteRepository.class);
        suscripciones = mock(SuscripcionRepository.class);
        pagos = mock(PagoSuscripcionRepository.class);
        users = mock(AppUserRepository.class);
        memberships = mock(LeagueMembershipRepository.class);
        leagues = mock(UsuarioLeagueRepository.class);
        competition = mock(CompetitionService.class);
        claves = mock(ClaveService.class);
        correo = mock(CorreoService.class);
        passwords = mock(PasswordEncoder.class);
        propiedades = new SuscripcionProperties();
        service = new SuscripcionService(planes, pendientes, suscripciones, pagos, users, memberships, leagues,
                competition, claves, correo, passwords, propiedades);
        master = new AppUser();
        master.setUsername("master");
        master.setMaster(true);
        plan = new PlanSuscripcion();
        plan.setId(PLAN_ID);
        plan.setNombre("Plan mensual");
        plan.setPeriodoVigencia("MENSUAL");
        plan.setPrecio(new BigDecimal("15.50"));
        plan.setOrden(1);
        plan.setEstado("ACTIVO");
        when(planes.findById(PLAN_ID)).thenReturn(Optional.of(plan));
        when(pendientes.save(any(SuscripcionPendiente.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(suscripciones.save(any(Suscripcion.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(pagos.save(any(PagoSuscripcion.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(pagos.buscarPorSuscripcion(any())).thenReturn(Collections.emptyList());
        when(pagos.buscarVistaPorSuscripcion(any())).thenAnswer(invocation ->
                pagos.buscarPorSuscripcion(invocation.getArgument(0)));
        when(pagos.buscarPendientesVista()).thenAnswer(invocation -> pagos.buscarPendientes());
        when(pagos.buscarTodosVista()).thenAnswer(invocation -> pagos.buscarTodos());
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(memberships.save(any(LeagueMembership.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(leagues.save(any(League.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwords.encode(anyString())).thenAnswer(invocation -> "hash:" + invocation.getArgument(0));
        when(passwords.matches(anyString(), anyString())).thenAnswer(invocation ->
                ("hash:" + invocation.getArgument(0)).equals(invocation.getArgument(1)));
        when(correo.enviarTokenSuscripcion(anyString(), anyString(), anyString())).thenReturn(true);
        when(correo.enviarPagoValidado(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(correo.enviarPagoRechazado(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(correo.enviarPagoNuevoMaster(anyString(), anyString(), anyString())).thenReturn(true);
        when(correo.enviarAvisoVencimientoPrevio(anyString(), anyString(), anyString(), anyString(), eq(7))).thenReturn(true);
        when(correo.enviarAvisoVencimiento(anyString(), anyString(), anyString(), anyString())).thenReturn(true);
        when(users.buscarMastersActivos()).thenReturn(Collections.emptyList());
        when(pendientes.buscarVigentePorCorreo(anyString())).thenReturn(Optional.empty());
        when(pendientes.buscarVigentePorCedula(anyString())).thenReturn(Optional.empty());
        when(pendientes.buscarVigentePorUsuario(anyString())).thenReturn(Optional.empty());
        when(suscripciones.buscarVigentePorCorreo(anyString())).thenReturn(Optional.empty());
        when(suscripciones.buscarVigentePorCedula(anyString())).thenReturn(Optional.empty());
        when(suscripciones.buscarVigentePorUsuario(anyString())).thenReturn(Optional.empty());
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void planesActivosSeOrdenanPorOrden() {
        PlanSuscripcion anual = new PlanSuscripcion();
        anual.setId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
        anual.setNombre("Plan anual");
        anual.setPeriodoVigencia("ANUAL");
        anual.setPrecio(new BigDecimal("120.00"));
        anual.setOrden(2);
        anual.setEstado("ACTIVO");
        PlanSuscripcion mensual = new PlanSuscripcion();
        mensual.setId(PLAN_ID);
        mensual.setNombre("Plan mensual");
        mensual.setPeriodoVigencia("MENSUAL");
        mensual.setPrecio(new BigDecimal("15.50"));
        mensual.setOrden(1);
        mensual.setEstado("ACTIVO");
        when(planes.findByEstadoOrderByOrdenAscNombreAsc("ACTIVO")).thenReturn(Arrays.asList(anual, mensual));

        List<SuscripcionViews.PlanPublicoView> lista = service.planesActivos();

        assertEquals(2, lista.size());
        assertEquals(Integer.valueOf(1), lista.get(0).getOrden());
        assertEquals("Plan mensual", lista.get(0).getNombre());
        assertEquals(Integer.valueOf(2), lista.get(1).getOrden());
        assertEquals("Plan anual", lista.get(1).getNombre());
    }

    @Test
    void iniciarGuardaUsuarioEnMinusculasYLigaEnMayusculas() {
        MockMultipartFile recibo = new MockMultipartFile(
                "recibo", "recibo.pdf", "application/pdf", "%PDF-1.4 contenido".getBytes());
        service.iniciar(PLAN_ID, "Ana Pérez", "1710000001", "ana@correo.com", "0991234567", "Liga Norte",
                "NuevoUser", "Clave1!", "TRANSFERENCIA", "TRX-001", "15.50", recibo);
        ArgumentCaptor<SuscripcionPendiente> captor = ArgumentCaptor.forClass(SuscripcionPendiente.class);
        verify(pendientes).save(captor.capture());
        assertEquals("LIGA NORTE", captor.getValue().getNombreLiga());
        assertEquals("nuevouser", captor.getValue().getNombreUsuario());
    }

    @Test
    void iniciarExigeUnPlanActivo() {
        ResponseStatusException sinPlan = assertThrows(ResponseStatusException.class, () -> iniciar(null));
        assertEquals(HttpStatus.BAD_REQUEST, sinPlan.getStatus());
        plan.setEstado("INACTIVO");
        ResponseStatusException inactivo = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.BAD_REQUEST, inactivo.getStatus());
        verify(correo, never()).enviarTokenSuscripcion(anyString(), anyString(), anyString());
    }

    @Test
    void iniciarRechazaCorreoDeUsuarioExistente() {
        when(users.existsByEmailIgnoreCase("ana@correo.com")).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(correo, never()).enviarTokenSuscripcion(anyString(), anyString(), anyString());
    }

    @Test
    void iniciarRechazaCorreoDePendienteAjeno() {
        SuscripcionPendiente otro = pendiente("otro", "0990000000", "ana@correo.com");
        when(pendientes.buscarVigentePorCorreo("ana@correo.com")).thenReturn(Optional.of(otro));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(correo, never()).enviarTokenSuscripcion(anyString(), anyString(), anyString());
    }

    @Test
    void iniciarRechazaCorreoDeSuscripcionConfirmada() {
        when(suscripciones.buscarVigentePorCorreo("ana@correo.com")).thenReturn(Optional.of(new Suscripcion()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
    }

    @Test
    void iniciarRechazaCedulaDeSuscripcionConfirmada() {
        when(suscripciones.buscarVigentePorCedula("1710000001")).thenReturn(Optional.of(new Suscripcion()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
    }

    @Test
    void iniciarRechazaUsuarioExistente() {
        when(users.existsByUsernameIgnoreCase("nuevo")).thenReturn(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
    }

    @Test
    void iniciarRechazaCedulaDePendienteAjeno() {
        SuscripcionPendiente otro = pendiente("otro", "1710000001", "0990000000");
        when(pendientes.buscarVigentePorCedula("1710000001")).thenReturn(Optional.of(otro));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(correo, never()).enviarTokenSuscripcion(anyString(), anyString(), anyString());
    }

    @Test
    void iniciarRechazaUsuarioDeSuscripcionConfirmada() {
        when(suscripciones.buscarVigentePorUsuario("nuevo")).thenReturn(Optional.of(new Suscripcion()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> iniciar(PLAN_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
    }

    @Test
    void iniciarReutilizaPendientePropio() {
        SuscripcionPendiente propio = pendiente("nuevo", "1710000001", "ana@correo.com");
        when(pendientes.buscarVigentePorCorreo("ana@correo.com")).thenReturn(Optional.of(propio));
        when(pendientes.buscarVigentePorCedula("1710000001")).thenReturn(Optional.of(propio));
        when(pendientes.buscarVigentePorUsuario("nuevo")).thenReturn(Optional.of(propio));
        SuscripcionViews.IniciarView vista = iniciar(PLAN_ID);
        assertEquals(PENDIENTE_ID, vista.getIdSuscripcionPendiente());
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(correo).enviarTokenSuscripcion(eq("ana@correo.com"), eq("Ana Pérez"), token.capture());
        assertTrue(token.getValue().matches("\\d{4}"));
    }

    @Test
    void confirmarRechazaTokenInvalido() {
        SuscripcionPendiente pendiente = pendiente("nuevo", "1710000001", "ana@correo.com");
        pendiente.setHashToken("hash:0123");
        pendiente.setFechaVenceToken(OffsetDateTime.now().plusMinutes(10));
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.confirmar(PENDIENTE_ID, "9999"));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(users, never()).save(any(AppUser.class));
    }

    @Test
    void confirmarRechazaTokenQueNoTieneCuatroDigitos() {
        SuscripcionPendiente pendiente = pendiente("nuevo", "1710000001", "ana@correo.com");
        pendiente.setHashToken("hash:0123");
        pendiente.setFechaVenceToken(OffsetDateTime.now().plusMinutes(10));
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));
        ResponseStatusException corto = assertThrows(ResponseStatusException.class,
                () -> service.confirmar(PENDIENTE_ID, "123"));
        assertEquals(HttpStatus.BAD_REQUEST, corto.getStatus());
        ResponseStatusException letras = assertThrows(ResponseStatusException.class,
                () -> service.confirmar(PENDIENTE_ID, "ABCD"));
        assertEquals(HttpStatus.BAD_REQUEST, letras.getStatus());
        ResponseStatusException largo = assertThrows(ResponseStatusException.class,
                () -> service.confirmar(PENDIENTE_ID, "01234"));
        assertEquals(HttpStatus.BAD_REQUEST, largo.getStatus());
        verify(users, never()).save(any(AppUser.class));
    }

    @Test
    void confirmarRechazaTokenVencido() {
        SuscripcionPendiente pendiente = pendiente("nuevo", "1710000001", "ana@correo.com");
        pendiente.setHashToken("hash:0123");
        pendiente.setFechaVenceToken(OffsetDateTime.now().minusMinutes(1));
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.confirmar(PENDIENTE_ID, "0123"));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("El token venció", error.getReason());
    }

    @Test
    void confirmarCreaUsuarioYLigaConCatorceDias() {
        SuscripcionPendiente pendiente = pendiente("nuevo", "1710000001", "ana@correo.com");
        pendiente.setHashToken("hash:0123");
        pendiente.setFechaVenceToken(OffsetDateTime.now().plusMinutes(10));
        pendiente.setHashClave("hash:Clave1!");
        pendiente.setNombres("Ana Pérez");
        pendiente.setNombreLiga("Liga Norte");
        pendiente.setNombreUsuario("nuevo");
        pendiente.setCorreo("ana@correo.com");
        pendiente.setCedula("1710000001");
        pendiente.setIdPlanSuscripcion(PLAN_ID);
        pendiente.setMetodoPago("TRANSFERENCIA");
        pendiente.setPrecio(new BigDecimal("15.50"));
        pendiente.setPeriodoVigencia("MENSUAL");
        pendiente.setRecibo("%PDF".getBytes());
        pendiente.setReciboTipo("application/pdf");
        pendiente.setReciboNombre("recibo.pdf");
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));
        League liga = new League();
        liga.setId(LIGA_ID);
        liga.setName("Liga Norte");
        LocalDate hoy = LocalDate.now();
        liga.setValidFrom(hoy);
        liga.setValidUntil(hoy.plusDays(14));
        when(competition.crearLigaParaSuscripcion(eq("Liga Norte"), eq(hoy), eq(hoy.plusDays(14)), eq("nuevo")))
                .thenReturn(liga);

        SuscripcionViews.ConfirmarView vista = service.confirmar(PENDIENTE_ID, "0123");

        assertEquals("nuevo", vista.getNombreUsuario());
        assertEquals(LIGA_ID, vista.getIdLiga());
        assertEquals("ELIMINADO", pendiente.getEstado());
        verify(users).save(any(AppUser.class));
        verify(memberships).save(any(LeagueMembership.class));
        verify(competition).crearLigaParaSuscripcion("Liga Norte", hoy, hoy.plusDays(14), "nuevo");
        ArgumentCaptor<Suscripcion> guardada = ArgumentCaptor.forClass(Suscripcion.class);
        verify(suscripciones).save(guardada.capture());
        assertEquals("PENDIENTE", guardada.getValue().getEstado());
        ArgumentCaptor<PagoSuscripcion> pago = ArgumentCaptor.forClass(PagoSuscripcion.class);
        verify(pagos).save(pago.capture());
        assertEquals(guardada.getValue().getId(), pago.getValue().getIdSuscripcion());
        assertEquals("recibo.pdf", pago.getValue().getReciboNombre());
        assertFalse(pago.getValue().isReciboValidado());
        assertEquals("ACTIVO", pago.getValue().getEstado());
    }

    @Test
    void validarActivaLaSuscripcion() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        suscripcion.setCorreo("ana@correo.com");
        suscripcion.setNombres("Ana Pérez");
        suscripcion.setNombreLiga("Liga Norte");
        PagoSuscripcion pago = pagoPendiente();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));
        LocalDate hasta = LocalDate.now().plusDays(14);
        League liga = ligaConVigencia(hasta);
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.validar(SUSCRIPCION_ID);

        assertTrue(vista.isReciboValidado());
        assertEquals("ACTIVO", vista.getEstado());
        assertEquals(hasta.plusMonths(1), liga.getValidUntil());
        assertTrue(pago.isVigenciaAmpliada());
        verify(leagues).save(liga);
        verify(correo).enviarPagoValidado(eq("ana@correo.com"), eq("Ana Pérez"), eq("Liga Norte"), anyString());
    }

    @Test
    void administrativoRegistraNuevoPago() {
        autenticarAdministrativo("ADMINISTRATIVO");
        Suscripcion suscripcion = suscripcionMia();
        PagoSuscripcion primero = pagoPendiente();
        primero.setReciboValidado(true);
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(primero));
        League liga = ligaConVigencia(LocalDate.now().plusDays(10));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.MiaView vista = service.registrarPago(PLAN_ID, "TRX-001", "15.50", recibo());

        ArgumentCaptor<PagoSuscripcion> guardado = ArgumentCaptor.forClass(PagoSuscripcion.class);
        verify(pagos).save(guardado.capture());
        assertEquals(SUSCRIPCION_ID, guardado.getValue().getIdSuscripcion());
        assertFalse(guardado.getValue().isReciboValidado());
        assertEquals("ACTIVO", guardado.getValue().getEstado());
        assertEquals("Liga Norte", vista.getNombreLiga());
    }

    @Test
    void noRegistraPagoSiHayPendiente() {
        autenticarAdministrativo("ADMINISTRATIVO");
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcionMia()));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarPago(PLAN_ID, "TRX-001", "15.50", recibo()));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(pagos, never()).save(any(PagoSuscripcion.class));
    }

    @Test
    void asistenteNoRegistraPago() {
        autenticarAdministrativo("ASISTENTE");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarPago(PLAN_ID, "TRX-001", "15.50", recibo()));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(pagos, never()).save(any(PagoSuscripcion.class));
    }

    @Test
    void validarPagoPosteriorSumaPeriodoSiLigaVigente() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionMia();
        suscripcion.setCorreo("ana@correo.com");
        suscripcion.setNombres("Ana Pérez");
        PagoSuscripcion primero = pagoPendiente();
        primero.setReciboValidado(true);
        primero.setVigenciaAmpliada(true);
        PagoSuscripcion nuevo = pagoPendiente();
        nuevo.setId(PAGO_NUEVO_ID);
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Arrays.asList(nuevo, primero));
        LocalDate hasta = LocalDate.now().plusDays(10);
        League liga = ligaConVigencia(hasta);
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.validar(SUSCRIPCION_ID);

        assertEquals(hasta.plusMonths(1), liga.getValidUntil());
        assertTrue(nuevo.isVigenciaAmpliada());
        assertTrue(vista.isVigenciaAmpliada());
        assertEquals("ACTIVO", vista.getEstado());
    }

    @Test
    void validarPagoPosteriorReiniciaVigenciaSiLigaVencida() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionMia();
        suscripcion.setCorreo("ana@correo.com");
        suscripcion.setNombres("Ana Pérez");
        PagoSuscripcion primero = pagoPendiente();
        primero.setReciboValidado(true);
        primero.setVigenciaAmpliada(true);
        PagoSuscripcion nuevo = pagoPendiente();
        nuevo.setId(PAGO_NUEVO_ID);
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Arrays.asList(nuevo, primero));
        League liga = ligaConVigencia(LocalDate.now().minusDays(1));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        service.validar(SUSCRIPCION_ID);

        LocalDate hoy = LocalDate.now();
        assertEquals(hoy, liga.getValidFrom());
        assertEquals(hoy.plusMonths(1), liga.getValidUntil());
        assertTrue(nuevo.isVigenciaAmpliada());
    }

    @Test
    void masterRegistraPagoEfectivoValidadoYAmpliaVigencia() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionMia();
        suscripcion.setCorreo("ana@correo.com");
        suscripcion.setNombres("Ana Pérez");
        suscripcion.setNombreLiga("Liga Norte");
        PagoSuscripcion pendiente = pagoPendiente();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pendiente));
        LocalDate hasta = LocalDate.now().plusDays(10);
        League liga = ligaConVigencia(hasta);
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.registrarPagoMaster(
                SUSCRIPCION_ID, PLAN_ID, "EFECTIVO", null, "15.50", null);

        ArgumentCaptor<PagoSuscripcion> guardado = ArgumentCaptor.forClass(PagoSuscripcion.class);
        verify(pagos, org.mockito.Mockito.atLeastOnce()).save(guardado.capture());
        PagoSuscripcion pago = guardado.getAllValues().get(0);
        assertEquals("EFECTIVO", pago.getMetodoPago());
        assertTrue(pago.isReciboValidado());
        assertTrue(pago.isVigenciaAmpliada());
        assertEquals("", pago.getNumeroComprobante());
        assertNull(pago.getRecibo());
        assertEquals("ACTIVO", suscripcion.getEstado());
        assertEquals("EFECTIVO", suscripcion.getMetodoPago());
        assertEquals(hasta.plusMonths(1), liga.getValidUntil());
        assertEquals("ACTIVO", vista.getEstado());
        verify(leagues).save(liga);
        verify(correo).enviarPagoValidado(eq("ana@correo.com"), eq("Ana Pérez"), eq("Liga Norte"), anyString());
    }

    @Test
    void masterRechazaTransferenciaSinRecibo() {
        autenticarMaster();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcionMia()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.registrarPagoMaster(SUSCRIPCION_ID, PLAN_ID, "TRANSFERENCIA", "TRX-001", "15.50", null));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(pagos, never()).save(any(PagoSuscripcion.class));
        verify(leagues, never()).save(any(League.class));
    }

    @Test
    void ampliarSoloDespuesDeValidar() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.ampliar(SUSCRIPCION_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(leagues, never()).save(any(League.class));
    }

    @Test
    void noAmpliaDosVeces() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        PagoSuscripcion pago = pagoPendiente();
        pago.setReciboValidado(true);
        pago.setVigenciaAmpliada(true);
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.ampliar(SUSCRIPCION_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(leagues, never()).save(any(League.class));
    }

    @Test
    void ampliarSumaElPeriodoDelPlan() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        suscripcion.setEstado("ACTIVO");
        PagoSuscripcion pago = pagoPendiente();
        pago.setReciboValidado(true);
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));
        League liga = new League();
        liga.setId(LIGA_ID);
        LocalDate hasta = LocalDate.now().plusDays(14);
        liga.setValidUntil(hasta);
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.ampliar(SUSCRIPCION_ID);

        assertTrue(vista.isVigenciaAmpliada());
        assertEquals(hasta.plusMonths(1), liga.getValidUntil());
        assertFalse(vista.getId() == null);
    }

    @Test
    void listarPorDefectoDevuelvePendientes() {
        autenticarMaster();
        Suscripcion pendiente = suscripcionConfirmada();
        pendiente.setNombreLiga("Liga Norte");
        pendiente.setCedula("1710000001");
        pendiente.setCorreo("ana@correo.com");
        pendiente.setEstado("PENDIENTE");
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        OffsetDateTime creacion = OffsetDateTime.parse("2026-12-30T15:00:00Z");
        pendiente.setFechaCreacion(creacion);
        pendiente.setFechaModificacion(creacion);
        pendiente.setUsuarioCreacion("ana");
        pendiente.setUsuarioModificacion("ana");
        when(suscripciones.buscar("", "", "", true, false)).thenReturn(Collections.singletonList(pendiente));

        List<SuscripcionViews.SuscripcionView> lista = service.listar(null, null, null, null);

        assertEquals(1, lista.size());
        assertFalse(lista.get(0).isReciboValidado());
        assertEquals("PENDIENTE", lista.get(0).getEstado());
        assertEquals(creacion, lista.get(0).getFechaCreacion());
        assertEquals("ana", lista.get(0).getUsuarioCreacion());
        verify(suscripciones).buscar("", "", "", true, false);
    }

    @Test
    void listarFiltraLigaCedulaCorreoYValidados() {
        autenticarMaster();
        when(suscripciones.buscar("%liga norte%", "%1710%", "%ana@%", true, true))
                .thenReturn(Collections.emptyList());

        service.listar("Liga Norte", "1710", "ana@", "VALIDADO");

        verify(suscripciones).buscar("%liga norte%", "%1710%", "%ana@%", true, true);
    }

    @Test
    void listarTodosNoFiltraValidacion() {
        autenticarMaster();
        when(suscripciones.buscar("", "", "", false, false)).thenReturn(Collections.emptyList());

        service.listar("", "", "", "TODOS");

        verify(suscripciones).buscar("", "", "", false, false);
    }

    @Test
    void inactivarExpiraLaLiga() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        League liga = new League();
        liga.setId(LIGA_ID);
        LocalDate hoy = LocalDate.now();
        liga.setValidFrom(hoy.minusDays(2));
        liga.setValidUntil(hoy.plusDays(12));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.inactivar(SUSCRIPCION_ID);

        LocalDate ayer = hoy.minusDays(1);
        assertEquals("INACTIVO", vista.getEstado());
        assertEquals(ayer, liga.getValidUntil());
        assertFalse(liga.getValidUntil().isBefore(liga.getValidFrom()));
        assertTrue(hoy.isAfter(liga.getValidUntil()));
        verify(leagues).save(liga);
    }

    @Test
    void activarRestauraPruebaDesdeLaConfirmacion() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        suscripcion.setEstado("INACTIVO");
        LocalDate confirmacion = LocalDate.now().minusDays(20);
        suscripcion.setFechaCreacion(confirmacion.atStartOfDay().atOffset(ZoneOffset.UTC));
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(suscripciones.buscarPorLiga(LIGA_ID)).thenReturn(Collections.singletonList(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        League liga = new League();
        liga.setId(LIGA_ID);
        liga.setValidFrom(LocalDate.now().minusDays(1));
        liga.setValidUntil(LocalDate.now().minusDays(1));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.activar(SUSCRIPCION_ID);

        assertEquals("PENDIENTE", vista.getEstado());
        assertEquals(confirmacion, liga.getValidFrom());
        assertEquals(confirmacion.plusDays(14), liga.getValidUntil());
        verify(leagues).save(liga);
    }

    @Test
    void activarRestauraPeriodoSiYaFueAmpliada() {
        autenticarMaster();
        Suscripcion anterior = suscripcionConfirmada();
        anterior.setId(UUID.fromString("44444444-4444-4444-4444-444444444440"));
        anterior.setFechaCreacion(LocalDate.now().minusDays(40).atStartOfDay().atOffset(ZoneOffset.UTC));
        Suscripcion ultima = suscripcionConfirmada();
        ultima.setEstado("INACTIVO");
        LocalDate confirmacion = LocalDate.now().minusDays(10);
        ultima.setFechaCreacion(confirmacion.atStartOfDay().atOffset(ZoneOffset.UTC));
        ultima.setPeriodoVigencia("MENSUAL");
        PagoSuscripcion pago = pagoPendiente();
        pago.setReciboValidado(true);
        pago.setVigenciaAmpliada(true);
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(ultima));
        when(suscripciones.buscarPorLiga(LIGA_ID)).thenReturn(Arrays.asList(ultima, anterior));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));
        League liga = new League();
        liga.setId(LIGA_ID);
        liga.setValidFrom(LocalDate.now().minusDays(1));
        liga.setValidUntil(LocalDate.now().minusDays(1));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        service.activar(SUSCRIPCION_ID);

        assertEquals(confirmacion, liga.getValidFrom());
        assertEquals(confirmacion.plusDays(14).plusMonths(1), liga.getValidUntil());
    }

    @Test
    void detalleDevuelveFechaDeCreacion() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        OffsetDateTime creacion = OffsetDateTime.parse("2026-12-30T15:00:00Z");
        suscripcion.setFechaCreacion(creacion);
        suscripcion.setFechaModificacion(creacion);
        suscripcion.setUsuarioCreacion("ana");
        suscripcion.setUsuarioModificacion("ana");
        suscripcion.setCorreo("ana@correo.com");
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        LocalDate vigencia = LocalDate.of(2027, 6, 30);
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(ligaConVigencia(vigencia)));

        SuscripcionViews.SuscripcionView vista = service.detalle(SUSCRIPCION_ID);

        assertEquals(SUSCRIPCION_ID, vista.getId());
        assertEquals(creacion, vista.getFechaCreacion());
        assertEquals("ana@correo.com", vista.getCorreo());
        assertEquals("ana", vista.getUsuarioCreacion());
        assertEquals(vigencia, vista.getValidUntil());
        assertEquals(1, vista.getPagos().size());
        assertEquals(PAGO_ID, vista.getPagos().get(0).getId());
        verify(pagos).buscarVistaPorSuscripcion(SUSCRIPCION_ID);
        verify(pagos, never()).buscarDeSuscripcion(any(), any());
    }

    @Test
    void verReciboConsultaElArchivoDelPago() {
        autenticarMaster();
        PagoSuscripcion pago = pagoPendiente();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcionConfirmada()));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));
        when(pagos.buscarDeSuscripcion(SUSCRIPCION_ID, PAGO_ID)).thenReturn(Optional.of(pago));

        SuscripcionViews.ReciboView recibo = service.reciboPago(SUSCRIPCION_ID, PAGO_ID);

        assertEquals("recibo.pdf", recibo.getNombre());
        assertEquals("application/pdf", recibo.getTipo());
        verify(pagos).buscarDeSuscripcion(SUSCRIPCION_ID, PAGO_ID);
    }

    @Test
    void pagosPendientesOrdenaDelMasAntiguo() {
        autenticarMaster();
        Suscripcion primera = suscripcionConfirmada();
        primera.setNombreLiga("Liga Norte");
        Suscripcion renovacion = suscripcionConfirmada();
        renovacion.setId(UUID.fromString("44444444-4444-4444-4444-444444444442"));
        renovacion.setNombreLiga("Liga Sur");
        renovacion.setEstado("ACTIVO");
        PagoSuscripcion antiguo = pagoPendiente();
        antiguo.setFechaCreacion(OffsetDateTime.parse("2026-12-01T10:00:00Z"));
        antiguo.setPeriodoVigencia("MENSUAL");
        PagoSuscripcion nuevo = pagoPendiente();
        nuevo.setId(PAGO_NUEVO_ID);
        nuevo.setIdSuscripcion(renovacion.getId());
        nuevo.setPeriodoVigencia("ANUAL");
        nuevo.setFechaCreacion(OffsetDateTime.parse("2026-12-20T10:00:00Z"));
        PagoSuscripcion validado = pagoPendiente();
        validado.setId(UUID.fromString("66666666-6666-6666-6666-666666666663"));
        validado.setReciboValidado(true);
        when(pagos.buscarPendientes()).thenReturn(Arrays.asList(antiguo, nuevo));
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(primera));
        when(suscripciones.findById(renovacion.getId())).thenReturn(Optional.of(renovacion));

        List<SuscripcionViews.PagoPendienteView> lista = service.pagosPendientes();

        assertEquals(2, lista.size());
        assertEquals(antiguo.getId(), lista.get(0).getIdPago());
        assertEquals("Liga Norte", lista.get(0).getNombreLiga());
        assertEquals("MENSUAL", lista.get(0).getPeriodoVigencia());
        assertEquals(nuevo.getId(), lista.get(1).getIdPago());
        assertEquals("Liga Sur", lista.get(1).getNombreLiga());
        assertEquals("ANUAL", lista.get(1).getPeriodoVigencia());
        assertEquals(SUSCRIPCION_ID, lista.get(0).getIdSuscripcion());
        assertEquals(renovacion.getId(), lista.get(1).getIdSuscripcion());
    }

    @Test
    void rechazarConMotivoLiberaUnNuevoPago() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        suscripcion.setCorreo("ana@correo.com");
        suscripcion.setNombres("Ana Pérez");
        suscripcion.setNombreLiga("Liga Norte");
        PagoSuscripcion pago = pagoPendiente();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));

        SuscripcionViews.SuscripcionView vista = service.rechazar(SUSCRIPCION_ID, "El comprobante no es legible");

        assertTrue(pago.isReciboRechazado());
        assertEquals("El comprobante no es legible", pago.getMotivoRechazo());
        assertEquals("PENDIENTE", vista.getEstado());
        assertTrue(vista.isReciboRechazado());
        verify(correo).enviarPagoRechazado("ana@correo.com", "Ana Pérez", "Liga Norte", "El comprobante no es legible");
        verify(leagues, never()).save(any(League.class));
    }

    @Test
    void validarPagoSeleccionado() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionConfirmada();
        suscripcion.setEstado("ACTIVO");
        PagoSuscripcion validado = pagoPendiente();
        validado.setReciboValidado(true);
        PagoSuscripcion pendiente = pagoPendiente();
        pendiente.setId(PAGO_NUEVO_ID);
        pendiente.setPeriodoVigencia("MENSUAL");
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarDeSuscripcion(SUSCRIPCION_ID, PAGO_NUEVO_ID)).thenReturn(Optional.of(pendiente));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Arrays.asList(pendiente, validado));
        League liga = ligaConVigencia(LocalDate.now().plusDays(10));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.SuscripcionView vista = service.validar(SUSCRIPCION_ID, PAGO_NUEVO_ID);

        assertTrue(pendiente.isReciboValidado());
        assertTrue(validado.isReciboValidado());
        assertEquals("ACTIVO", vista.getEstado());
        verify(pagos, org.mockito.Mockito.atLeastOnce()).save(pendiente);
    }

    @Test
    void validarPagoYaValidadoNoCambia() {
        autenticarMaster();
        PagoSuscripcion pago = pagoPendiente();
        pago.setReciboValidado(true);
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcionConfirmada()));
        when(pagos.buscarDeSuscripcion(SUSCRIPCION_ID, PAGO_ID)).thenReturn(Optional.of(pago));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.validar(SUSCRIPCION_ID, PAGO_ID));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verify(pagos, never()).save(any(PagoSuscripcion.class));
    }

    @Test
    void rechazarSinMotivoNoCambiaElPago() {
        autenticarMaster();
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcionConfirmada()));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pagoPendiente()));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.rechazar(SUSCRIPCION_ID, "  "));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        verify(pagos, never()).save(any(PagoSuscripcion.class));
    }

    @Test
    void registraPagoDespuesDeUnRechazo() {
        autenticarAdministrativo("ADMINISTRATIVO");
        Suscripcion suscripcion = suscripcionMia();
        suscripcion.setEstado("PENDIENTE");
        PagoSuscripcion rechazado = pagoPendiente();
        rechazado.setReciboRechazado(true);
        rechazado.setMotivoRechazo("Archivo incorrecto");
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(rechazado));
        League liga = ligaConVigencia(LocalDate.now().plusDays(10));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.MiaView vista = service.registrarPago(PLAN_ID, "TRX-001", "15.50", recibo());

        ArgumentCaptor<PagoSuscripcion> guardado = ArgumentCaptor.forClass(PagoSuscripcion.class);
        verify(pagos).save(guardado.capture());
        assertFalse(guardado.getValue().isReciboRechazado());
        assertFalse(vista.isPagoPendiente());
    }

    @Test
    void reemplazaReciboSoloSiEstaPendiente() {
        autenticarAdministrativo("ADMINISTRATIVO");
        Suscripcion suscripcion = suscripcionMia();
        PagoSuscripcion pendiente = pagoPendiente();
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pendiente));
        League liga = ligaConVigencia(LocalDate.now().plusDays(10));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));
        MockMultipartFile nuevo = new MockMultipartFile(
                "recibo", "nuevo.pdf", "application/pdf", "%PDF-1.4 nuevo".getBytes());

        service.reemplazarRecibo("TRX-002", "15.50", nuevo);

        assertEquals("nuevo.pdf", pendiente.getReciboNombre());
        verify(pagos).save(pendiente);

        pendiente.setReciboValidado(true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.reemplazarRecibo("TRX-002", "15.50", recibo()));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
    }

    @Test
    void pagoRechazadoNoApareceComoPendienteEnLaVistaMia() {
        autenticarAdministrativo("ADMINISTRATIVO");
        Suscripcion suscripcion = suscripcionMia();
        PagoSuscripcion rechazado = pagoPendiente();
        rechazado.setReciboRechazado(true);
        rechazado.setMotivoRechazo("Monto incompleto");
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcion));
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(rechazado));
        when(planes.findById(PLAN_ID)).thenReturn(Optional.of(plan));
        League liga = ligaConVigencia(LocalDate.now().plusDays(10));
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));

        SuscripcionViews.MiaView vista = service.mia();

        assertFalse(vista.isPagoPendiente());
        assertEquals("Monto incompleto", vista.getMotivoRechazo());
    }

    @Test
    void noMasterNoListaPagosPendientes() {
        master.setMaster(false);
        autenticarMaster();
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.pagosPendientes());
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    @Test
    void noMasterNoListaSuscripciones() {
        master.setMaster(false);
        autenticarMaster();
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.listar(null, null, null, null));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    @Test
    void iniciarExigeComprobanteYMonto() {
        MockMultipartFile recibo = new MockMultipartFile(
                "recibo", "recibo.pdf", "application/pdf", "%PDF-1.4 contenido".getBytes());
        ResponseStatusException sinComprobante = assertThrows(ResponseStatusException.class,
                () -> service.iniciar(PLAN_ID, "Ana Pérez", "1710000001", "ana@correo.com", "0991234567", "Liga Norte",
                        "nuevo", "Clave1!", "TRANSFERENCIA", " ", "15.50", recibo));
        assertEquals(HttpStatus.BAD_REQUEST, sinComprobante.getStatus());
        ResponseStatusException sinMonto = assertThrows(ResponseStatusException.class,
                () -> service.iniciar(PLAN_ID, "Ana Pérez", "1710000001", "ana@correo.com", "0991234567", "Liga Norte",
                        "nuevo", "Clave1!", "TRANSFERENCIA", "TRX-001", "", recibo));
        assertEquals(HttpStatus.BAD_REQUEST, sinMonto.getStatus());
    }

    @Test
    void historialPagosListaLosDeLaLiga() {
        autenticarAdministrativo("ADMINISTRATIVO");
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcionMia()));
        PagoSuscripcion pago = pagoPendiente();
        pago.setNumeroComprobante("TRX-001");
        pago.setMontoDeclarado(new BigDecimal("15.50"));
        pago.setFechaCreacion(OffsetDateTime.now());
        when(pagos.buscarPorSuscripcion(SUSCRIPCION_ID)).thenReturn(Collections.singletonList(pago));
        when(planes.findById(PLAN_ID)).thenReturn(Optional.of(plan));

        List<SuscripcionViews.HistorialPagoView> lista = service.historialPagos();

        assertEquals(1, lista.size());
        assertEquals("TRX-001", lista.get(0).getNumeroComprobante());
        assertEquals("PENDIENTE", lista.get(0).getEstadoPago());
        assertEquals("Plan mensual", lista.get(0).getNombrePlan());
        verify(pagos, never()).buscarDeSuscripcion(any(), any());
    }

    @Test
    void reciboPagoMioConsultaElArchivoDeLaLiga() {
        autenticarAdministrativo("ADMINISTRATIVO");
        when(suscripciones.buscarVigentePorUsuario("admin")).thenReturn(Optional.of(suscripcionMia()));
        PagoSuscripcion pago = pagoPendiente();
        when(pagos.buscarDeSuscripcion(SUSCRIPCION_ID, PAGO_ID)).thenReturn(Optional.of(pago));

        SuscripcionViews.ReciboView recibo = service.reciboPagoMio(PAGO_ID);

        assertEquals("recibo.pdf", recibo.getNombre());
        verify(pagos).buscarDeSuscripcion(SUSCRIPCION_ID, PAGO_ID);
    }

    @Test
    void reportePagosFiltraYSumaValidados() {
        autenticarMaster();
        Suscripcion suscripcion = suscripcionMia();
        PagoSuscripcion validado = pagoPendiente();
        validado.setReciboValidado(true);
        validado.setNumeroComprobante("TRX-010");
        validado.setMontoDeclarado(new BigDecimal("15.50"));
        validado.setFechaCreacion(OffsetDateTime.parse("2026-12-30T15:00:00Z"));
        PagoSuscripcion rechazado = pagoPendiente();
        rechazado.setId(PAGO_NUEVO_ID);
        rechazado.setReciboRechazado(true);
        rechazado.setMotivoRechazo("Monto incompleto");
        rechazado.setNumeroComprobante("TRX-011");
        rechazado.setMontoDeclarado(new BigDecimal("10.00"));
        rechazado.setFechaCreacion(OffsetDateTime.parse("2026-12-31T15:00:00Z"));
        when(pagos.buscarTodos()).thenReturn(Arrays.asList(rechazado, validado));
        when(suscripciones.findById(SUSCRIPCION_ID)).thenReturn(Optional.of(suscripcion));
        when(planes.findById(PLAN_ID)).thenReturn(Optional.of(plan));

        SuscripcionViews.ReportePagosView reporte = service.reportePagos(
                "2026-12-01", "2026-12-31", "Norte", "VALIDADO", "MENSUAL");

        assertEquals(1, reporte.getCantidad());
        assertEquals("TRX-010", reporte.getPagos().get(0).getNumeroComprobante());
        assertEquals(0, new BigDecimal("15.50").compareTo(reporte.getTotalValidado()));
    }

    @Test
    void noMasterNoConsultaReporte() {
        master.setMaster(false);
        autenticarMaster();
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.reportePagos(null, null, null, null, null));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    private SuscripcionViews.IniciarView iniciar(UUID idPlan) {
        MockMultipartFile recibo = new MockMultipartFile(
                "recibo", "recibo.pdf", "application/pdf", "%PDF-1.4 contenido".getBytes());
        return service.iniciar(idPlan, "Ana Pérez", "1710000001", "ana@correo.com", "0991234567", "Liga Norte",
                "nuevo", "Clave1!", "TRANSFERENCIA", "TRX-001", "15.50", recibo);
    }

    private SuscripcionPendiente pendiente(String usuario, String cedula, String correo) {
        SuscripcionPendiente pendiente = new SuscripcionPendiente();
        pendiente.setId(PENDIENTE_ID);
        pendiente.setNombreUsuario(usuario);
        pendiente.setCedula(cedula);
        pendiente.setCorreo(correo);
        pendiente.setNombres("Ana Pérez");
        pendiente.setEstado("ACTIVO");
        return pendiente;
    }

    private Suscripcion suscripcionConfirmada() {
        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setId(SUSCRIPCION_ID);
        suscripcion.setIdLiga(LIGA_ID);
        suscripcion.setPeriodoVigencia("MENSUAL");
        suscripcion.setEstado("PENDIENTE");
        return suscripcion;
    }

    private PagoSuscripcion pagoPendiente() {
        PagoSuscripcion pago = new PagoSuscripcion();
        pago.setId(PAGO_ID);
        pago.setIdSuscripcion(SUSCRIPCION_ID);
        pago.setIdPlanSuscripcion(PLAN_ID);
        pago.setMetodoPago("TRANSFERENCIA");
        pago.setPrecio(new BigDecimal("15.50"));
        pago.setPeriodoVigencia("MENSUAL");
        pago.setRecibo("%PDF".getBytes());
        pago.setReciboTipo("application/pdf");
        pago.setReciboNombre("recibo.pdf");
        pago.setReciboValidado(false);
        pago.setVigenciaAmpliada(false);
        pago.setEstado("ACTIVO");
        return pago;
    }

    private void autenticarMaster() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("master", "n", Collections.emptyList()));
        when(users.findWithMembershipsByUsername("master")).thenReturn(Optional.of(master));
    }

    private void autenticarAdministrativo(String rol) {
        AppUser admin = new AppUser();
        admin.setId(USUARIO_ID);
        admin.setUsername("admin");
        admin.setMaster(false);
        LeagueMembership membership = new LeagueMembership();
        membership.setRole(rol);
        admin.getMemberships().add(membership);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", "n", Collections.emptyList()));
        when(users.findWithMembershipsByUsername("admin")).thenReturn(Optional.of(admin));
    }

    private Suscripcion suscripcionMia() {
        Suscripcion suscripcion = suscripcionConfirmada();
        suscripcion.setIdUsuario(USUARIO_ID);
        suscripcion.setNombreLiga("Liga Norte");
        suscripcion.setIdPlanSuscripcion(PLAN_ID);
        suscripcion.setPrecio(new BigDecimal("15.50"));
        suscripcion.setEstado("ACTIVO");
        return suscripcion;
    }

    private League ligaConVigencia(LocalDate hasta) {
        League liga = new League();
        liga.setId(LIGA_ID);
        liga.setValidFrom(LocalDate.now().minusDays(20));
        liga.setValidUntil(hasta);
        return liga;
    }

    private MockMultipartFile recibo() {
        return new MockMultipartFile("recibo", "recibo.pdf", "application/pdf", "%PDF-1.4 contenido".getBytes());
    }
}
