package com.away.core.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvitacionUsuarioServiceTest {

    private static final UUID LIGA_ID = UUID.fromString("55555555-5555-5555-5555-555555555551");
    private static final UUID OTRA_LIGA_ID = UUID.fromString("55555555-5555-5555-5555-555555555552");
    private static final UUID ADMIN_ID = UUID.fromString("77777777-7777-7777-7777-777777777771");
    private static final UUID USUARIO_ID = UUID.fromString("77777777-7777-7777-7777-777777777772");
    private static final UUID PENDIENTE_ID = UUID.fromString("88888888-8888-8888-8888-888888888881");

    private UsuarioPendienteRepository pendientes;
    private AppUserRepository users;
    private LeagueMembershipRepository memberships;
    private UsuarioLeagueRepository leagues;
    private SuscripcionRepository suscripciones;
    private ClaveService claves;
    private CorreoService correo;
    private PasswordEncoder passwords;
    private InvitacionUsuarioService service;
    private League liga;

    @BeforeEach
    void preparar() {
        pendientes = mock(UsuarioPendienteRepository.class);
        users = mock(AppUserRepository.class);
        memberships = mock(LeagueMembershipRepository.class);
        leagues = mock(UsuarioLeagueRepository.class);
        suscripciones = mock(SuscripcionRepository.class);
        claves = mock(ClaveService.class);
        correo = mock(CorreoService.class);
        passwords = mock(PasswordEncoder.class);
        service = new InvitacionUsuarioService(pendientes, users, memberships, leagues, suscripciones,
                claves, correo, passwords);
        liga = ligaVigente(LIGA_ID);
        when(passwords.encode(anyString())).thenAnswer(invocation -> "hash:" + invocation.getArgument(0));
        when(passwords.matches(anyString(), anyString())).thenAnswer(invocation ->
                ("hash:" + invocation.getArgument(0)).equals(invocation.getArgument(1)));
        when(pendientes.save(any(UsuarioPendiente.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(memberships.save(any(LeagueMembership.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(correo.enviarTokenInvitacion(anyString(), anyString())).thenReturn(true);
        when(pendientes.buscarActivoPorCorreo(anyString())).thenReturn(Optional.empty());
        when(users.buscarPorUsuarioOCorreo(anyString())).thenReturn(Optional.empty());
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(liga));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void identificarUsuarioNormalPideClave() {
        when(pendientes.buscarActivoPorCorreo("ana")).thenReturn(Optional.empty());
        assertEquals("CLAVE", service.identificar("ana").getSiguiente());
    }

    @Test
    void identificarInvitacionPendientePideTokenAunqueHayaVencido() {
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "1234", OffsetDateTime.now().minusHours(1));
        when(pendientes.buscarActivoPorCorreo("ana@correo.com")).thenReturn(Optional.of(pendiente));
        assertEquals("TOKEN", service.identificar("ana@correo.com").getSiguiente());
    }

    @Test
    void identificarDesconocidoPideClave() {
        assertEquals("CLAVE", service.identificar("nadie@correo.com").getSiguiente());
    }

    @Test
    void altaNuevaGuardaPendienteYEnviaToken() {
        autenticarAdministrativo();
        InvitacionViews.AltaView vista = service.alta("Nuevo@Correo.com", LIGA_ID, null);
        ArgumentCaptor<UsuarioPendiente> guardado = ArgumentCaptor.forClass(UsuarioPendiente.class);
        verify(pendientes).save(guardado.capture());
        assertEquals("INVITADO", vista.getTipo());
        assertEquals("nuevo@correo.com", guardado.getValue().getCorreo());
        assertEquals("ASISTENTE", guardado.getValue().getRol());
        assertEquals(LIGA_ID, guardado.getValue().getIdLiga());
        assertTrue(guardado.getValue().getFechaVenceToken().isAfter(OffsetDateTime.now().plusHours(47)));
        verify(correo).enviarTokenInvitacion(org.mockito.ArgumentMatchers.eq("nuevo@correo.com"), anyString());
    }

    @Test
    void correoExistenteAsociaComoAsistente() {
        autenticarAdministrativo();
        AppUser existente = usuario("luis", "luis@correo.com", false);
        when(users.buscarPorUsuarioOCorreo("luis@correo.com")).thenReturn(Optional.of(existente));
        when(memberships.findByUser_IdAndLeague_Id(USUARIO_ID, LIGA_ID)).thenReturn(Optional.empty());
        InvitacionViews.AltaView vista = service.alta("luis@correo.com", LIGA_ID, null);
        ArgumentCaptor<LeagueMembership> guardado = ArgumentCaptor.forClass(LeagueMembership.class);
        verify(memberships).save(guardado.capture());
        assertEquals("ASOCIADO", vista.getTipo());
        assertEquals("ASISTENTE", guardado.getValue().getRole());
        assertEquals(LIGA_ID, guardado.getValue().getLeague().getId());
        verify(pendientes, never()).save(any(UsuarioPendiente.class));
    }

    @Test
    void tokenValidoDejaElPerfilPendiente() {
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "4321", OffsetDateTime.now().plusHours(2));
        when(pendientes.buscarActivoPorCorreo("ana@correo.com")).thenReturn(Optional.of(pendiente));
        MockHttpServletRequest request = new MockHttpServletRequest();
        InvitacionViews.PerfilPendienteView vista = service.ingresar("ana@correo.com", "4321", request);
        assertTrue(vista.isPerfilPendiente());
        assertEquals(PENDIENTE_ID.toString(), request.getSession().getAttribute(InvitacionUsuarioService.SESION_INVITACION));
    }

    @Test
    void tokenVencidoPideReenvio() {
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "4321", OffsetDateTime.now().minusMinutes(1));
        when(pendientes.buscarActivoPorCorreo("ana@correo.com")).thenReturn(Optional.of(pendiente));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.ingresar("ana@correo.com", "4321", new MockHttpServletRequest()));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("El token venció. Pide al administrador que lo reenvíe.", error.getReason());
    }

    @Test
    void completarCreaUsuarioYAsistente() {
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "4321", OffsetDateTime.now().plusHours(2));
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true).setAttribute(InvitacionUsuarioService.SESION_INVITACION, PENDIENTE_ID.toString());
        AppUser creado = service.completar("Ana Pérez", "anap", "Clave1!", request);
        assertEquals("anap", creado.getUsername());
        assertEquals("ana@correo.com", creado.getEmail());
        assertEquals("INACTIVO", pendiente.getEstado());
        ArgumentCaptor<LeagueMembership> guardado = ArgumentCaptor.forClass(LeagueMembership.class);
        verify(memberships).save(guardado.capture());
        assertEquals("ASISTENTE", guardado.getValue().getRole());
        verify(claves).validarNueva("Clave1!");
    }

    @Test
    void reenviarInvalidaElTokenAnterior() {
        autenticarAdministrativo();
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "1111", OffsetDateTime.now().plusHours(2));
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));
        service.reenviar(PENDIENTE_ID, LIGA_ID, null);
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(correo).enviarTokenInvitacion(org.mockito.ArgumentMatchers.eq("ana@correo.com"), token.capture());
        assertFalse(passwords.matches("1111", pendiente.getHashToken()));
        assertTrue(passwords.matches(token.getValue(), pendiente.getHashToken()));
        when(pendientes.buscarActivoPorCorreo("ana@correo.com")).thenReturn(Optional.of(pendiente));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.ingresar("ana@correo.com", "1111", new MockHttpServletRequest()));
        assertEquals("El token no es válido", error.getReason());
        InvitacionViews.PerfilPendienteView vista = service.ingresar(
                "ana@correo.com", token.getValue(), new MockHttpServletRequest());
        assertTrue(vista.isPerfilPendiente());
    }

    @Test
    void eliminarDejaLaInvitacionEliminada() {
        autenticarAdministrativo();
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "1111", OffsetDateTime.now().plusHours(2));
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));

        InvitacionViews.AltaView vista = service.eliminar(PENDIENTE_ID, LIGA_ID, null);

        assertEquals("ELIMINADO", pendiente.getEstado());
        assertEquals("admin", pendiente.getUsuarioModificacion());
        assertEquals("Se eliminó la invitación.", vista.getMensaje());
        verify(pendientes).save(pendiente);
    }

    @Test
    void eliminarInvitacionDeOtraLigaNoCambiaElEstado() {
        autenticarAdministrativo();
        UsuarioPendiente pendiente = pendiente("ana@correo.com", "1111", OffsetDateTime.now().plusHours(2));
        pendiente.setIdLiga(OTRA_LIGA_ID);
        when(pendientes.findById(PENDIENTE_ID)).thenReturn(Optional.of(pendiente));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.eliminar(PENDIENTE_ID, LIGA_ID, null));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("ACTIVO", pendiente.getEstado());
        verify(pendientes, never()).save(pendiente);
    }

    @Test
    void asistenteNoPuedeInvitar() {
        autenticar("ASISTENTE");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.alta("nuevo@correo.com", LIGA_ID, null));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verify(pendientes, never()).save(any(UsuarioPendiente.class));
    }

    @Test
    void suscripcionNoVigenteRechaza() {
        autenticarAdministrativo();
        Suscripcion suscripcion = suscripcionActiva();
        suscripcion.setEstado("PENDIENTE");
        when(suscripciones.buscarPorLiga(LIGA_ID)).thenReturn(Collections.singletonList(suscripcion));
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.alta("nuevo@correo.com", LIGA_ID, null));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        assertEquals("La suscripción no está vigente", error.getReason());
    }

    @Test
    void otraLigaSeRechaza() {
        autenticarAdministrativo();
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.alta("nuevo@correo.com", OTRA_LIGA_ID, null));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        assertEquals("Solo puedes administrar los usuarios de tu liga", error.getReason());
    }

    private void autenticarAdministrativo() {
        autenticar("ADMINISTRATIVO");
        when(suscripciones.buscarPorLiga(LIGA_ID)).thenReturn(Collections.singletonList(suscripcionActiva()));
    }

    private void autenticar(String rol) {
        AppUser admin = usuario("admin", "admin@correo.com", false);
        admin.setId(ADMIN_ID);
        LeagueMembership membership = new LeagueMembership();
        membership.setRole(rol);
        membership.setLeague(liga);
        membership.setUser(admin);
        when(users.findWithMembershipsByUsername("admin")).thenReturn(Optional.of(admin));
        when(memberships.listarPorUsuario(ADMIN_ID)).thenReturn(Collections.singletonList(membership));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin", "n", Collections.emptyList()));
    }

    private UsuarioPendiente pendiente(String correoValor, String token, OffsetDateTime vence) {
        UsuarioPendiente pendiente = new UsuarioPendiente();
        pendiente.setId(PENDIENTE_ID);
        pendiente.setIdLiga(LIGA_ID);
        pendiente.setCorreo(correoValor);
        pendiente.setRol("ASISTENTE");
        pendiente.setHashToken("hash:" + token);
        pendiente.setFechaVenceToken(vence);
        pendiente.setEstado("ACTIVO");
        return pendiente;
    }

    private AppUser usuario(String username, String email, boolean master) {
        AppUser user = new AppUser();
        user.setId(USUARIO_ID);
        user.setUsername(username);
        user.setEmail(email);
        user.setDisplayName(username);
        user.setMaster(master);
        user.setEstado("ACTIVO");
        return user;
    }

    private League ligaVigente(UUID id) {
        League league = new League();
        league.setId(id);
        league.setName("Liga Norte");
        league.setActive(true);
        league.setValidFrom(LocalDate.now().minusDays(1));
        league.setValidUntil(LocalDate.now().plusDays(10));
        return league;
    }

    private Suscripcion suscripcionActiva() {
        Suscripcion suscripcion = new Suscripcion();
        suscripcion.setIdUsuario(ADMIN_ID);
        suscripcion.setIdLiga(LIGA_ID);
        suscripcion.setEstado("ACTIVO");
        return suscripcion;
    }
}
