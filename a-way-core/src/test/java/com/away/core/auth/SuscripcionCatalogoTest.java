package com.away.core.auth;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuscripcionCatalogoTest {

    @Test
    void rutasPublicasNoTienenFuncionalidadNiOpcion() {
        assertNull(MenuRolCatalog.opcionDeRuta("GET", "/api/auth/politica-clave"));
        assertNull(MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones/planes"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/iniciar"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/confirmar"));
        assertNull(MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/reenviar"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones/planes", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/suscripciones/iniciar", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/suscripciones/confirmar", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/suscripciones/reenviar", null).isEmpty());
    }

    @Test
    void consultaMasterQuedaFueraDeFuncionalidades() {
        assertEquals("validar-suscripciones", MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones"));
        assertEquals("validar-suscripciones", MenuRolCatalog.opcionDeRuta("GET",
                "/api/suscripciones/22222222-2222-2222-2222-222222222221/recibo"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones", null).isEmpty());
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET",
                "/api/suscripciones/22222222-2222-2222-2222-222222222221/recibo", null).isEmpty());
        assertFalse(FuncionalidadCatalog.codigos().contains("validar-suscripciones:consultar"));
    }

    @Test
    void validarYAmpliarMapeanProceso() {
        assertEquals(List.of("validar-suscripciones:validar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/validar", null));
        assertEquals(List.of("validar-suscripciones:ampliar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/ampliar", null));
        assertEquals("Proceso", FuncionalidadCatalog.buscar("validar-suscripciones:validar").getCategoria());
        assertEquals("Validar recibo", FuncionalidadCatalog.buscar("validar-suscripciones:validar").getEtiqueta());
        assertEquals("validar-suscripciones", FuncionalidadCatalog.buscar("validar-suscripciones:validar").getOpcion());
        assertEquals("Proceso", FuncionalidadCatalog.buscar("validar-suscripciones:ampliar").getCategoria());
        assertEquals("Ampliar vigencia", FuncionalidadCatalog.buscar("validar-suscripciones:ampliar").getEtiqueta());
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/22222222-2222-2222-2222-222222222221/validar"));
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/22222222-2222-2222-2222-222222222221/ampliar"));
        assertTrue(FuncionalidadCatalog.codigos().containsAll(Arrays.asList(
                "validar-suscripciones:validar",
                "validar-suscripciones:ampliar")));
    }

    @Test
    void opcionNoApareceEnNodos() {
        assertFalse(MenuRolCatalog.opciones().contains("validar-suscripciones"));
        assertNull(MenuRolCatalog.buscar("opcion:validar-suscripciones"));
    }
}
