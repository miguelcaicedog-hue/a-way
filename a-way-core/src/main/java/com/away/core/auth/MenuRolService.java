package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class MenuRolService {

    private final RolMenuRepository menus;
    private final AppUserRepository users;

    public MenuRolService(RolMenuRepository menus, AppUserRepository users) {
        this.menus = menus;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<String> opcionesDe(AppUser user) {
        if (user.isMaster()) {
            return MenuRolCatalog.opciones();
        }
        String rol = rolActivo(user);
        if (rol == null) {
            return new ArrayList<String>();
        }
        Map<String, Boolean> marcas = marcas(rol);
        List<String> opciones = new ArrayList<String>();
        for (String id : MenuRolCatalog.opciones()) {
            if (permitida(marcas, id)) {
                opciones.add(id);
            }
        }
        return opciones;
    }

    @Transactional(readOnly = true)
    public boolean permite(String username, String opcion) {
        AppUser user = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (user.isMaster()) {
            return true;
        }
        String rol = rolActivo(user);
        if (rol == null) {
            return false;
        }
        return permitida(marcas(rol), opcion);
    }

    @Transactional(readOnly = true)
    public List<NodoView> listar(String rol) {
        exigirMaster();
        String normalizado = rol(rol);
        Map<String, Boolean> marcas = marcas(normalizado);
        List<NodoView> vista = new ArrayList<NodoView>();
        for (MenuRolCatalog.Nodo nodo : MenuRolCatalog.nodos()) {
            vista.add(new NodoView(nodo.getCodigo(), nodo.getTipo(), efectiva(marcas, nodo.getCodigo())));
        }
        return vista;
    }

    @Transactional
    public List<NodoView> guardar(String rol, List<String> habilitados) {
        String actor = exigirMaster();
        String normalizado = rol(rol);
        Set<String> activos = new HashSet<String>();
        if (habilitados != null) {
            activos.addAll(habilitados);
        }
        abrirAncestros(activos);
        cerrarDescendientes(activos);
        Map<String, RolMenu> actuales = new HashMap<String, RolMenu>();
        for (RolMenu fila : menus.findByRolAndEstado(normalizado, "ACTIVO")) {
            actuales.put(fila.getCodigo(), fila);
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        for (MenuRolCatalog.Nodo nodo : MenuRolCatalog.nodos()) {
            boolean habilitado = activos.contains(nodo.getCodigo());
            RolMenu fila = actuales.get(nodo.getCodigo());
            if (fila == null) {
                fila = new RolMenu();
                fila.setId(UUID.randomUUID());
                fila.setRol(normalizado);
                fila.setCodigo(nodo.getCodigo());
                fila.setTipo(nodo.getTipo());
                fila.setFechaCreacion(ahora);
                fila.setUsuarioCreacion(actor);
                fila.setEstado("ACTIVO");
                actuales.put(nodo.getCodigo(), fila);
            }
            fila.setHabilitado(habilitado);
            fila.setFechaModificacion(ahora);
            fila.setUsuarioModificacion(actor);
            menus.save(fila);
        }
        return listar(normalizado);
    }

    private void abrirAncestros(Set<String> activos) {
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (MenuRolCatalog.Nodo nodo : MenuRolCatalog.nodos()) {
                if (activos.contains(nodo.getCodigo()) && nodo.getPadre() != null && activos.add(nodo.getPadre())) {
                    cambio = true;
                }
            }
        }
    }

    private void cerrarDescendientes(Set<String> activos) {
        boolean cambio = true;
        while (cambio) {
            cambio = false;
            for (MenuRolCatalog.Nodo nodo : MenuRolCatalog.nodos()) {
                if (nodo.getPadre() != null && !activos.contains(nodo.getPadre()) && activos.remove(nodo.getCodigo())) {
                    cambio = true;
                }
            }
        }
    }

    private Map<String, Boolean> marcas(String rol) {
        Map<String, Boolean> marcas = new HashMap<String, Boolean>();
        for (MenuRolCatalog.Nodo nodo : MenuRolCatalog.nodos()) {
            marcas.put(nodo.getCodigo(), Boolean.TRUE);
        }
        for (RolMenu fila : menus.findByRolAndEstado(rol, "ACTIVO")) {
            if (MenuRolCatalog.buscar(fila.getCodigo()) != null) {
                marcas.put(fila.getCodigo(), fila.isHabilitado());
            }
        }
        return marcas;
    }

    private boolean permitida(Map<String, Boolean> marcas, String opcion) {
        return efectiva(marcas, "opcion:" + opcion);
    }

    private boolean efectiva(Map<String, Boolean> marcas, String codigo) {
        if (!Boolean.TRUE.equals(marcas.get(codigo))) {
            return false;
        }
        return MenuRolCatalog.ancestrosHabilitados(codigo, padre -> Boolean.TRUE.equals(marcas.get(padre)));
    }

    private String rolActivo(AppUser user) {
        if (user.getMemberships() == null || user.getMemberships().isEmpty()) {
            return null;
        }
        String rol = user.getMemberships().get(0).getRole();
        if (!"ADMINISTRATIVO".equals(rol) && !"ASISTENTE".equals(rol)) {
            return null;
        }
        return rol;
    }

    private String rol(String valor) {
        String texto = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!"ADMINISTRATIVO".equals(texto) && !"ASISTENTE".equals(texto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol es obligatorio");
        }
        return texto;
    }

    private String exigirMaster() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        AppUser actor = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!actor.isMaster()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el master administra el menú de roles");
        }
        return actor.getUsername();
    }

    public static class NodoView {
        private final String codigo;
        private final String tipo;
        private final boolean habilitado;

        public NodoView(String codigo, String tipo, boolean habilitado) {
            this.codigo = codigo;
            this.tipo = tipo;
            this.habilitado = habilitado;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getTipo() {
            return tipo;
        }

        public boolean isHabilitado() {
            return habilitado;
        }
    }
}
