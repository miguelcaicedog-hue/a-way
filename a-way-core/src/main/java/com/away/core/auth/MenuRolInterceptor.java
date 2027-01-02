package com.away.core.auth;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.security.Principal;
import java.util.UUID;

@Component
public class MenuRolInterceptor implements HandlerInterceptor {

    private final MenuRolService menus;
    private final FuncionalidadRolService funcionalidades;
    private final FuncionalidadSegundoFactorService segundoFactorFuncionalidades;
    private final AppUserRepository users;
    private final OlvideClaveService olvideClave;

    public MenuRolInterceptor(MenuRolService menus,
                              FuncionalidadRolService funcionalidades,
                              FuncionalidadSegundoFactorService segundoFactorFuncionalidades,
                              AppUserRepository users,
                              OlvideClaveService olvideClave) {
        this.menus = menus;
        this.funcionalidades = funcionalidades;
        this.segundoFactorFuncionalidades = segundoFactorFuncionalidades;
        this.users = users;
        this.olvideClave = olvideClave;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = ruta(request);
        String opcion = MenuRolCatalog.opcionDeRuta(request.getMethod(), path);
        Principal principal = request.getUserPrincipal();
        if (principal == null) {
            return true;
        }
        AppUser user = users.findWithMembershipsByUsername(principal.getName()).orElse(null);
        boolean ingresoTemporal = OlvideClaveService.ingresoConClaveTemporal(request);
        if (ingresoTemporal && olvideClave.claveTemporalVencida(user)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\":\"La clave temporal venció\"}");
            return false;
        }
        if (ingresoTemporal && !rutaClaveTemporal(path)) {
            prohibido(response, "Debes cambiar la clave temporal");
            return false;
        }
        if (ingresoTemporal) {
            return true;
        }
        UUID liga = ligaDe(request);
        if (opcion != null && !menus.permite(principal.getName(), opcion, liga)) {
            prohibido(response, "No tienes permiso para esta opción");
            return false;
        }
        java.util.List<String> codigos = FuncionalidadCatalog.funcionalidadesDeRuta(
                request.getMethod(), path, request.getParameter("orden"));
        if (!codigos.isEmpty() && !funcionalidades.permite(principal.getName(), codigos, liga)) {
            prohibido(response, "No tienes permiso para esta funcionalidad");
            return false;
        }
        String exigido = segundoFactorFuncionalidades.codigoExigido(
                principal.getName(), codigos, request.getHeader("X-Funcionalidad"), liga);
        if (exigido != null && !segundoFactorFuncionalidades.consumirAutorizacion(request, exigido)) {
            response.setStatus(428);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\":\"SEGUNDO_FACTOR_REQUERIDO\",\"funcionalidad\":\"" + exigido + "\"}");
            return false;
        }
        return true;
    }

    private boolean rutaClaveTemporal(String path) {
        return "/api/auth/me".equals(path)
                || "/api/auth/logout".equals(path)
                || "/api/auth/politica-clave".equals(path)
                || "/api/auth/cambiar-clave".equals(path)
                || "/api/health".equals(path)
                || "/api/version".equals(path);
    }

    private void prohibido(HttpServletResponse response, String mensaje) throws java.io.IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }

    private UUID ligaDe(HttpServletRequest request) {
        UUID leagueId = uuid(request.getParameter("leagueId"));
        if (leagueId != null) {
            return leagueId;
        }
        UUID editionId = uuid(request.getParameter("editionId"));
        if (editionId != null) {
            UUID liga = menus.ligaDeEdicion(editionId);
            if (liga != null) {
                return liga;
            }
        }
        return uuid(request.getHeader("X-Liga-Id"));
    }

    private UUID uuid(String valor) {
        if (valor == null || valor.trim().isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(valor.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private String ruta(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && uri.startsWith(context)) {
            return uri.substring(context.length());
        }
        return uri;
    }
}
