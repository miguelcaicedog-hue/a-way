package com.away.core.auth;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SegundoFactorCatalogoTest {

    @Test
    void menuIncluyeOpcionBajoSeguridad() {
        assertTrue(MenuRolCatalog.opciones().contains("segundo-factor"));
        MenuRolCatalog.Nodo nodo = MenuRolCatalog.buscar("opcion:segundo-factor");
        assertEquals("menu:seguridad", nodo.getPadre());
    }

    @Test
    void rutasAutenticadasMapeanLaOpcion() {
        assertEquals("segundo-factor", MenuRolCatalog.opcionDeRuta("POST", "/api/auth/segundo-factor/iniciar"));
        assertEquals("segundo-factor", MenuRolCatalog.opcionDeRuta("POST", "/api/auth/segundo-factor/confirmar"));
        assertEquals("segundo-factor", MenuRolCatalog.opcionDeRuta("POST", "/api/auth/segundo-factor/desactivar"));
        assertEquals("segundo-factor", MenuRolCatalog.opcionDeRuta("POST", "/api/auth/segundo-factor/codigos-respaldo"));
    }

    @Test
    void loginCancelarYConsultaQuedanFuera() {
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/auth/login"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/auth/segundo-factor"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/auth/cancelar-segundo-factor"));
        assertNull(MenuRolCatalog.opcionDeRuta("GET", "/api/auth/segundo-factor"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/login", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/segundo-factor", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/cancelar-segundo-factor", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/auth/segundo-factor", null).isEmpty());
    }

    @Test
    void postMapeaFuncionalidadesDeMantenimiento() {
        assertEquals(List.of("segundo-factor:activar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/segundo-factor/iniciar", null));
        assertEquals(List.of("segundo-factor:confirmar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/segundo-factor/confirmar", null));
        assertEquals(List.of("segundo-factor:desactivar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/segundo-factor/desactivar", null));
        assertEquals(List.of("segundo-factor:regenerar-codigos"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/segundo-factor/codigos-respaldo", null));
        assertEquals("Mantenimiento", FuncionalidadCatalog.buscar("segundo-factor:activar").getCategoria());
        assertEquals("segundo-factor", FuncionalidadCatalog.buscar("segundo-factor:activar").getOpcion());
        assertTrue(FuncionalidadCatalog.codigos().containsAll(Arrays.asList(
                "segundo-factor:activar",
                "segundo-factor:confirmar",
                "segundo-factor:desactivar",
                "segundo-factor:regenerar-codigos")));
        assertFalse(FuncionalidadCatalog.codigos().contains("segundo-factor:consultar"));
    }

    @Test
    void desactivacionMasterNoUsaCatalogoDeMenu() {
        assertNull(MenuRolCatalog.opcionDeRuta("POST",
                "/api/usuarios/22222222-2222-2222-2222-222222222221/segundo-factor/desactivar"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                "/api/usuarios/22222222-2222-2222-2222-222222222221/segundo-factor/desactivar", null).isEmpty());
    }
}
