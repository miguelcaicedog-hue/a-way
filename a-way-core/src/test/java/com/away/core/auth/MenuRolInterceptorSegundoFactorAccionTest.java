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

class MenuRolInterceptorSegundoFactorAccionTest {

    private MenuRolService menus;
    private FuncionalidadRolService funcionalidades;
    private FuncionalidadSegundoFactorService segundoFactorFuncionalidades;
    private AppUserRepository users;
    private OlvideClaveService olvideClave;
    private MenuRolInterceptor interceptor;

    @BeforeEach
    void preparar() {
        menus = mock(MenuRolService.class);
        funcionalidades = mock(FuncionalidadRolService.class);
        segundoFactorFuncionalidades = mock(FuncionalidadSegundoFactorService.class);
        users = mock(AppUserRepository.class);
        olvideClave = mock(OlvideClaveService.class);
        interceptor = new MenuRolInterceptor(menus, funcionalidades, segundoFactorFuncionalidades, users, olvideClave);

        AppUser user = new AppUser();
        user.setId(UUID.fromString("22222222-2222-2222-2222-222222222223"));
        user.setUsername("asistente");
        user.setEstado("ACTIVO");
        when(users.findWithMembershipsByUsername("asistente")).thenReturn(Optional.of(user));
        when(olvideClave.claveTemporalVencida(user)).thenReturn(false);
        when(menus.permite(eq("asistente"), eq("canchas"), any())).thenReturn(true);
        when(funcionalidades.permite(eq("asistente"), anyList(), any())).thenReturn(true);
    }

    @Test
    void funcionalidadMarcadaSinAutorizacionResponde428() throws Exception {
        when(segundoFactorFuncionalidades.codigoExigido(eq("asistente"), anyList(), any(), any()))
                .thenReturn("canchas:guardar");
        when(segundoFactorFuncionalidades.consumirAutorizacion(any(), eq("canchas:guardar"))).thenReturn(false);
        MockHttpServletRequest request = pedido();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(428, response.getStatus());
        assertTrue(response.getContentAsString().contains("SEGUNDO_FACTOR_REQUERIDO"));
    }

    @Test
    void autorizacionValidaDejaPasarUnaVez() throws Exception {
        when(segundoFactorFuncionalidades.codigoExigido(eq("asistente"), anyList(), any(), any()))
                .thenReturn("canchas:guardar");
        when(segundoFactorFuncionalidades.consumirAutorizacion(any(), eq("canchas:guardar"))).thenReturn(true);
        MockHttpServletRequest request = pedido();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void sinSegundoFactorLaPeticionPasa() throws Exception {
        when(segundoFactorFuncionalidades.codigoExigido(eq("asistente"), anyList(), any(), any())).thenReturn(null);
        MockHttpServletRequest request = pedido();
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    private MockHttpServletRequest pedido() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/canchas");
        request.setUserPrincipal(new Principal() {
            @Override
            public String getName() {
                return "asistente";
            }
        });
        return request;
    }
}
