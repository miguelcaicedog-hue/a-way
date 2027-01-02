package com.away.core.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FuncionalidadSegundoFactorServiceTest {

    private static final UUID LIGA_ID = UUID.fromString("55555555-5555-5555-5555-555555555551");

    private RolFuncionalidadSegundoFactorRepository asignaciones;
    private RolFuncionalidadRepository funcionalidades;
    private AppUserRepository users;
    private UsuarioLeagueRepository leagues;
    private SegundoFactorService segundoFactor;
    private ClaveService claves;
    private FuncionalidadSegundoFactorService service;
    private final java.util.ArrayList<RolFuncionalidadSegundoFactor> guardadas = new java.util.ArrayList<RolFuncionalidadSegundoFactor>();

    @BeforeEach
    void preparar() {
        asignaciones = mock(RolFuncionalidadSegundoFactorRepository.class);
        funcionalidades = mock(RolFuncionalidadRepository.class);
        users = mock(AppUserRepository.class);
        leagues = mock(UsuarioLeagueRepository.class);
        segundoFactor = mock(SegundoFactorService.class);
        claves = mock(ClaveService.class);
        service = new FuncionalidadSegundoFactorService(asignaciones, funcionalidades, users, leagues, segundoFactor, claves);
        AppUser master = new AppUser();
        master.setUsername("master");
        master.setMaster(true);
        when(users.findWithMembershipsByUsername("master")).thenReturn(Optional.of(master));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("master", "n/a"));
        when(asignaciones.save(any(RolFuncionalidadSegundoFactor.class))).thenAnswer(invocation -> {
            RolFuncionalidadSegundoFactor fila = invocation.getArgument(0);
            guardadas.removeIf(actual -> actual.getCodigo().equals(fila.getCodigo()));
            guardadas.add(fila);
            return fila;
        });
        when(asignaciones.findByIdLigaIsNullAndRolAndEstado("MASTER", "ACTIVO")).thenAnswer(invocation -> guardadas);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void masterSeGuardaSinLiga() {
        List<FuncionalidadSegundoFactorService.ItemView> vista = service.guardar(
                null, "MASTER", Collections.singletonList("canchas:guardar"), "clave-correcta");

        assertFalse(vista.isEmpty());
        FuncionalidadSegundoFactorService.ItemView guardar = vista.stream()
                .filter(item -> "canchas:guardar".equals(item.getCodigo()))
                .findFirst()
                .orElseThrow(AssertionError::new);
        assertTrue(guardar.isExigido());
    }

    @Test
    void claveIncorrectaNoGuarda() {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave actual no es correcta"))
                .when(claves).exigirActual("mala");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.guardar(null, "MASTER", Collections.singletonList("canchas:guardar"), "mala"));

        assertEquals(400, error.getStatus().value());
        assertEquals("La clave actual no es correcta", error.getReason());
        assertTrue(guardadas.isEmpty());
    }

    @Test
    void administrativoExigeLiga() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.listar(null, "ADMINISTRATIVO"));
        assertEquals(400, error.getStatus().value());
    }

    @Test
    void codigoNoMarcadoNoSeExige() {
        AppUser user = new AppUser();
        user.setUsername("master");
        user.setMaster(true);
        when(users.findWithMembershipsByUsername("master")).thenReturn(Optional.of(user));
        when(segundoFactor.estaActivo(user)).thenReturn(true);

        String exigido = service.codigoExigido("master", Collections.singletonList("canchas:guardar"), null, LIGA_ID);

        assertEquals(null, exigido);
    }

    @Test
    void sinSegundoFactorNoExigeCodigo() {
        AppUser user = new AppUser();
        user.setUsername("ana");
        user.setMaster(false);
        when(users.findWithMembershipsByUsername("ana")).thenReturn(Optional.of(user));
        when(segundoFactor.estaActivo(user)).thenReturn(false);

        assertEquals(null, service.codigoExigido("ana", Collections.singletonList("canchas:guardar"), null, LIGA_ID));
        assertTrue(service.deUsuario("ana", LIGA_ID).isEmpty());
    }
}
