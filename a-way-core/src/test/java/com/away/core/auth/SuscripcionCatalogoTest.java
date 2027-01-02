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
        assertFalse(FuncionalidadCatalog.codigos().contains("validar-suscripciones:consultar"));
    }

    @Test
    void validarYAmpliarMapeanProceso() {
        assertEquals(List.of("validar-suscripciones:validar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/validar", null));
        assertEquals(List.of("validar-suscripciones:rechazar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/rechazar", null));
        assertEquals(List.of("validar-suscripciones:validar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/pagos/66666666-6666-6666-6666-666666666661/validar",
                        null));
        assertEquals(List.of("validar-suscripciones:rechazar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/pagos/66666666-6666-6666-6666-666666666661/rechazar",
                        null));
        assertEquals("Proceso", FuncionalidadCatalog.buscar("validar-suscripciones:rechazar").getCategoria());
        assertEquals("Rechazar", FuncionalidadCatalog.buscar("validar-suscripciones:rechazar").getEtiqueta());
        assertEquals(List.of("validar-suscripciones:ampliar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/ampliar", null));
        assertEquals(List.of("validar-suscripciones:registrar-pago"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/pagos", null));
        assertEquals(List.of("pago-suscripcion:pagar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/suscripciones/mia/pagos", null));
        assertEquals("Proceso", FuncionalidadCatalog.buscar("validar-suscripciones:registrar-pago").getCategoria());
        assertEquals("Registrar pago", FuncionalidadCatalog.buscar("validar-suscripciones:registrar-pago").getEtiqueta());
        assertEquals("Proceso", FuncionalidadCatalog.buscar("validar-suscripciones:validar").getCategoria());
        assertEquals("Validado", FuncionalidadCatalog.buscar("validar-suscripciones:validar").getEtiqueta());
        assertEquals("validar-suscripciones", FuncionalidadCatalog.buscar("validar-suscripciones:validar").getOpcion());
        assertEquals("Proceso", FuncionalidadCatalog.buscar("validar-suscripciones:ampliar").getCategoria());
        assertEquals("Ampliar vigencia", FuncionalidadCatalog.buscar("validar-suscripciones:ampliar").getEtiqueta());
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/22222222-2222-2222-2222-222222222221/validar"));
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/22222222-2222-2222-2222-222222222221/ampliar"));
        assertEquals(List.of("validar-suscripciones:inactivar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/inactivar", null));
        assertEquals(List.of("validar-suscripciones:activar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/activar", null));
        assertEquals("Mantenimiento", FuncionalidadCatalog.buscar("validar-suscripciones:inactivar").getCategoria());
        assertEquals("Inactivar suscripción", FuncionalidadCatalog.buscar("validar-suscripciones:inactivar").getEtiqueta());
        assertEquals("Mantenimiento", FuncionalidadCatalog.buscar("validar-suscripciones:activar").getCategoria());
        assertEquals("Activar", FuncionalidadCatalog.buscar("validar-suscripciones:activar").getEtiqueta());
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/22222222-2222-2222-2222-222222222221/inactivar"));
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/22222222-2222-2222-2222-222222222221/activar"));
        assertTrue(FuncionalidadCatalog.codigos().containsAll(Arrays.asList(
                "validar-suscripciones:validar",
                "validar-suscripciones:rechazar",
                "validar-suscripciones:ampliar",
                "validar-suscripciones:registrar-pago",
                "validar-suscripciones:inactivar",
                "validar-suscripciones:activar")));
    }

    @Test
    void reciboYDetalleMapeanModal() {
        assertEquals(List.of("validar-suscripciones:recibo"),
                FuncionalidadCatalog.funcionalidadesDeRuta("GET",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/recibo", null));
        assertEquals(List.of("validar-suscripciones:recibo"),
                FuncionalidadCatalog.funcionalidadesDeRuta("GET",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221/pagos/66666666-6666-6666-6666-666666666661/recibo",
                        null));
        assertEquals(List.of("validar-suscripciones:detalle"),
                FuncionalidadCatalog.funcionalidadesDeRuta("GET",
                        "/api/suscripciones/22222222-2222-2222-2222-222222222221", null));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones/planes", null).isEmpty());
        assertEquals("Modal", FuncionalidadCatalog.buscar("validar-suscripciones:recibo").getCategoria());
        assertEquals("Ver recibo", FuncionalidadCatalog.buscar("validar-suscripciones:recibo").getEtiqueta());
        assertEquals("validar-suscripciones", FuncionalidadCatalog.buscar("validar-suscripciones:recibo").getOpcion());
        assertEquals("Modal", FuncionalidadCatalog.buscar("validar-suscripciones:detalle").getCategoria());
        assertEquals("Ver detalle", FuncionalidadCatalog.buscar("validar-suscripciones:detalle").getEtiqueta());
        assertEquals("validar-suscripciones", FuncionalidadCatalog.buscar("validar-suscripciones:detalle").getOpcion());
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones/22222222-2222-2222-2222-222222222221"));
        assertTrue(FuncionalidadCatalog.codigos().containsAll(Arrays.asList(
                "validar-suscripciones:recibo",
                "validar-suscripciones:detalle")));
    }

    @Test
    void opcionNoApareceEnNodos() {
        assertFalse(MenuRolCatalog.opciones().contains("validar-suscripciones"));
        assertNull(MenuRolCatalog.buscar("opcion:validar-suscripciones"));
    }

    @Test
    void nuevoPagoMapeaOpcionYFuncionalidad() {
        assertTrue(MenuRolCatalog.opciones().contains("pago-suscripcion"));
        assertEquals("menu:suscripcion", MenuRolCatalog.buscar("opcion:pago-suscripcion").getPadre());
        assertEquals("pago-suscripcion", MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones/mia"));
        assertEquals("pago-suscripcion", MenuRolCatalog.opcionDeRuta("POST", "/api/suscripciones/mia/pagos"));
        assertEquals("validar-suscripciones", MenuRolCatalog.opcionDeRuta("GET",
                "/api/suscripciones/22222222-2222-2222-2222-222222222221"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones/mia", null).isEmpty());
        assertEquals(List.of("pago-suscripcion:pagar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("POST", "/api/suscripciones/mia/pagos", null));
        assertEquals("Proceso", FuncionalidadCatalog.buscar("pago-suscripcion:pagar").getCategoria());
        assertEquals("Pagar", FuncionalidadCatalog.buscar("pago-suscripcion:pagar").getEtiqueta());
        assertEquals("pago-suscripcion", FuncionalidadCatalog.buscar("pago-suscripcion:pagar").getOpcion());
        assertEquals("pago-suscripcion", MenuRolCatalog.opcionDeRuta("PUT", "/api/suscripciones/mia/pagos/recibo"));
        assertEquals(List.of("pago-suscripcion:reemplazar"),
                FuncionalidadCatalog.funcionalidadesDeRuta("PUT", "/api/suscripciones/mia/pagos/recibo", null));
        assertEquals("Proceso", FuncionalidadCatalog.buscar("pago-suscripcion:reemplazar").getCategoria());
        assertEquals("Reemplazar recibo", FuncionalidadCatalog.buscar("pago-suscripcion:reemplazar").getEtiqueta());
        assertEquals("pago-suscripcion", FuncionalidadCatalog.buscar("pago-suscripcion:reemplazar").getOpcion());
    }

    @Test
    void pagosPendientesQuedanEnValidarSuscripciones() {
        assertEquals("validar-suscripciones",
                MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones/pagos-pendientes"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones/pagos-pendientes", null).isEmpty());
    }

    @Test
    void historialYReporteQuedanEnSuOpcion() {
        assertEquals("pago-suscripcion", MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones/mia/pagos"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones/mia/pagos", null).isEmpty());
        assertEquals("reporte-pagos", MenuRolCatalog.opcionDeRuta("GET", "/api/suscripciones/reporte-pagos"));
        assertTrue(FuncionalidadCatalog.funcionalidadesDeRuta("GET", "/api/suscripciones/reporte-pagos", null).isEmpty());
        assertFalse(MenuRolCatalog.opciones().contains("reporte-pagos"));
        assertNull(MenuRolCatalog.buscar("opcion:reporte-pagos"));
        assertFalse(FuncionalidadCatalog.codigos().contains("reporte-pagos:consultar"));
    }
}
