package com.away.core.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.security.Principal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MenuRolInterceptorSegundoFactorTest {

    private MenuRolService menus;
    private FuncionalidadRolService funcionalidades;
    private AppUserRepository users;
    private OlvideClaveService olvideClave;
    private MenuRolInterceptor interceptor;
    private AppUser user;

    @BeforeEach
    void preparar() {
        menus = mock(MenuRolService.class);
        funcionalidades = mock(FuncionalidadRolService.class);
        users = mock(AppUserRepository.class);
        olvideClave = mock(OlvideClaveService.class);
        interceptor = new MenuRolInterceptor(menus, funcionalidades, mock(FuncionalidadSegundoFactorService.class), users, olvideClave);

        user = new AppUser();
        user.setId(UUID.fromString("22222222-2222-2222-2222-222222222223"));
        user.setUsername("asistente");
        user.setEstado("ACTIVO");
        when(users.findWithMembershipsByUsername("asistente")).thenReturn(Optional.of(user));
        when(olvideClave.claveTemporalVencida(user)).thenReturn(false);
        when(menus.permite(eq("asistente"), eq("segundo-factor"), any())).thenReturn(true);
        when(funcionalidades.permite(eq("asistente"), anyList(), any())).thenReturn(true);
    }

    @Test
    void claveTemporalBloqueaSegundoFactor() throws Exception {
        MockHttpServletRequest request = pedido("POST", "/api/auth/segundo-factor/iniciar");
        request.getSession(true).setAttribute(OlvideClaveService.SESION_CLAVE_TEMPORAL, Boolean.TRUE);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("Debes cambiar la clave temporal"));
    }

    @Test
    void claveTemporalSiguePermitiendoCambioDeClave() throws Exception {
        MockHttpServletRequest request = pedido("POST", "/api/auth/cambiar-clave");
        request.getSession(true).setAttribute(OlvideClaveService.SESION_CLAVE_TEMPORAL, Boolean.TRUE);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void sinOpcionDeMenuResponde403() throws Exception {
        when(menus.permite(eq("asistente"), eq("segundo-factor"), any())).thenReturn(false);
        MockHttpServletRequest request = pedido("POST", "/api/auth/segundo-factor/iniciar");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("No tienes permiso para esta opción"));
    }

    @Test
    void consultaDeEstadoNoExigeLaOpcion() throws Exception {
        when(menus.permite(eq("asistente"), eq("segundo-factor"), any())).thenReturn(false);
        MockHttpServletRequest request = pedido("GET", "/api/auth/segundo-factor");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    private MockHttpServletRequest pedido(String method, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setUserPrincipal(new Principal() {
            @Override
            public String getName() {
                return "asistente";
            }
        });
        return request;
    }
}
