package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.Serializable;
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
public class FuncionalidadSegundoFactorService {

    public static final String SESION_AUTORIZACION = "AWAY_AUTORIZACION_SEGUNDO_FACTOR";
    static final long VIGENCIA_MS = 2 * 60 * 1000L;

    private final RolFuncionalidadSegundoFactorRepository asignaciones;
    private final RolFuncionalidadRepository funcionalidades;
    private final AppUserRepository users;
    private final UsuarioLeagueRepository leagues;
    private final SegundoFactorService segundoFactor;
    private final ClaveService claves;

    public FuncionalidadSegundoFactorService(RolFuncionalidadSegundoFactorRepository asignaciones,
                                             RolFuncionalidadRepository funcionalidades,
                                             AppUserRepository users,
                                             UsuarioLeagueRepository leagues,
                                             SegundoFactorService segundoFactor,
                                             ClaveService claves) {
        this.asignaciones = asignaciones;
        this.funcionalidades = funcionalidades;
        this.users = users;
        this.leagues = leagues;
        this.segundoFactor = segundoFactor;
        this.claves = claves;
    }

    @Transactional(readOnly = true)
    public List<ItemView> listar(UUID leagueId, String rol) {
        exigirMaster();
        String normalizado = rol(rol);
        UUID liga = ligaDeRol(normalizado, leagueId);
        Map<String, Boolean> marcas = marcas(liga, normalizado);
        List<ItemView> vista = new ArrayList<ItemView>();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            if (!activa(liga, normalizado, item.getCodigo())) {
                continue;
            }
            vista.add(new ItemView(item.getCodigo(), item.getOpcion(), item.getCategoria(), item.getEtiqueta(),
                    Boolean.TRUE.equals(marcas.get(item.getCodigo()))));
        }
        return vista;
    }

    @Transactional
    public List<ItemView> guardar(UUID leagueId, String rol, List<String> exigidos, String clave) {
        String actor = exigirMaster();
        claves.exigirActual(clave);
        String normalizado = rol(rol);
        UUID liga = ligaDeRol(normalizado, leagueId);
        Set<String> activos = new HashSet<String>();
        if (exigidos != null) {
            activos.addAll(exigidos);
        }
        Map<String, RolFuncionalidadSegundoFactor> actuales = new HashMap<String, RolFuncionalidadSegundoFactor>();
        for (RolFuncionalidadSegundoFactor fila : filas(liga, normalizado)) {
            actuales.put(fila.getCodigo(), fila);
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            if (!activa(liga, normalizado, item.getCodigo())) {
                continue;
            }
            boolean exigido = activos.contains(item.getCodigo());
            RolFuncionalidadSegundoFactor fila = actuales.get(item.getCodigo());
            if (fila == null) {
                fila = new RolFuncionalidadSegundoFactor();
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
            fila.setExigido(exigido);
            fila.setFechaModificacion(ahora);
            fila.setUsuarioModificacion(actor);
            asignaciones.save(fila);
        }
        return listar(liga, normalizado);
    }

    @Transactional(readOnly = true)
    public List<String> deUsuario(String username, UUID leagueId) {
        AppUser user = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (!segundoFactor.estaActivo(user)) {
            return new ArrayList<String>();
        }
        String rol = user.isMaster() ? "MASTER" : rolDeLiga(user, leagueId);
        if (rol == null) {
            return new ArrayList<String>();
        }
        UUID liga = "MASTER".equals(rol) ? null : leagueId;
        Map<String, Boolean> marcas = marcas(liga, rol);
        List<String> exigidos = new ArrayList<String>();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            if (Boolean.TRUE.equals(marcas.get(item.getCodigo()))) {
                exigidos.add(item.getCodigo());
            }
        }
        return exigidos;
    }

    @Transactional(readOnly = true)
    public String codigoExigido(String username, List<String> codigosRuta, String codigoBoton, UUID leagueId) {
        if (codigosRuta == null || codigosRuta.isEmpty()) {
            return null;
        }
        AppUser user = users.findWithMembershipsByUsername(username).orElse(null);
        if (user == null || !segundoFactor.estaActivo(user)) {
            return null;
        }
        String rol = user.isMaster() ? "MASTER" : rolDeLiga(user, leagueId);
        if (rol == null) {
            return null;
        }
        UUID liga = "MASTER".equals(rol) ? null : leagueId;
        Map<String, Boolean> marcas = marcas(liga, rol);
        if (codigoBoton != null && codigosRuta.contains(codigoBoton) && Boolean.TRUE.equals(marcas.get(codigoBoton))) {
            return codigoBoton;
        }
        if (codigoBoton != null && codigosRuta.contains(codigoBoton)) {
            return null;
        }
        for (String codigo : codigosRuta) {
            if (Boolean.TRUE.equals(marcas.get(codigo))) {
                return codigo;
            }
        }
        return null;
    }

    @Transactional
    public void autorizar(HttpServletRequest request, String username, String codigoFuncionalidad, String codigo) {
        AppUser user = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (FuncionalidadCatalog.buscar(codigoFuncionalidad) == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La funcionalidad es obligatoria");
        }
        if (!segundoFactor.estaActivo(user)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo");
        }
        if (!segundoFactor.consumirCodigo(user, codigo, username)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El código de segundo factor no es válido");
        }
        HttpSession session = request.getSession(true);
        Autorizacion autorizacion = new Autorizacion();
        autorizacion.codigo = codigoFuncionalidad;
        autorizacion.venceEpochMs = System.currentTimeMillis() + VIGENCIA_MS;
        session.setAttribute(SESION_AUTORIZACION, autorizacion);
    }

    public boolean consumirAutorizacion(HttpServletRequest request, String codigoFuncionalidad) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object guardada = session.getAttribute(SESION_AUTORIZACION);
        session.removeAttribute(SESION_AUTORIZACION);
        if (!(guardada instanceof Autorizacion)) {
            return false;
        }
        Autorizacion autorizacion = (Autorizacion) guardada;
        return codigoFuncionalidad.equals(autorizacion.codigo)
                && autorizacion.venceEpochMs >= System.currentTimeMillis();
    }

    private boolean activa(UUID leagueId, String rol, String codigo) {
        if ("MASTER".equals(rol)) {
            return true;
        }
        Map<String, Boolean> habilitadas = new HashMap<String, Boolean>();
        for (FuncionalidadCatalog.Item item : FuncionalidadCatalog.items()) {
            habilitadas.put(item.getCodigo(), Boolean.TRUE);
        }
        if ("ASISTENTE".equals(rol)) {
            habilitadas.put("pago-suscripcion:pagar", Boolean.FALSE);
            habilitadas.put("pago-suscripcion:reemplazar", Boolean.FALSE);
            habilitadas.put("usuarios-liga:guardar", Boolean.FALSE);
            habilitadas.put("usuarios-liga:reenviar", Boolean.FALSE);
            habilitadas.put("usuarios-liga:eliminar", Boolean.FALSE);
        }
        for (RolFuncionalidad fila : funcionalidades.findByIdLigaAndRolAndEstado(leagueId, rol, "ACTIVO")) {
            if (FuncionalidadCatalog.buscar(fila.getCodigo()) != null) {
                habilitadas.put(fila.getCodigo(), fila.isHabilitado());
            }
        }
        return Boolean.TRUE.equals(habilitadas.get(codigo));
    }

    private Map<String, Boolean> marcas(UUID leagueId, String rol) {
        Map<String, Boolean> marcas = new HashMap<String, Boolean>();
        for (RolFuncionalidadSegundoFactor fila : filas(leagueId, rol)) {
            if (FuncionalidadCatalog.buscar(fila.getCodigo()) != null) {
                marcas.put(fila.getCodigo(), fila.isExigido());
            }
        }
        return marcas;
    }

    private List<RolFuncionalidadSegundoFactor> filas(UUID leagueId, String rol) {
        if ("MASTER".equals(rol)) {
            return asignaciones.findByIdLigaIsNullAndRolAndEstado("MASTER", "ACTIVO");
        }
        return asignaciones.findByIdLigaAndRolAndEstado(leagueId, rol, "ACTIVO");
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
        if (!"MASTER".equals(texto) && !"ADMINISTRATIVO".equals(texto) && !"ASISTENTE".equals(texto)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El rol es obligatorio");
        }
        return texto;
    }

    private UUID ligaDeRol(String rol, UUID leagueId) {
        if ("MASTER".equals(rol)) {
            return null;
        }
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
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el master asigna el segundo factor");
        }
        return actor.getUsername();
    }

    public static class Autorizacion implements Serializable {
        private static final long serialVersionUID = 1L;
        private String codigo;
        private long venceEpochMs;
    }

    public static class ItemView {
        private final String codigo;
        private final String opcion;
        private final String categoria;
        private final String etiqueta;
        private final boolean exigido;

        public ItemView(String codigo, String opcion, String categoria, String etiqueta, boolean exigido) {
            this.codigo = codigo;
            this.opcion = opcion;
            this.categoria = categoria;
            this.etiqueta = etiqueta;
            this.exigido = exigido;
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

        public boolean isExigido() {
            return exigido;
        }
    }
}
