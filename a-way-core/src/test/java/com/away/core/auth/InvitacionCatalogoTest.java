package com.away.core.auth;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InvitacionCatalogoTest {

    @Test
    void menuIncluyeUsuariosDeLaLigaBajoSeguridad() {
        assertTrue(MenuRolCatalog.opciones().contains("usuarios-liga"));
        assertEquals("menu:seguridad", MenuRolCatalog.buscar("opcion:usuarios-liga").getPadre());
        assertFalse(MenuRolCatalog.opciones().contains("usuarios"));
    }

    @Test
    void rutasPublicasYDeLaOpcion() {
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/auth/identificar"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/auth/invitacion"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/auth/invitacion/completar"));
        assertEquals("usuarios-liga", MenuRolCatalog.opcionDeRuta("GET", "/api/usuarios-liga"));
        assertEquals("usuarios-liga", MenuRolCatalog.opcionDeRuta("POST", "/api/usuarios-liga"));
        assertEquals("usuarios-liga", MenuRolCatalog.opcionDeRuta("POST",
                "/api/usuarios-liga/22222222-2222-2222-2222-222222222221/reenviar"));
        assertEquals("usuarios-liga", MenuRolCatalog.opcionDeRuta("POST",
                "/api/usuarios-liga/22222222-2222-2222-2222-222222222221/eliminar"));
    }

    @Test
    void guardarYReenviarMapeanFuncionalidades() {
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/usuarios-liga", null).isEmpty());
        assertEquals(List.of("usuarios-liga:guardar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/usuarios-liga", null));
        assertEquals(List.of("usuarios-liga:reenviar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/usuarios-liga/22222222-2222-2222-2222-222222222221/reenviar", null));
        assertEquals(List.of("usuarios-liga:eliminar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/usuarios-liga/22222222-2222-2222-2222-222222222221/eliminar", null));
        assertEquals("Mantenimiento", FuncionalidadCatalog.buscar("usuarios-liga:guardar").getCategoria());
        assertEquals("Proceso", FuncionalidadCatalog.buscar("usuarios-liga:reenviar").getCategoria());
        assertEquals("Mantenimiento", FuncionalidadCatalog.buscar("usuarios-liga:eliminar").getCategoria());
        assertTrue(FuncionalidadCatalog.codigos().containsAll(Arrays.asList(
                "usuarios-liga:guardar", "usuarios-liga:reenviar", "usuarios-liga:eliminar")));
        assertFalse(FuncionalidadCatalog.codigos().contains("usuarios-liga:consultar"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/auth/identificar", null).isEmpty());
    }
}
