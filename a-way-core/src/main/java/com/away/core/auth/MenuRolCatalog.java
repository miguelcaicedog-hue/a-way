package com.away.core.auth;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class MenuRolCatalog {

    public static final class Nodo {
        private final String codigo;
        private final String tipo;
        private final String padre;

        public Nodo(String codigo, String tipo, String padre) {
            this.codigo = codigo;
            this.tipo = tipo;
            this.padre = padre;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getTipo() {
            return tipo;
        }

        public String getPadre() {
            return padre;
        }
    }

    private static final List<Nodo> NODOS = Collections.unmodifiableList(Arrays.asList(
            nodo("menu:inicio", "MENU", null),
            nodo("opcion:inicio", "OPCION", "menu:inicio"),
            nodo("menu:competencia", "MENU", null),
            nodo("opcion:ligas", "OPCION", "menu:competencia"),
            nodo("opcion:ediciones", "OPCION", "menu:competencia"),
            nodo("opcion:categorias", "OPCION", "menu:competencia"),
            nodo("menu:inscripcion", "MENU", null),
            nodo("opcion:inscripciones", "OPCION", "menu:inscripcion"),
            nodo("opcion:refuerzos", "OPCION", "menu:inscripcion"),
            nodo("menu:club", "MENU", null),
            nodo("opcion:equipos", "OPCION", "menu:club"),
            nodo("opcion:jugadores", "OPCION", "menu:club"),
            nodo("menu:fixture", "MENU", null),
            nodo("opcion:grupos", "OPCION", "menu:fixture"),
            nodo("opcion:fases", "OPCION", "menu:fixture"),
            nodo("opcion:clasificacion", "OPCION", "menu:fixture"),
            nodo("opcion:calendario", "OPCION", "menu:fixture"),
            nodo("opcion:horarios", "OPCION", "menu:fixture"),
            nodo("menu:jornada", "MENU", null),
            nodo("opcion:resultados", "OPCION", "menu:jornada"),
            nodo("opcion:goles", "OPCION", "menu:jornada"),
            nodo("opcion:tabla", "OPCION", "menu:jornada"),
            nodo("opcion:suspensiones-jugador", "OPCION", "menu:jornada"),
            nodo("opcion:sanciones-equipo", "OPCION", "menu:jornada"),
            nodo("menu:administracion", "MENU", null),
            nodo("menu:general", "MENU", "menu:administracion"),
            nodo("opcion:canchas", "OPCION", "menu:general"),
            nodo("opcion:arbitros", "OPCION", "menu:general"),
            nodo("menu:disciplina", "MENU", "menu:administracion"),
            nodo("opcion:sanciones-jugador", "OPCION", "menu:disciplina"),
            nodo("opcion:catalogo-tarjetas", "OPCION", "menu:disciplina"),
            nodo("opcion:suspensiones", "OPCION", "menu:disciplina"),
            nodo("menu:criterio-desempate", "MENU", "menu:administracion"),
            nodo("opcion:desempate-goleadores", "OPCION", "menu:criterio-desempate"),
            nodo("opcion:desempate-equipos", "OPCION", "menu:criterio-desempate"),
            nodo("menu:publicaciones", "MENU", "menu:administracion"),
            nodo("opcion:publicaciones", "OPCION", "menu:publicaciones"),
            nodo("opcion:tiktok-videos", "OPCION", "menu:publicaciones"),
            nodo("menu:seguridad", "MENU", null),
            nodo("opcion:usuarios-liga", "OPCION", "menu:seguridad"),
            nodo("opcion:segundo-factor", "OPCION", "menu:seguridad"),
            nodo("opcion:cambio-clave", "OPCION", "menu:seguridad"),
            nodo("menu:suscripcion", "MENU", null),
            nodo("opcion:pago-suscripcion", "OPCION", "menu:suscripcion")
    ));

    private MenuRolCatalog() {
    }

    public static List<Nodo> nodos() {
        return NODOS;
    }

    public static List<String> opciones() {
        List<String> ids = new ArrayList<String>();
        for (Nodo nodo : NODOS) {
            if ("OPCION".equals(nodo.tipo)) {
                ids.add(nodo.codigo.substring("opcion:".length()));
            }
        }
        return ids;
    }

    public static Nodo buscar(String codigo) {
        for (Nodo nodo : NODOS) {
            if (nodo.codigo.equals(codigo)) {
                return nodo;
            }
        }
        return null;
    }

    public static boolean ancestrosHabilitados(String codigo, java.util.function.Predicate<String> habilitado) {
        Nodo nodo = buscar(codigo);
        while (nodo != null && nodo.padre != null) {
            if (!habilitado.test(nodo.padre)) {
                return false;
            }
            nodo = buscar(nodo.padre);
        }
        return true;
    }

    public static String opcionDeRuta(String method, String path) {
        if (path == null || "OPTIONS".equalsIgnoreCase(method)) {
            return null;
        }
        if (path.equals("/api/health")
                || path.equals("/api/version")
                || path.equals("/api/auth/login")
                || path.equals("/api/auth/identificar")
                || path.equals("/api/auth/invitacion")
                || path.equals("/api/auth/invitacion/completar")
                || path.equals("/api/auth/olvide-clave")
                || path.equals("/api/auth/politica-clave")
                || path.equals("/api/auth/logout")
                || path.equals("/api/auth/me")
                || path.equals("/api/auth/foto")
                || path.startsWith("/api/menu-roles")
                || path.startsWith("/api/funcionalidades-roles")
                || path.startsWith("/api/funcionalidades-segundo-factor")
                || path.equals("/api/tiktok/oauth/callback")
                || path.equals("/api/suscripciones/planes")
                || path.equals("/api/suscripciones/iniciar")
                || path.equals("/api/suscripciones/confirmar")
                || path.equals("/api/suscripciones/reenviar")) {
            return null;
        }
        if (path.equals("/api/suscripciones/mia") || path.startsWith("/api/suscripciones/mia/")) {
            return "pago-suscripcion";
        }
        if (path.equals("/api/suscripciones/reporte-pagos")) {
            return "reporte-pagos";
        }
        if (path.equals("/api/suscripciones") || path.startsWith("/api/suscripciones/")) {
            return "validar-suscripciones";
        }
        if (path.equals("/api/auth/cambiar-clave")) {
            return "cambio-clave";
        }
        if ("POST".equalsIgnoreCase(method) && (path.equals("/api/auth/segundo-factor/iniciar")
                || path.equals("/api/auth/segundo-factor/confirmar")
                || path.equals("/api/auth/segundo-factor/desactivar")
                || path.equals("/api/auth/segundo-factor/codigos-respaldo"))) {
            return "segundo-factor";
        }
        if ("POST".equalsIgnoreCase(method) && path.equals("/api/auth/segundo-factor/autorizar")) {
            return null;
        }
        if (path.startsWith("/api/reportes/horarios")) {
            return "horarios";
        }
        if (path.startsWith("/api/reportes/goleadores")) {
            return "goles";
        }
        if (path.startsWith("/api/reportes/jugadores-por-equipo")) {
            return "jugadores";
        }
        if (path.startsWith("/api/reportes/tarjetas-suspensiones")
                || path.startsWith("/api/reportes/cobros")
                || path.startsWith("/api/reportes/pago-arbitros")) {
            return "resultados";
        }
        if (path.startsWith("/api/inscripciones")) {
            return "inscripciones";
        }
        if (path.startsWith("/api/refuerzos")) {
            return "refuerzos";
        }
        if (path.startsWith("/api/grupos")) {
            return "grupos";
        }
        if (path.startsWith("/api/fases")) {
            return "fases";
        }
        if (path.startsWith("/api/clasificacion")) {
            return "clasificacion";
        }
        if (path.startsWith("/api/calendario")) {
            return "calendario";
        }
        if (path.startsWith("/api/horarios")) {
            return "horarios";
        }
        if (path.startsWith("/api/resultados")) {
            return "resultados";
        }
        if (path.startsWith("/api/goleadores")) {
            return "goles";
        }
        if (path.startsWith("/api/tabla")) {
            return "tabla";
        }
        if (path.startsWith("/api/arbitros")) {
            return "arbitros";
        }
        if (path.startsWith("/api/usuarios-liga")) {
            return "usuarios-liga";
        }
        if (path.startsWith("/api/planes-suscripcion")) {
            return "planes-suscripcion";
        }
        if (path.startsWith("/api/canchas")) {
            return "canchas";
        }
        if (path.startsWith("/api/tarjetas")) {
            return "catalogo-tarjetas";
        }
        if (path.startsWith("/api/sanciones-jugador")) {
            return "sanciones-jugador";
        }
        if (path.startsWith("/api/suspensiones-jugador")) {
            return "suspensiones-jugador";
        }
        if (path.startsWith("/api/sanciones-equipo")) {
            return "sanciones-equipo";
        }
        if (path.startsWith("/api/suspensiones")) {
            return "suspensiones";
        }
        if (path.startsWith("/api/criterios-desempate-goleador")) {
            return "desempate-goleadores";
        }
        if (path.startsWith("/api/criterios-desempate-equipo")) {
            return "desempate-equipos";
        }
        if (path.startsWith("/api/formatos-publicacion")) {
            return "publicaciones";
        }
        if (path.startsWith("/api/tiktok/oauth")) {
            return "ligas";
        }
        if (path.startsWith("/api/tiktok")) {
            return "tiktok-videos";
        }
        if (catalogoLibre(method, path)) {
            return null;
        }
        if (path.startsWith("/api/leagues")) {
            return "ligas";
        }
        if (path.startsWith("/api/editions")) {
            return "ediciones";
        }
        if (path.startsWith("/api/categories")) {
            return "categorias";
        }
        if (path.startsWith("/api/teams")) {
            return "equipos";
        }
        if (path.startsWith("/api/team-entries") || path.startsWith("/api/players")) {
            return "jugadores";
        }
        return null;
    }

    private static boolean catalogoLibre(String method, String path) {
        if (!"GET".equalsIgnoreCase(method)) {
            return false;
        }
        return path.equals("/api/leagues")
                || path.matches("/api/leagues/[^/]+/logo")
                || path.equals("/api/editions")
                || path.equals("/api/categories")
                || path.equals("/api/teams")
                || path.matches("/api/teams/[^/]+/logo")
                || path.equals("/api/players")
                || path.equals("/api/players/lookup")
                || path.matches("/api/players/[^/]+/photo");
    }

    private static Nodo nodo(String codigo, String tipo, String padre) {
        return new Nodo(codigo, tipo, padre);
    }
}
