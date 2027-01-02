package com.away.core.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.security.Principal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwords;
    private final AppUserRepository users;
    private final UsuarioService usuarios;
    private final MenuRolService menuRoles;
    private final OlvideClaveService olvideClave;
    private final SegundoFactorService segundoFactor;
    private final FuncionalidadSegundoFactorService asignacionesSegundoFactor;
    private final LoginIntentoService loginIntentos;
    private final InvitacionUsuarioService invitaciones;
    private final int sessionTimeoutMinutes;

    public AuthController(UserDetailsService userDetailsService,
                          PasswordEncoder passwords,
                          AppUserRepository users,
                          UsuarioService usuarios,
                          MenuRolService menuRoles,
                          OlvideClaveService olvideClave,
                          SegundoFactorService segundoFactor,
                          FuncionalidadSegundoFactorService asignacionesSegundoFactor,
                          LoginIntentoService loginIntentos,
                          InvitacionUsuarioService invitaciones,
                          @Value("${app.session.timeout-minutes:45}") int sessionTimeoutMinutes) {
        this.userDetailsService = userDetailsService;
        this.passwords = passwords;
        this.users = users;
        this.usuarios = usuarios;
        this.menuRoles = menuRoles;
        this.olvideClave = olvideClave;
        this.segundoFactor = segundoFactor;
        this.asignacionesSegundoFactor = asignacionesSegundoFactor;
        this.loginIntentos = loginIntentos;
        this.invitaciones = invitaciones;
        this.sessionTimeoutMinutes = sessionTimeoutMinutes;
    }

    @PostMapping("/identificar")
    public InvitacionViews.IdentificarView identificar(@RequestBody InvitacionViews.IdentificarRequest request) {
        String identificador = request == null ? null : request.getIdentificador();
        return invitaciones.identificar(identificador);
    }

    @PostMapping("/invitacion")
    public InvitacionViews.PerfilPendienteView invitacion(@RequestBody InvitacionViews.InvitacionRequest request,
                                                          HttpServletRequest httpRequest) {
        InvitacionViews.InvitacionRequest body = request == null ? new InvitacionViews.InvitacionRequest() : request;
        return invitaciones.ingresar(body.getCorreo(), body.getToken(), httpRequest);
    }

    @PostMapping("/invitacion/completar")
    public UserProfile completarInvitacion(@RequestBody InvitacionViews.CompletarRequest request,
                                           HttpServletRequest httpRequest) {
        InvitacionViews.CompletarRequest body = request == null ? new InvitacionViews.CompletarRequest() : request;
        AppUser creado = invitaciones.completar(body.getNombre(), body.getAlias(), body.getClave(), httpRequest);
        return abrirSesion(creado, body.getClave(), false, httpRequest);
    }

    @PostMapping("/login")
    public Object login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String identificador = request.getUsername() == null ? "" : request.getUsername().trim();
        String ip = httpRequest.getRemoteAddr();
        loginIntentos.exigirDisponible(ip, identificador);
        AppUser autenticado;
        try {
            autenticado = users.buscarPorUsuarioOCorreo(identificador)
                    .orElseThrow(() -> new BadCredentialsException("Usuario o clave incorrectos"));
        } catch (BadCredentialsException exception) {
            registrarFalloLogin(ip, identificador);
            throw exception;
        }
        if (!"ACTIVO".equals(autenticado.getEstado())) {
            throw new DisabledException("El usuario está inactivo o bloqueado");
        }
        String clave = request.getPassword() == null ? "" : request.getPassword();
        boolean claveNormal = autenticado.getPasswordHash() != null
                && passwords.matches(clave, autenticado.getPasswordHash());
        boolean coincideTemporal = autenticado.getHashClaveTemporal() != null
                && passwords.matches(clave, autenticado.getHashClaveTemporal());
        boolean claveTemporalVigente = coincideTemporal && olvideClave.claveTemporalVigente(autenticado);
        if (!claveNormal && coincideTemporal && !claveTemporalVigente) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La clave temporal venció");
        }
        if (!claveNormal && !claveTemporalVigente) {
            registrarFalloLogin(ip, identificador);
            throw new BadCredentialsException("Usuario o clave incorrectos");
        }
        loginIntentos.limpiar(ip, identificador);
        boolean ingresoTemporal = !claveNormal && claveTemporalVigente;
        if (segundoFactor.estaActivo(autenticado)) {
            SecurityContextHolder.clearContext();
            segundoFactor.iniciarPendiente(httpRequest, autenticado, ingresoTemporal);
            return new SegundoFactorViews.PendienteLogin();
        }
        segundoFactor.cancelarPendiente(httpRequest);
        return abrirSesion(autenticado, clave, ingresoTemporal, httpRequest);
    }

    private void registrarFalloLogin(String ip, String identificador) {
        loginIntentos.registrarFallo(ip, identificador);
        loginIntentos.exigirDisponible(ip, identificador);
    }

    @PostMapping("/segundo-factor")
    public UserProfile completarSegundoFactor(@RequestBody SegundoFactorViews.CodigoRequest request,
                                              HttpServletRequest httpRequest) {
        SegundoFactorService.Desafio desafio = segundoFactor.desafioVigente(httpRequest);
        if (desafio == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El ingreso de segundo factor venció");
        }
        boolean ingresoTemporal = desafio.isIngresoTemporal();
        String codigo = request == null ? null : request.getCodigo();
        AppUser autenticado = segundoFactor.completarPendiente(httpRequest, codigo);
        return abrirSesion(autenticado, null, ingresoTemporal, httpRequest);
    }

    @PostMapping("/cancelar-segundo-factor")
    public void cancelarSegundoFactor(HttpServletRequest httpRequest) {
        segundoFactor.cancelarPendiente(httpRequest);
    }

    @PostMapping("/segundo-factor/autorizar")
    public void autorizarSegundoFactor(@RequestBody AutorizarRequest request, HttpServletRequest httpRequest,
                                       Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        String codigo = request == null ? null : request.getCodigo();
        String funcionalidad = request == null ? null : request.getFuncionalidad();
        asignacionesSegundoFactor.autorizar(httpRequest, principal.getName(), funcionalidad, codigo);
    }

    @PostMapping("/logout")
    public void logout(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    private UserProfile abrirSesion(AppUser autenticado, String clave, boolean ingresoTemporal,
                                    HttpServletRequest httpRequest) {
        UserDetails details = userDetailsService.loadUserByUsername(autenticado.getUsername());
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                details, clave, details.getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute("SPRING_SECURITY_CONTEXT", context);
        session.setAttribute(OlvideClaveService.SESION_CLAVE_TEMPORAL, ingresoTemporal);
        session.removeAttribute(SegundoFactorService.SESION_PENDIENTE);
        return profile(autenticado.getUsername(), httpRequest);
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Map<String, String> badCredentials(Exception exception) {
        if (exception instanceof DisabledException) {
            return Collections.singletonMap("error", "El usuario está inactivo o bloqueado");
        }
        return Collections.singletonMap("error", "Usuario o clave incorrectos");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException exception) {
        String mensaje = exception.getReason() == null ? "unauthorized" : exception.getReason();
        return ResponseEntity.status(exception.getStatus()).body(Collections.singletonMap("error", mensaje));
    }

    @GetMapping("/me")
    public UserProfile me(Principal principal, HttpServletRequest request) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return profile(principal.getName(), request);
    }

    @GetMapping("/foto")
    public ResponseEntity<byte[]> foto(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        AppUser user = users.findWithMembershipsByUsername(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (user.getFoto() == null || user.getFotoContentType() == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(user.getFotoContentType()))
                .body(user.getFoto());
    }

    @PostMapping("/foto")
    public UserProfile cambiarFoto(Principal principal, HttpServletRequest httpRequest, @RequestBody FotoRequest request) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        usuarios.cambiarFotoPropia(request.getFotoBase64(), request.getFotoContentType());
        return profile(principal.getName(), httpRequest);
    }

    private UserProfile profile(String username, HttpServletRequest request) {
        AppUser user = users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        List<MembershipView> memberships = user.getMemberships().stream()
                .map(membership -> new MembershipView(
                        membership.getLeague().getId().toString(),
                        membership.getLeague().getName(),
                        membership.getRole()))
                .collect(Collectors.toList());
        return new UserProfile(user.getUsername(), user.getDisplayName(), user.isMaster(),
                user.getFoto() != null && user.getFoto().length > 0, sessionTimeoutMinutes, memberships,
                menuRoles.opcionesDe(user, null), OlvideClaveService.ingresoConClaveTemporal(request),
                tieneLigaVigente(user));
    }

    private boolean tieneLigaVigente(AppUser user) {
        if (user.isMaster()) {
            return true;
        }
        LocalDate hoy = LocalDate.now();
        return user.getMemberships().stream().anyMatch(membership -> {
            League league = membership.getLeague();
            return league != null
                    && league.isActive()
                    && league.getValidFrom() != null
                    && league.getValidUntil() != null
                    && !hoy.isBefore(league.getValidFrom())
                    && !hoy.isAfter(league.getValidUntil());
        });
    }

    public static class FotoRequest {
        private String fotoBase64;
        private String fotoContentType;

        public String getFotoBase64() {
            return fotoBase64;
        }

        public void setFotoBase64(String fotoBase64) {
            this.fotoBase64 = fotoBase64;
        }

        public String getFotoContentType() {
            return fotoContentType;
        }

        public void setFotoContentType(String fotoContentType) {
            this.fotoContentType = fotoContentType;
        }
    }

    public static class LoginRequest {
        @NotBlank
        private String username;
        @NotBlank
        private String password;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class UserProfile {
        private final String username;
        private final String displayName;
        private final boolean master;
        private final boolean hasFoto;
        private final int sessionTimeoutMinutes;
        private final List<MembershipView> memberships;
        private final List<String> opciones;
        private final boolean claveTemporal;
        private final boolean tieneLigaVigente;

        public UserProfile(String username, String displayName, boolean master, boolean hasFoto,
                           int sessionTimeoutMinutes, List<MembershipView> memberships, List<String> opciones,
                           boolean claveTemporal, boolean tieneLigaVigente) {
            this.username = username;
            this.displayName = displayName;
            this.master = master;
            this.hasFoto = hasFoto;
            this.sessionTimeoutMinutes = sessionTimeoutMinutes;
            this.memberships = memberships;
            this.opciones = opciones;
            this.claveTemporal = claveTemporal;
            this.tieneLigaVigente = tieneLigaVigente;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }

        public boolean isMaster() {
            return master;
        }

        public boolean isHasFoto() {
            return hasFoto;
        }

        public int getSessionTimeoutMinutes() {
            return sessionTimeoutMinutes;
        }

        public List<MembershipView> getMemberships() {
            return memberships;
        }

        public List<String> getOpciones() {
            return opciones;
        }

        public boolean isClaveTemporal() {
            return claveTemporal;
        }

        public boolean isTieneLigaVigente() {
            return tieneLigaVigente;
        }
    }

    public static class AutorizarRequest {
        private String codigo;
        private String funcionalidad;

        public String getCodigo() {
            return codigo;
        }

        public void setCodigo(String codigo) {
            this.codigo = codigo;
        }

        public String getFuncionalidad() {
            return funcionalidad;
        }

        public void setFuncionalidad(String funcionalidad) {
            this.funcionalidad = funcionalidad;
        }
    }

    public static class MembershipView {
        private final String leagueId;
        private final String leagueName;
        private final String role;

        public MembershipView(String leagueId, String leagueName, String role) {
            this.leagueId = leagueId;
            this.leagueName = leagueName;
            this.role = role;
        }

        public String getLeagueId() {
            return leagueId;
        }

        public String getLeagueName() {
            return leagueName;
        }

        public String getRole() {
            return role;
        }
    }
}
