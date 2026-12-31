package com.away.core.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlanSuscripcionServiceTest {

    private PlanSuscripcionRepository planes;
    private AppUserRepository users;
    private PlanSuscripcionService service;
    private AppUser master;
    private AppUser admin;

    @BeforeEach
    void preparar() {
        planes = mock(PlanSuscripcionRepository.class);
        users = mock(AppUserRepository.class);
        service = new PlanSuscripcionService(planes, users);
        master = new AppUser();
        master.setUsername("master");
        master.setMaster(true);
        admin = new AppUser();
        admin.setUsername("admin");
        admin.setMaster(false);
        when(planes.save(any(PlanSuscripcion.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void masterCreaPlan() {
        autenticar("master", master);
        when(planes.contarNombre("Plan mensual")).thenReturn(0L);
        PlanSuscripcionViews.PlanRequest request = pedido("Plan mensual", "MENSUAL", "15.50", "ACTIVO");
        PlanSuscripcionViews.PlanView vista = service.crear(request);
        assertEquals("Plan mensual", vista.getNombre());
        assertEquals("MENSUAL", vista.getPeriodoVigencia());
        assertEquals(new BigDecimal("15.50"), vista.getPrecio());
        assertEquals("ACTIVO", vista.getEstado());
    }

    @Test
    void masterRechazaNombreDuplicado() {
        autenticar("master", master);
        when(planes.contarNombre("Plan mensual")).thenReturn(1L);
        PlanSuscripcionViews.PlanRequest request = pedido("Plan mensual", "MENSUAL", "15.50", "ACTIVO");
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.crear(request));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatus());
        assertEquals("Ya existe un plan con ese nombre", error.getReason());
    }

    @Test
    void masterEditaPlan() {
        autenticar("master", master);
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222221");
        PlanSuscripcion plan = new PlanSuscripcion();
        plan.setId(id);
        plan.setNombre("Plan mensual");
        plan.setPeriodoVigencia("MENSUAL");
        plan.setPrecio(new BigDecimal("15.50"));
        plan.setEstado("ACTIVO");
        when(planes.findById(id)).thenReturn(Optional.of(plan));
        when(planes.contarNombreExcepto("Plan anual", id)).thenReturn(0L);
        PlanSuscripcionViews.PlanView vista = service.actualizar(id, pedido("Plan anual", "ANUAL", "120.00", "ACTIVO"));
        assertEquals("Plan anual", vista.getNombre());
        assertEquals("ANUAL", vista.getPeriodoVigencia());
        assertEquals(new BigDecimal("120.00"), vista.getPrecio());
    }

    @Test
    void noMasterNoConsulta() {
        autenticar("admin", admin);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.listar("", "ACTIVO"));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
    }

    @Test
    void inactivarMarcaInactivo() {
        autenticar("master", master);
        UUID id = UUID.fromString("22222222-2222-2222-2222-222222222221");
        PlanSuscripcion plan = new PlanSuscripcion();
        plan.setId(id);
        plan.setNombre("Plan mensual");
        plan.setEstado("ACTIVO");
        when(planes.findById(id)).thenReturn(Optional.of(plan));
        service.inactivar(id);
        assertEquals("INACTIVO", plan.getEstado());
        assertEquals("master", plan.getUsuarioModificacion());
    }

    private void autenticar(String username, AppUser user) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "n", Collections.emptyList()));
        when(users.findWithMembershipsByUsername(username)).thenReturn(Optional.of(user));
    }

    private PlanSuscripcionViews.PlanRequest pedido(String nombre, String periodo, String precio, String estado) {
        PlanSuscripcionViews.PlanRequest request = new PlanSuscripcionViews.PlanRequest();
        request.setNombre(nombre);
        request.setPeriodoVigencia(periodo);
        request.setPrecio(new BigDecimal(precio));
        request.setEstado(estado);
        return request;
    }
}
