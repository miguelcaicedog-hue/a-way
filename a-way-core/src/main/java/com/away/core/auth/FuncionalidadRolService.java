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
public class FuncionalidadRolService {

    private final RolFuncionalidadRepository funcionalidades;
    private final AppUserRepository users;
    private final UsuarioLeagueRepository leagues;

    public FuncionalidadRolService(RolFuncionalidadRepository funcionalidades, AppUserRepository users,
                                   UsuarioLeagueRepository leagues) {
        this.funcionalidades = funcionalidades;
        this.users = users;
        this.leagues = leagues;
    }

    @Transactional(readOnly = true)
    public List<String> deUsuario(String username, UUID leagueId) {
        AppUser user = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (user.isMaster()) {
            return FuncionalidadCatalog.codigos();
        }
        exigirLiga(leagueId);
        String rol = rolDeLiga(user, leagueId);
        if (rol == null) {
            return new ArrayList<String>();
        }
        Map<String, Boolean> marcas = marcas(leagueId, rol);
        List<String> habilitadas = new ArrayList<String>();
        for (String codigo : FuncionalidadCatalog.codigos()) {
            if (Boolean.TRUE.equals(marcas.get(codigo))) {
                habilitadas.add(codigo);
            }
        }
        return habilitadas;
    }

    @Transactional(readOnly = true)
    public boolean permite(String username, List<String> codigos, UUID leagueId) {
        if (codigos == null || codigos.isEmpty()) {
            return true;
        }
        AppUser user = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (user.isMaster()) {
            return true;
        }
        if (leagueId == null) {
            return false;
        }
        String rol = rolDeLiga(user, leagueId);
        if (rol == null) {
            return false;
        }
        Map<String, Boolean> marcas = marcas(leagueId, rol);
        for (String codigo : codigos) {
            if (Boolean.TRUE.equals(marcas.get(codigo))) {
                return true;
            }
        }
        return false;
    }

    @Transactional(readOnly = true)
    public List<ItemView> listar(UUID leagueId, String rol) {
        exigirMaster();
        UUID liga = exigirLiga(leagueId);
        String normalizado = rol(rol);
        Map<String, Boolean> marcas = marcas(liga, normalizado);
        List<ItemView> vista = new ArrayList<ItemView>();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            vista.add(new ItemView(item.getCodigo(), item.getOpcion(), item.getCategoria(), item.getEtiqueta(),
                    Boolean.TRUE.equals(marcas.get(item.getCodigo()))));
        }
        return vista;
    }

    @Transactional
    public List<ItemView> guardar(UUID leagueId, String rol, List<String> habilitados) {
        String actor = exigirMaster();
        UUID liga = exigirLiga(leagueId);
        String normalizado = rol(rol);
        Set<String> activos = new HashSet<String>();
        if (habilitados != null) {
            activos.addAll(habilitados);
        }
        Map<String, RolFuncionalidad> actuales = new HashMap<String, RolFuncionalidad>();
        for (RolFuncionalidad fila : funcionalidades.findByIdLigaAndRolAndEstado(liga, normalizado, "ACTIVO")) {
            actuales.put(fila.getCodigo(), fila);
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            boolean habilitado = activos.contains(item.getCodigo());
            RolFuncionalidad fila = actuales.get(item.getCodigo());
            if (fila == null) {
                fila = new RolFuncionalidad();
                fila.setId(UUID.randomUUID());
                fila.setIdLiga(liga);
                fila.setRol(normalizado);
                fila.setCodigo(item.getCodigo());
                fila.setOpcion(item.getOpcion());
                fila.setFechaCreacion(ahora);
                fila.setUsuarioCreacion(actor);
                fila.setEstado("ACTIVO");
                actuales.put(item.getCodigo(), fila);
            }
            fila.setHabilitado(habilitado);
            fila.setFechaModificacion(ahora);
            fila.setUsuarioModificacion(actor);
            funcionalidades.save(fila);
        }
        return listar(liga, normalizado);
    }

    private Map<String, Boolean> marcas(UUID leagueId, String rol) {
        Map<String, Boolean> marcas = new HashMap<String, Boolean>();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            marcas.put(item.getCodigo(), Boolean.TRUE);
        }
        if ("ASISTENTE".equals(rol)) {
            marcas.put("pago-suscripcion:pagar", Boolean.FALSE);
            marcas.put("pago-suscripcion:reemplazar", Boolean.FALSE);
            marcas.put("usuarios-liga:guardar", Boolean.FALSE);
            marcas.put("usuarios-liga:reenviar", Boolean.FALSE);
            marcas.put("usuarios-liga:eliminar", Boolean.FALSE);
        }
        for (RolFuncionalidad fila : funcionalidades.findByIdLigaAndRolAndEstado(leagueId, rol, "ACTIVO")) {
            if (FuncionalidadCatalog.buscar(fila.getCodigo()) != null) {
                marcas.put(fila.getCodigo(), fila.isHabilitado());
            }
        }
        return marcas;
    }

    private String rolDeLiga(AppUser user, UUID leagueId) {
        if (leagueId == null || user.getMemberships() == null) {
            return null;
        }
        for (LeagueMembership membership : user.getMemberships()) {
            if (membership.getLeague() != null && leagueId.equals(membership.getLeague().getId())) {
                String rol = membership.getRole();
                if ("ADMINISTRATIVO".equals(rol) || "ASISTENTE".equals(rol)) {
                    return rol;
                }
                return null;
            }
        }
        return null;
    }

    private String rol(String valor) {
        String texto = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!"ADMINISTRATIVO".equals(texto) && !"ASISTENTE".equals(texto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol es obligatorio");
        }
        return texto;
    }

    private UUID exigirLiga(UUID leagueId) {
        if (leagueId == null || !leagues.existsById(leagueId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La liga es obligatoria");
        }
        return leagueId;
    }

    private String exigirMaster() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        AppUser actor = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!actor.isMaster()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el master administra las funcionalidades de roles");
        }
        return actor.getUsername();
    }

    public static class ItemView {
        private final String codigo;
        private final String opcion;
        private final String categoria;
        private final String etiqueta;
        private final boolean habilitado;

        public ItemView(String codigo, String opcion, String categoria, String etiqueta, boolean habilitado) {
            this.codigo = codigo;
            this.opcion = opcion;
            this.categoria = categoria;
            this.etiqueta = etiqueta;
            this.habilitado = habilitado;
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

        public boolean isHabilitado() {
            return habilitado;
        }
    }
}
