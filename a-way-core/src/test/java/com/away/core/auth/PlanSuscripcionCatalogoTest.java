package com.away.core.auth;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanSuscripcionCatalogoTest {

    @Test
    void consultaQuedaFueraDeFuncionalidades() {
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/planes-suscripcion", null).isEmpty());
        assertFalse(FuncionalidadCatalog.codigos().contains("planes-suscripcion:consultar"));
    }

    @Test
    void mutacionesMapeanMantenimiento() {
        assertEquals(List.of("planes-suscripcion:guardar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/planes-suscripcion", null));
        assertEquals(List.of("planes-suscripcion:guardar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("PUT",
                        "/api/planes-suscripcion/22222222-2222-2222-2222-222222222221", null));
        assertEquals(List.of("planes-suscripcion:inactivar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("DELETE",
                        "/api/planes-suscripcion/22222222-2222-2222-2222-222222222221", null));
        assertEquals("Mantenimiento", FuncionalidadCatalog.buscar("planes-suscripcion:guardar").getCategoria());
        assertEquals("planes-suscripcion", FuncionalidadCatalog.buscar("planes-suscripcion:guardar").getOpcion());
        assertTrue(FuncionalidadCatalog.codigos().containsAll(Arrays.asList(
                "planes-suscripcion:guardar",
                "planes-suscripcion:editar",
                "planes-suscripcion:inactivar")));
    }

    @Test
    void rutasMapeanLaOpcion() {
        assertEquals("planes-suscripcion", MenuRolCatalog.opcionDeRuta("GET", "/api/planes-suscripcion"));
        assertEquals("planes-suscripcion", MenuRolCatalog.opcionDeRuta("POST", "/api/planes-suscripcion"));
        assertEquals("planes-suscripcion", MenuRolCatalog.opcionDeRuta("PUT",
                "/api/planes-suscripcion/22222222-2222-2222-2222-222222222221"));
        assertEquals("planes-suscripcion", MenuRolCatalog.opcionDeRuta("DELETE",
                "/api/planes-suscripcion/22222222-2222-2222-2222-222222222221"));
        assertNull(MenuRolCatalog.opcionDeRuta("GET", "/api/health"));
        assertFalse(MenuRolCatalog.opciones().contains("planes-suscripcion"));
    }
}
