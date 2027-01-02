package com.away.core.auth;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class FuncionalidadCatalog {

    public static final class Item {
        private final String codigo;
        private final String opcion;
        private final String categoria;
        private final String etiqueta;

        public Item(String codigo, String opcion, String categoria, String etiqueta) {
            this.codigo = codigo;
            this.opcion = opcion;
            this.categoria = categoria;
            this.etiqueta = etiqueta;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getOpcion() {
            return opcion;
        }

        public String getCategoria() {
            return categoria;
        }

        public String getEtiqueta() {
            return etiqueta;
        }
    }

    private static final List<Item> ITEMS;

    static {
        List<Item> items = new ArrayList<Item>();
        mantenimiento(items, "planes-suscripcion", "Guardar", "Editar", "Inactivar");
        items.add(item("validar-suscripciones:recibo", "validar-suscripciones", "Modal", "Ver recibo"));
        items.add(item("validar-suscripciones:detalle", "validar-suscripciones", "Modal", "Ver detalle"));
        items.add(item("validar-suscripciones:validar", "validar-suscripciones", "Proceso", "Validado"));
        items.add(item("validar-suscripciones:rechazar", "validar-suscripciones", "Proceso", "Rechazar"));
        items.add(item("validar-suscripciones:ampliar", "validar-suscripciones", "Proceso", "Ampliar vigencia"));
        items.add(item("validar-suscripciones:registrar-pago", "validar-suscripciones", "Proceso", "Registrar pago"));
        items.add(item("validar-suscripciones:inactivar", "validar-suscripciones", "Mantenimiento", "Inactivar suscripción"));
        items.add(item("validar-suscripciones:activar", "validar-suscripciones", "Mantenimiento", "Activar"));
        items.add(item("pago-suscripcion:pagar", "pago-suscripcion", "Proceso", "Pagar"));
        items.add(item("pago-suscripcion:reemplazar", "pago-suscripcion", "Proceso", "Reemplazar recibo"));
        items.add(item("usuarios-liga:guardar", "usuarios-liga", "Mantenimiento", "Guardar"));
        items.add(item("usuarios-liga:reenviar", "usuarios-liga", "Proceso", "Reenviar token"));
        items.add(item("usuarios-liga:eliminar", "usuarios-liga", "Mantenimiento", "Eliminar invitación"));
        mantenimiento(items, "ligas", "Guardar", "Editar", "Inactivar");
        items.add(item("ligas:tiktok-conectar", "ligas", "TikTok", "Conectar/Cambiar cuenta"));
        items.add(item("ligas:tiktok-desconectar", "ligas", "TikTok", "Desconectar"));
        mantenimiento(items, "ediciones", "Guardar", "Editar", "Inactivar");
        mantenimiento(items, "categorias", "Guardar", "Editar", "Inactivar");
        cargaInscripcion(items, "inscripciones");
        cargaInscripcion(items, "refuerzos");
        mantenimiento(items, "equipos", "Guardar", "Editar", "Inactivar");
        items.add(item("jugadores:inscribir", "jugadores", "Mantenimiento", "Inscribir"));
        items.add(item("jugadores:guardar", "jugadores", "Mantenimiento", "Guardar"));
        items.add(item("jugadores:editar", "jugadores", "Mantenimiento", "Editar"));
        items.add(item("jugadores:inactivar", "jugadores", "Mantenimiento", "Inactivar"));
        items.add(item("jugadores:girar", "jugadores", "Mantenimiento", "Girar"));
        items.add(item("jugadores:reporte-pdf", "jugadores", "Reportes", "JUGADORES POR EQUIPO"));
        items.add(item("grupos:crear", "grupos", "Proceso", "Crear grupos"));
        items.add(item("grupos:agregar", "grupos", "Proceso", "Agregar grupo"));
        items.add(item("grupos:asignar", "grupos", "Proceso", "Asignar equipos"));
        items.add(item("grupos:inactivar", "grupos", "Mantenimiento", "Inactivar"));
        items.add(item("fases:crear", "fases", "Proceso", "Crear fases"));
        items.add(item("fases:inactivar", "fases", "Proceso", "Inactivar fases"));
        items.add(item("clasificacion:descargar-cuadro", "clasificacion", "Reportes", "DESCARGAR CUADRO"));
        items.add(item("calendario:pdf", "calendario", "Reportes", "Descargar PDF"));
        items.add(item("calendario:generar", "calendario", "Proceso", "Generar calendario"));
        items.add(item("calendario:cargar", "calendario", "Proceso", "Cargar calendario predefinido"));
        items.add(item("calendario:inactivar", "calendario", "Proceso", "Inactivar calendario"));
        items.add(item("horarios:descargar-imagen", "horarios", "Reportes", "Descargar imagen"));
        items.add(item("horarios:pdf-hora", "horarios", "Reportes", "Descargar PDF ordenado por hora"));
        items.add(item("horarios:pdf-jornada", "horarios", "Reportes", "Descargar PDF ordenado por jornada"));
        items.add(item("horarios:asignar-dia", "horarios", "Asignación", "Asignar horarios del día"));
        items.add(item("horarios:eliminar-partidos", "horarios", "Asignación", "ELIMINAR PARTIDOS"));
        items.add(item("horarios:quitar", "horarios", "Asignación", "Quitar"));
        items.add(item("horarios:guardar", "horarios", "Asignación", "Guardar"));
        items.add(item("resultados:descargar-imagen", "resultados", "Reportes", "DESCARGAR RESULTADOS"));
        items.add(item("resultados:amonestados", "resultados", "Reportes", "AMONESTADOS Y SUSPENDIDOS"));
        items.add(item("resultados:cobros-vista", "resultados", "Reportes", "COBROS vista previa"));
        items.add(item("resultados:cobros-pdf", "resultados", "Reportes", "COBROS PDF"));
        items.add(item("resultados:pago-vista", "resultados", "Reportes", "PAGO ÁRBITROS vista previa"));
        items.add(item("resultados:pago-pdf", "resultados", "Reportes", "PAGO ÁRBITROS PDF"));
        items.add(item("resultados:guardar-marcador", "resultados", "Jornada", "Guardar marcador"));
        items.add(item("resultados:detalle", "resultados", "Modal", "Detalle del partido"));
        items.add(item("resultados:grabar-detalle", "resultados", "Modal", "Grabar detalle"));
        items.add(item("resultados:cobro", "resultados", "Modal", "Cobro del partido"));
        items.add(item("resultados:grabar-cobro", "resultados", "Modal", "Grabar cobro"));
        items.add(item("resultados:penales", "resultados", "Modal", "Resultado por penales"));
        items.add(item("resultados:grabar-penales", "resultados", "Modal", "Grabar penales"));
        items.add(item("resultados:cerrar-jornada", "resultados", "Jornada", "Cerrar jornada"));
        items.add(item("resultados:abrir-jornada", "resultados", "Jornada", "Abrir jornada"));
        items.add(item("goles:descargar-imagen", "goles", "Reportes", "Descargar imagen"));
        items.add(item("goles:pdf-resumen", "goles", "Reportes", "Descargar resumen"));
        items.add(item("goles:pdf-detalle", "goles", "Reportes", "Descargar detalle"));
        items.add(item("suspensiones-jugador:agregar", "suspensiones-jugador", "Modal", "Agregar"));
        items.add(item("suspensiones-jugador:quitar", "suspensiones-jugador", "Modal", "Quitar"));
        items.add(item("sanciones-equipo:agregar", "sanciones-equipo", "Modal", "Agregar"));
        items.add(item("sanciones-equipo:quitar", "sanciones-equipo", "Modal", "Quitar"));
        mantenimiento(items, "canchas", "Guardar", "Editar", "Inactivar");
        mantenimiento(items, "arbitros", "Guardar", "Editar", "Inactivar");
        mantenimiento(items, "sanciones-jugador", "Guardar", "Editar", "Inactivar");
        mantenimiento(items, "catalogo-tarjetas", "Guardar", "Editar", "Inactivar");
        items.add(item("suspensiones:guardar", "suspensiones", "Mantenimiento", "Guardar"));
        items.add(item("desempate-goleadores:subir", "desempate-goleadores", "Orden", "Subir"));
        items.add(item("desempate-goleadores:bajar", "desempate-goleadores", "Orden", "Bajar"));
        items.add(item("desempate-equipos:subir", "desempate-equipos", "Orden", "Subir"));
        items.add(item("desempate-equipos:bajar", "desempate-equipos", "Orden", "Bajar"));
        items.add(item("publicaciones:guardar", "publicaciones", "Mantenimiento", "Guardar formato"));
        items.add(item("publicaciones:png", "publicaciones", "Reportes", "Descargar PNG"));
        items.add(item("tiktok-videos:iniciar-sesion", "tiktok-videos", "TikTok", "Iniciar sesión"));
        items.add(item("tiktok-videos:cambiar-cuenta", "tiktok-videos", "TikTok", "Cambiar cuenta"));
        items.add(item("tiktok-videos:crear-carga", "tiktok-videos", "Carga", "Crear nueva carga"));
        items.add(item("tiktok-videos:guardar-carga", "tiktok-videos", "Carga", "Guardar carga"));
        items.add(item("tiktok-videos:eliminar-carga", "tiktok-videos", "Carga", "Eliminar carga"));
        items.add(item("tiktok-videos:actualizar-estados", "tiktok-videos", "Proceso", "Actualizar estados"));
        items.add(item("tiktok-videos:escanear", "tiktok-videos", "Proceso", "Escanear"));
        items.add(item("tiktok-videos:enviar", "tiktok-videos", "Proceso", "Enviar a borradores"));
        items.add(item("tiktok-videos:marcar-publicado", "tiktok-videos", "Proceso", "Marcar publicado"));
        items.add(item("tiktok-videos:pausar", "tiktok-videos", "Proceso", "Pausar"));
        items.add(item("tiktok-videos:reanudar", "tiktok-videos", "Proceso", "Reanudar"));
        items.add(item("tiktok-videos:cancelar-envio", "tiktok-videos", "Proceso", "Cancelar envío"));
        items.add(item("tiktok-videos:eliminar-video", "tiktok-videos", "Mantenimiento", "Eliminar video"));
        items.add(item("segundo-factor:activar", "segundo-factor", "Mantenimiento", "Activar"));
        items.add(item("segundo-factor:confirmar", "segundo-factor", "Mantenimiento", "Confirmar"));
        items.add(item("segundo-factor:desactivar", "segundo-factor", "Mantenimiento", "Desactivar"));
        items.add(item("segundo-factor:regenerar-codigos", "segundo-factor", "Mantenimiento", "Regenerar códigos"));
        items.add(item("cambio-clave:guardar", "cambio-clave", "Mantenimiento", "Guardar"));
        items.add(item("inicio:cambiar-foto", "inicio", "Cabecera", "Cambiar foto"));
        ITEMS = Collections.unmodifiableList(items);
    }

    private FuncionalidadCatalog() {
    }

    public static List<Item> items() {
        return ITEMS;
    }

    public static List<String> codigos() {
        List<String> ids = new ArrayList<String>();
        for (Item item : ITEMS) {
            ids.add(item.codigo);
        }
        return ids;
    }

    public static Item buscar(String codigo) {
        for (Item item : ITEMS) {
            if (item.codigo.equals(codigo)) {
                return item;
            }
        }
        return null;
    }

    public static List<String> funcionalidadesDeRuta(String method, String path, String orden) {
        if (path == null || "OPTIONS".equalsIgnoreCase(method)) {
            return Collections.emptyList();
        }
        if ("GET".equalsIgnoreCase(method) && !esDescarga(path) && !path.equals("/api/tiktok/oauth/url")) {
            return Collections.emptyList();
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/foto")) {
            return uno("inicio:cambiar-foto");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/cambiar-clave")) {
            return uno("cambio-clave:guardar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/segundo-factor/iniciar")) {
            return uno("segundo-factor:activar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/segundo-factor/confirmar")) {
            return uno("segundo-factor:confirmar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/segundo-factor/desactivar")) {
            return uno("segundo-factor:desactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/segundo-factor/codigos-respaldo")) {
            return uno("segundo-factor:regenerar-codigos");
        }
        if (path.equals("/api/tiktok/oauth/url")) {
            return Arrays.asList("ligas:tiktok-conectar", "tiktok-videos:iniciar-sesion", "tiktok-videos:cambiar-cuenta");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.equals("/api/tiktok/oauth")) {
            return uno("ligas:tiktok-desconectar");
        }
        if (path.startsWith("/api/reportes/horarios")) {
            if ("HORA".equalsIgnoreCase(orden)) {
                return uno("horarios:pdf-hora");
            }
            return uno("horarios:pdf-jornada");
        }
        if (path.startsWith("/api/reportes/goleadores/detalle")) {
            return uno("goles:pdf-detalle");
        }
        if (path.startsWith("/api/reportes/goleadores")) {
            return uno("goles:pdf-resumen");
        }
        if (path.startsWith("/api/reportes/jugadores-por-equipo")) {
            return uno("jugadores:reporte-pdf");
        }
        if (path.startsWith("/api/reportes/calendario")) {
            return uno("calendario:pdf");
        }
        if (path.startsWith("/api/reportes/tarjetas-suspensiones")) {
            return uno("resultados:amonestados");
        }
        if (path.startsWith("/api/reportes/cobros/vista")) {
            return uno("resultados:cobros-vista");
        }
        if (path.startsWith("/api/reportes/cobros")) {
            return uno("resultados:cobros-pdf");
        }
        if (path.startsWith("/api/reportes/pago-arbitros/vista")) {
            return uno("resultados:pago-vista");
        }
        if (path.startsWith("/api/reportes/pago-arbitros")) {
            return uno("resultados:pago-pdf");
        }
        if (path.startsWith("/api/inscripciones")) {
            return inscripcionDeRuta("inscripciones", method, path);
        }
        if (path.startsWith("/api/refuerzos")) {
            return inscripcionDeRuta("refuerzos", method, path);
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/leagues")) {
            return uno("ligas:guardar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/leagues/[^/]+")) {
            return uno("ligas:guardar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/leagues/[^/]+")) {
            return uno("ligas:inactivar");
        }
        if (crud(method, path, "/api/editions")) {
            return crudCodigos("ediciones", method);
        }
        if (crud(method, path, "/api/categories")) {
            return crudCodigos("categorias", method);
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/teams")) {
            return uno("equipos:guardar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/teams/[^/]+")) {
            return uno("equipos:guardar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/teams/[^/]+")) {
            return uno("equipos:inactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/team-entries")) {
            return uno("jugadores:inscribir");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/players")) {
            return uno("jugadores:guardar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/players/[^/]+")) {
            return uno("jugadores:guardar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/players/[^/]+")) {
            return uno("jugadores:inactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/grupos/generar")) {
            return uno("grupos:crear");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/grupos")) {
            return uno("grupos:agregar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/grupos/asignar")) {
            return uno("grupos:asignar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/grupos/[^/]+")) {
            return uno("grupos:inactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/fases/generar")) {
            return uno("fases:crear");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.equals("/api/fases")) {
            return uno("fases:inactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/calendario/generar")) {
            return uno("calendario:generar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/calendario/cargar")) {
            return uno("calendario:cargar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.equals("/api/calendario")) {
            return uno("calendario:inactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/horarios/dia")) {
            return uno("horarios:asignar-dia");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/horarios/cancha")) {
            return uno("horarios:eliminar-partidos");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/horarios/partido/[^/]+")) {
            return Arrays.asList("horarios:guardar", "horarios:quitar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/resultados/jornada/cerrar")) {
            return uno("resultados:cerrar-jornada");
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/resultados/jornada/abrir")) {
            return uno("resultados:abrir-jornada");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+")) {
            return uno("resultados:guardar-marcador");
        }
        if ("GET".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+/detalle")) {
            return uno("resultados:detalle");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+/detalle")) {
            return uno("resultados:grabar-detalle");
        }
        if ("GET".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+/cobro")) {
            return uno("resultados:cobro");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+/cobro")) {
            return uno("resultados:grabar-cobro");
        }
        if ("GET".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+/penales")) {
            return uno("resultados:penales");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/resultados/partido/[^/]+/penales")) {
            return uno("resultados:grabar-penales");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/suspensiones-jugador")) {
            return uno("suspensiones-jugador:agregar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/suspensiones-jugador/[^/]+")) {
            return uno("suspensiones-jugador:quitar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/sanciones-equipo")) {
            return uno("sanciones-equipo:agregar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/sanciones-equipo/[^/]+")) {
            return uno("sanciones-equipo:quitar");
        }
        if (crud(method, path, "/api/planes-suscripcion")) {
            return crudCodigos("planes-suscripcion", method);
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/suscripciones/mia/pagos")) {
            return uno("pago-suscripcion:pagar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/usuarios-liga")) {
            return uno("usuarios-liga:guardar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/usuarios-liga/[^/]+/reenviar")) {
            return uno("usuarios-liga:reenviar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/usuarios-liga/[^/]+/eliminar")) {
            return uno("usuarios-liga:eliminar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/suscripciones/mia/pagos/recibo")) {
            return uno("pago-suscripcion:reemplazar");
        }
        if ("GET".equalsIgnoreCase(method) && (path.matches("/api/suscripciones/[^/]+/recibo")
                || path.matches("/api/suscripciones/[^/]+/pagos/[^/]+/recibo"))) {
            return uno("validar-suscripciones:recibo");
        }
        if ("GET".equalsIgnoreCase(method) && path.matches("/api/suscripciones/[^/]+")
                && !path.equals("/api/suscripciones/planes")
                && !path.equals("/api/suscripciones/mia")
                && !path.equals("/api/suscripciones/pagos-pendientes")
                && !path.equals("/api/suscripciones/reporte-pagos")) {
            return uno("validar-suscripciones:detalle");
        }
        if ("POST".equalsIgnoreCase(method) && (path.matches("/api/suscripciones/[^/]+/validar")
                || path.matches("/api/suscripciones/[^/]+/pagos/[^/]+/validar"))) {
            return uno("validar-suscripciones:validar");
        }
        if ("POST".equalsIgnoreCase(method) && (path.matches("/api/suscripciones/[^/]+/rechazar")
                || path.matches("/api/suscripciones/[^/]+/pagos/[^/]+/rechazar"))) {
            return uno("validar-suscripciones:rechazar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/suscripciones/[^/]+/ampliar")) {
            return uno("validar-suscripciones:ampliar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/suscripciones/[^/]+/pagos")
                && !path.equals("/api/suscripciones/mia/pagos")) {
            return uno("validar-suscripciones:registrar-pago");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/suscripciones/[^/]+/inactivar")) {
            return uno("validar-suscripciones:inactivar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/suscripciones/[^/]+/activar")) {
            return uno("validar-suscripciones:activar");
        }
        if (crud(method, path, "/api/canchas")) {
            return crudCodigos("canchas", method);
        }
        if (crud(method, path, "/api/arbitros")) {
            return crudCodigos("arbitros", method);
        }
        if (crud(method, path, "/api/sanciones-jugador")) {
            return crudCodigos("sanciones-jugador", method);
        }
        if (crud(method, path, "/api/tarjetas")) {
            return crudCodigos("catalogo-tarjetas", method);
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/suspensiones")) {
            return uno("suspensiones:guardar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/criterios-desempate-goleador")) {
            return Arrays.asList("desempate-goleadores:subir", "desempate-goleadores:bajar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/criterios-desempate-equipo")) {
            return Arrays.asList("desempate-equipos:subir", "desempate-equipos:bajar");
        }
        if ("PUT".equalsIgnoreCase(method) && path.equals("/api/formatos-publicacion")) {
            return uno("publicaciones:guardar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/tiktok/cargas")) {
            return Arrays.asList("tiktok-videos:crear-carga", "tiktok-videos:guardar-carga");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+")) {
            return uno("tiktok-videos:guardar-carga");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+")) {
            return uno("tiktok-videos:eliminar-carga");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+/sincronizar-estados")) {
            return uno("tiktok-videos:actualizar-estados");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+/envio-auto/iniciar")) {
            return uno("tiktok-videos:enviar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+/envio-auto/pausar")) {
            return uno("tiktok-videos:pausar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+/envio-auto/reanudar")) {
            return uno("tiktok-videos:reanudar");
        }
        if ("POST".equalsIgnoreCase(method) && path.matches("/api/tiktok/cargas/[^/]+/envio-auto/cancelar")) {
            return uno("tiktok-videos:cancelar-envio");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/tiktok/videos/escanear")) {
            return uno("tiktok-videos:escanear");
        }
        if ("POST".equalsIgnoreCase(method) && (path.equals("/api/tiktok/videos/enviar") || path.matches("/api/tiktok/videos/[^/]+/enviar"))) {
            return uno("tiktok-videos:enviar");
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/tiktok/videos/marcar-publicado")) {
            return uno("tiktok-videos:marcar-publicado");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/tiktok/videos/[^/]+")) {
            return uno("tiktok-videos:eliminar-video");
        }
        return Collections.emptyList();
    }

    private static boolean esDescarga(String path) {
        return path.startsWith("/api/reportes/")
                || path.matches("/api/resultados/partido/[^/]+/detalle")
                || path.matches("/api/resultados/partido/[^/]+/cobro")
                || path.matches("/api/resultados/partido/[^/]+/penales")
                || path.matches("/api/suscripciones/[^/]+/recibo")
                || path.matches("/api/suscripciones/[^/]+/pagos/[^/]+/recibo")
                || (path.matches("/api/suscripciones/[^/]+")
                && !path.equals("/api/suscripciones/planes")
                && !path.equals("/api/suscripciones/mia")
                && !path.equals("/api/suscripciones/pagos-pendientes"));
    }

    private static List<String> inscripcionDeRuta(String opcion, String method, String path) {
        if ("POST".equalsIgnoreCase(method) && (path.equals("/api/" + opcion))) {
            return uno(opcion + ":cargar");
        }
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/api/" + opcion + "/[^/]+")) {
            return uno(opcion + ":inactivar-archivo");
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches("/api/" + opcion + "/jugadores/[^/]+")) {
            return uno(opcion + ":guardar-jugador");
        }
        if ("POST".equalsIgnoreCase(method) && (path.matches("/api/" + opcion + "/[^/]+/procesar")
                || path.matches("/api/" + opcion + "/equipos/[^/]+/procesar")
                || path.matches("/api/" + opcion + "/[^/]+/acceso-fotos"))) {
            return Arrays.asList(opcion + ":procesar", opcion + ":procesar-forzado");
        }
        return Collections.emptyList();
    }

    private static boolean crud(String method, String path, String base) {
        if ("POST".equalsIgnoreCase(method) && path.equals(base)) {
            return true;
        }
        if ("PUT".equalsIgnoreCase(method) && path.matches(base + "/[^/]+")) {
            return true;
        }
        return "DELETE".equalsIgnoreCase(method) && path.matches(base + "/[^/]+");
    }

    private static List<String> crudCodigos(String opcion, String method) {
        if ("DELETE".equalsIgnoreCase(method)) {
            return uno(opcion + ":inactivar");
        }
        return uno(opcion + ":guardar");
    }

    private static void mantenimiento(List<Item> items, String opcion, String guardar, String editar, String inactivar) {
        items.add(item(opcion + ":guardar", opcion, "Mantenimiento", guardar));
        items.add(item(opcion + ":editar", opcion, "Mantenimiento", editar));
        items.add(item(opcion + ":inactivar", opcion, "Mantenimiento", inactivar));
    }

    private static void cargaInscripcion(List<Item> items, String opcion) {
        items.add(item(opcion + ":cargar", opcion, "Carga", "Cargar archivo"));
        items.add(item(opcion + ":inactivar-archivo", opcion, "Carga", "Inactivar archivo"));
        items.add(item(opcion + ":procesar", opcion, "Proceso", "Procesar"));
        items.add(item(opcion + ":procesar-forzado", opcion, "Proceso", "Procesar de todas formas"));
        items.add(item(opcion + ":editar-jugador", opcion, "Modal", "Editar jugador"));
        items.add(item(opcion + ":guardar-jugador", opcion, "Modal", "Guardar jugador"));
    }

    private static Item item(String codigo, String opcion, String categoria, String etiqueta) {
        return new Item(codigo, opcion, categoria, etiqueta);
    }

    private static List<String> uno(String codigo) {
        return Collections.singletonList(codigo);
    }
}
