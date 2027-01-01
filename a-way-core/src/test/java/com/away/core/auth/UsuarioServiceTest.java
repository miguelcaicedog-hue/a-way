package com.away.core.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsuarioServiceTest {

    private static final UUID LIGA_ID = UUID.fromString("55555555-5555-5555-5555-555555555551");
    private static final UUID OTRA_LIGA_ID = UUID.fromString("55555555-5555-5555-5555-555555555552");
    private static final UUID ANA_ID = UUID.fromString("77777777-7777-7777-7777-777777777771");
    private static final UUID LUIS_ID = UUID.fromString("77777777-7777-7777-7777-777777777772");

    private AppUserRepository users;
    private UsuarioLeagueRepository leagues;
    private SegundoFactorService segundoFactor;
    private UsuarioService service;
    private AppUser master;
    private League norte;
    private League sur;

    @BeforeEach
    void preparar() {
        users = mock(AppUserRepository.class);
        LeagueMembershipRepository memberships = mock(LeagueMembershipRepository.class);
        leagues = mock(UsuarioLeagueRepository.class);
        PasswordEncoder passwords = mock(PasswordEncoder.class);
        segundoFactor = mock(SegundoFactorService.class);
        service = new UsuarioService(users, memberships, leagues, passwords, segundoFactor);
        master = new AppUser();
        master.setUsername("master");
        master.setMaster(true);
        master.setEstado("ACTIVO");
        norte = liga(LIGA_ID, "Liga Norte");
        sur = liga(OTRA_LIGA_ID, "Liga Sur");
        when(leagues.findById(LIGA_ID)).thenReturn(Optional.of(norte));
        when(segundoFactor.estaActivo(org.mockito.ArgumentMatchers.any(AppUser.class))).thenReturn(false);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void listarFiltraUsuarioCorreoYLiga() {
        autenticarMaster();
        AppUser ana = usuario(ANA_ID, "ana", "ana@correo.com", "ACTIVO", norte);
        AppUser luis = usuario(LUIS_ID, "luis", "luis@correo.com", "ACTIVO", sur);
        when(users.listarConMembresias()).thenReturn(Arrays.asList(ana, luis));

        List<UsuarioViews.UsuarioView> porUsuario = service.listar(LIGA_ID, "ACTIVO", "ANA", null, null);
        List<UsuarioViews.UsuarioView> porCorreo = service.listar(LIGA_ID, "ACTIVO", null, "luis@", null);
        List<UsuarioViews.UsuarioView> porLiga = service.listar(LIGA_ID, "ACTIVO", null, null, "norte");

        assertEquals(1, porUsuario.size());
        assertEquals("ana", porUsuario.get(0).getUsername());
        assertEquals(1, porCorreo.size());
        assertEquals("luis", porCorreo.get(0).getUsername());
        assertEquals(1, porLiga.size());
        assertEquals("ana", porLiga.get(0).getUsername());
    }

    private void autenticarMaster() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("master", "n", Collections.emptyList()));
        when(users.findWithMembershipsByUsername("master")).thenReturn(Optional.of(master));
    }

    private AppUser usuario(UUID id, String username, String email, String estado, League league) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(email);
        user.setDisplayName(username);
        user.setMaster(false);
        user.setEstado(estado);
        LeagueMembership membership = new LeagueMembership();
        membership.setId(UUID.randomUUID());
        membership.setUser(user);
        membership.setLeague(league);
        membership.setRole("ADMINISTRATIVO");
        user.getMemberships().add(membership);
        return user;
    }

    private League liga(UUID id, String nombre) {
        League league = new League();
        league.setId(id);
        league.setName(nombre);
        return league;
    }
}
