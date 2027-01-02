package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class InvitacionUsuarioService {

    public static final String SESION_INVITACION = "AWAY_INVITACION_PENDIENTE";

    private final UsuarioPendienteRepository pendientes;
    private final AppUserRepository users;
    private final LeagueMembershipRepository memberships;
    private final UsuarioLeagueRepository leagues;
    private final SuscripcionRepository suscripciones;
    private final ClaveService claves;
    private final CorreoService correo;
    private final PasswordEncoder passwords;
    private final SecureRandom random = new SecureRandom();

    public InvitacionUsuarioService(UsuarioPendienteRepository pendientes,
                                    AppUserRepository users,
                                    LeagueMembershipRepository memberships,
                                    UsuarioLeagueRepository leagues,
                                    SuscripcionRepository suscripciones,
                                    ClaveService claves,
                                    CorreoService correo,
                                    PasswordEncoder passwords) {
        this.pendientes = pendientes;
        this.users = users;
        this.memberships = memberships;
        this.leagues = leagues;
        this.suscripciones = suscripciones;
        this.claves = claves;
        this.correo = correo;
        this.passwords = passwords;
    }

    @Transactional(readOnly = true)
    public InvitacionViews.IdentificarView identificar(String identificador) {
        String texto = identificador == null ? "" : identificador.trim();
        if (!texto.isEmpty() && pendientes.buscarActivoPorCorreo(texto).isPresent()) {
            return new InvitacionViews.IdentificarView("TOKEN");
        }
        return new InvitacionViews.IdentificarView("CLAVE");
    }

    @Transactional(readOnly = true)
    public InvitacionViews.PerfilPendienteView ingresar(String correo, String token, HttpServletRequest request) {
        UsuarioPendiente pendiente = pendienteDe(correo);
        if (pendiente.getFechaVenceToken() == null || pendiente.getFechaVenceToken().isBefore(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El token venció. Pide al administrador que lo reenvíe.");
        }
        String valor = token == null ? "" : token.trim();
        if (!passwords.matches(valor, pendiente.getHashToken())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El token no es válido");
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(SESION_INVITACION, pendiente.getId().toString());
        return new InvitacionViews.PerfilPendienteView(true);
    }

    @Transactional
    public AppUser completar(String nombre, String alias, String clave, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object guardado = session == null ? null : session.getAttribute(SESION_INVITACION);
        if (!(guardado instanceof String)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La invitación venció. Vuelve a ingresar el token.");
        }
        UUID id;
        try {
            id = UUID.fromString((String) guardado);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La invitación venció. Vuelve a ingresar el token.");
        }
        UsuarioPendiente pendiente = pendientes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "La invitación ya no está disponible"));
        if (!"ACTIVO".equals(pendiente.getEstado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La invitación ya no está disponible");
        }
        if (pendiente.getFechaVenceToken() == null || pendiente.getFechaVenceToken().isBefore(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El token venció. Pide al administrador que lo reenvíe.");
        }
        if (users.existsByEmailIgnoreCase(pendiente.getCorreo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya existe");
        }
        String displayName = nombre(nombre);
        String username = usuario(alias);
        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese alias ya existe");
        }
        claves.validarNueva(clave);
        League league = leagues.findById(pendiente.getIdLiga())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La liga no existe"));
        OffsetDateTime ahora = OffsetDateTime.now();
        AppUser user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setUsername(username);
        user.setEmail(pendiente.getCorreo());
        user.setPasswordHash(passwords.encode(clave));
        user.setDisplayName(displayName);
        user.setMaster(false);
        user.setEstado("ACTIVO");
        user.setClaveTemporal(false);
        user.setFechaCreacion(ahora);
        user.setFechaModificacion(ahora);
        user.setUsuarioCreacion(username);
        user.setUsuarioModificacion(username);
        users.save(user);
        LeagueMembership membership = new LeagueMembership();
        membership.setId(UUID.randomUUID());
        membership.setUser(user);
        membership.setLeague(league);
        membership.setRole("ASISTENTE");
        memberships.save(membership);
        pendiente.setEstado("INACTIVO");
        pendiente.setFechaModificacion(ahora);
        pendiente.setUsuarioModificacion(username);
        pendientes.save(pendiente);
        session.removeAttribute(SESION_INVITACION);
        return user;
    }

    @Transactional(readOnly = true)
    public InvitacionViews.ListaView listar(UUID ligaHeader, UUID leagueIdEnviado) {
        League league = ligaDelAdministrador(ligaHeader, leagueIdEnviado);
        List<InvitacionViews.PendienteView> pendientesVista = new ArrayList<InvitacionViews.PendienteView>();
        for (UsuarioPendiente pendiente : pendientes.buscarActivosPorLiga(league.getId())) {
            pendientesVista.add(new InvitacionViews.PendienteView(
                    pendiente.getId(), pendiente.getCorreo(), pendiente.getFechaVenceToken()));
        }
        List<InvitacionViews.UsuarioLigaView> usuarios = new ArrayList<InvitacionViews.UsuarioLigaView>();
        for (LeagueMembership membership : memberships.listarPorLiga(league.getId())) {
            AppUser user = membership.getUser();
            if (user == null) {
                continue;
            }
            usuarios.add(new InvitacionViews.UsuarioLigaView(
                    user.getId(), user.getUsername(), user.getEmail(), user.getDisplayName(),
                    membership.getRole(), user.getEstado()));
        }
        return new InvitacionViews.ListaView(pendientesVista, usuarios);
    }

    @Transactional
    public InvitacionViews.AltaView alta(String correoValor, UUID ligaHeader, UUID leagueIdEnviado) {
        AppUser actor = actor();
        League league = ligaDelAdministrador(ligaHeader, leagueIdEnviado);
        String correoTexto = correo(correoValor);
        AppUser existente = users.buscarPorUsuarioOCorreo(correoTexto).orElse(null);
        if (existente != null) {
            return asociar(existente, league);
        }
        UsuarioPendiente pendiente = pendientes.buscarActivoPorCorreo(correoTexto).orElse(null);
        if (pendiente != null && !league.getId().equals(pendiente.getIdLiga())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ese correo ya tiene una invitación pendiente");
        }
        String token = generarToken();
        OffsetDateTime ahora = OffsetDateTime.now();
        if (pendiente == null) {
            pendiente = new UsuarioPendiente();
            pendiente.setId(UUID.randomUUID());
            pendiente.setIdLiga(league.getId());
            pendiente.setCorreo(correoTexto);
            pendiente.setRol("ASISTENTE");
            pendiente.setFechaCreacion(ahora);
            pendiente.setUsuarioCreacion(actor.getUsername());
            pendiente.setEstado("ACTIVO");
        }
        pendiente.setHashToken(passwords.encode(token));
        pendiente.setFechaVenceToken(ahora.plusHours(48));
        pendiente.setFechaModificacion(ahora);
        pendiente.setUsuarioModificacion(actor.getUsername());
        pendientes.save(pendiente);
        if (!correo.enviarTokenInvitacion(correoTexto, token)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo enviar el token de invitación");
        }
        return new InvitacionViews.AltaView("INVITADO", "Se envió el token de invitación. Vence en 48 horas.");
    }

    @Transactional
    public InvitacionViews.AltaView reenviar(UUID id, UUID ligaHeader, UUID leagueIdEnviado) {
        AppUser actor = actor();
        League league = ligaDelAdministrador(ligaHeader, leagueIdEnviado);
        UsuarioPendiente pendiente = pendientes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La invitación no existe"));
        if (!"ACTIVO".equals(pendiente.getEstado()) || !league.getId().equals(pendiente.getIdLiga())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La invitación ya no está disponible");
        }
        String token = generarToken();
        OffsetDateTime ahora = OffsetDateTime.now();
        pendiente.setHashToken(passwords.encode(token));
        pendiente.setFechaVenceToken(ahora.plusHours(48));
        pendiente.setFechaModificacion(ahora);
        pendiente.setUsuarioModificacion(actor.getUsername());
        pendientes.save(pendiente);
        if (!correo.enviarTokenInvitacion(pendiente.getCorreo(), token)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "No se pudo reenviar el token");
        }
        return new InvitacionViews.AltaView("INVITADO", "Se reenvió el token de invitación. Vence en 48 horas.");
    }

    @Transactional
    public InvitacionViews.AltaView eliminar(UUID id, UUID ligaHeader, UUID leagueIdEnviado) {
        AppUser actor = actor();
        League league = ligaDelAdministrador(ligaHeader, leagueIdEnviado);
        UsuarioPendiente pendiente = pendientes.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La invitación no existe"));
        if (!"ACTIVO".equals(pendiente.getEstado()) || !league.getId().equals(pendiente.getIdLiga())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La invitación ya no está disponible");
        }
        pendiente.setEstado("ELIMINADO");
        pendiente.setFechaModificacion(OffsetDateTime.now());
        pendiente.setUsuarioModificacion(actor.getUsername());
        pendientes.save(pendiente);
        return new InvitacionViews.AltaView("ELIMINADO", "Se eliminó la invitación.");
    }

    private InvitacionViews.AltaView asociar(AppUser existente, League league) {
        if (existente.isMaster()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No se puede asociar al master");
        }
        if (!"ACTIVO".equals(existente.getEstado())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario está inactivo o bloqueado");
        }
        if (memberships.findByUser_IdAndLeague_Id(existente.getId(), league.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El usuario ya está asociado a la liga");
        }
        LeagueMembership membership = new LeagueMembership();
        membership.setId(UUID.randomUUID());
        membership.setUser(existente);
        membership.setLeague(league);
        membership.setRole("ASISTENTE");
        memberships.save(membership);
        pendientes.buscarActivoPorCorreo(existente.getEmail() == null ? "" : existente.getEmail()).ifPresent(pendiente -> {
            if (league.getId().equals(pendiente.getIdLiga())) {
                pendiente.setEstado("INACTIVO");
                pendiente.setFechaModificacion(OffsetDateTime.now());
                pendiente.setUsuarioModificacion(actor().getUsername());
                pendientes.save(pendiente);
            }
        });
        return new InvitacionViews.AltaView("ASOCIADO", "El usuario quedó asociado a la liga como Asistente.");
    }

    private League ligaDelAdministrador(UUID ligaHeader, UUID leagueIdEnviado) {
        AppUser actor = actor();
        if (actor.isMaster()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrativo suscrito administra estos usuarios");
        }
        List<LeagueMembership> propias = new ArrayList<LeagueMembership>();
        for (LeagueMembership membership : memberships.listarPorUsuario(actor.getId())) {
            if ("ADMINISTRATIVO".equals(membership.getRole()) && membership.getLeague() != null) {
                propias.add(membership);
            }
        }
        if (propias.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el administrativo de la liga puede hacer esta acción");
        }
        UUID pedida = leagueIdEnviado != null ? leagueIdEnviado : ligaHeader;
        League league = null;
        if (pedida != null) {
            for (LeagueMembership membership : propias) {
                if (pedida.equals(membership.getLeague().getId())) {
                    league = membership.getLeague();
                    break;
                }
            }
            if (league == null) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes administrar los usuarios de tu liga");
            }
        } else if (propias.size() == 1) {
            league = propias.get(0).getLeague();
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes administrar los usuarios de tu liga");
        }
        if (leagueIdEnviado != null && ligaHeader != null && !leagueIdEnviado.equals(ligaHeader)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes administrar los usuarios de tu liga");
        }
        exigirSuscripcionVigente(actor, league);
        return league;
    }

    private void exigirSuscripcionVigente(AppUser actor, League league) {
        LocalDate hoy = LocalDate.now();
        if (league == null
                || !league.isActive()
                || league.getValidFrom() == null
                || league.getValidUntil() == null
                || hoy.isBefore(league.getValidFrom())
                || hoy.isAfter(league.getValidUntil())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La liga no está vigente");
        }
        boolean propia = false;
        for (Suscripcion suscripcion : suscripciones.buscarPorLiga(league.getId())) {
            if ("ACTIVO".equals(suscripcion.getEstado()) && actor.getId().equals(suscripcion.getIdUsuario())) {
                propia = true;
                break;
            }
        }
        if (!propia) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "La suscripción no está vigente");
        }
    }

    private UsuarioPendiente pendienteDe(String correo) {
        String texto = correo == null ? "" : correo.trim();
        return pendientes.buscarActivoPorCorreo(texto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El token no es válido"));
    }

    private AppUser actor() {
        String username = SecurityContextHolder.getContext().getAuthentication() == null
                ? null
                : SecurityContextHolder.getContext().getAuthentication().getName();
        if (username == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private String correo(String valor) {
        String texto = valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
        if (texto.isEmpty() || texto.length() > 255 || !texto.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo es obligatorio");
        }
        return texto;
    }

    private String usuario(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > 80) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El alias es obligatorio");
        }
        return texto;
    }

    private String nombre(String valor) {
        String texto = valor == null ? "" : valor.trim();
        if (texto.isEmpty() || texto.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre es obligatorio");
        }
        return texto;
    }

    private String generarToken() {
        return String.format("%04d", random.nextInt(10000));
    }
}
