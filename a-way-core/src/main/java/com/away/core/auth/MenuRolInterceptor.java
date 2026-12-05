package com.away.core.auth;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.security.Principal;

@Component
public class MenuRolInterceptor implements HandlerInterceptor {

    private final MenuRolService menus;

    public MenuRolInterceptor(MenuRolService menus) {
        this.menus = menus;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String opcion = MenuRolCatalog.opcionDeRuta(request.getMethod(), ruta(request));
        if (opcion == null) {
            return true;
        }
        Principal principal = request.getUserPrincipal();
        if (principal == null) {
            return true;
        }
        if (menus.permite(principal.getName(), opcion)) {
            return true;
        }
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"No tienes permiso para esta opción\"}");
        return false;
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
