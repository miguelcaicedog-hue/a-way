package com.away.core.auth;

import com.away.core.config.CifradoAplicacion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SegundoFactorService {

    public static final String SESION_PENDIENTE = "AWAY_PENDIENTE_SEGUNDO_FACTOR";

    static final int MAX_FALLOS = 5;
    static final long VIGENCIA_MS = 5 * 60 * 1000L;
    static final int CANTIDAD_CODIGOS = 8;
    static final int LARGO_CODIGO_RESPALDO = 8;

    private static final String ALFABETO_RESPALDO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SegundoFactorRepository factores;
    private final CodigoRespaldoSegundoFactorRepository respaldos;
    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final OlvideClaveService olvideClave;
    private final String llaveCifrado;
    private final SecureRandom random = new SecureRandom();

    public SegundoFactorService(SegundoFactorRepository factores,
                                CodigoRespaldoSegundoFactorRepository respaldos,
                                AppUserRepository users,
                                PasswordEncoder passwords,
                                OlvideClaveService olvideClave,
                                @Value("${APP_CIFRADO_LLAVE}") String llaveCifrado) {
        this.factores = factores;
        this.respaldos = respaldos;
        this.users = users;
        this.passwords = passwords;
        this.olvideClave = olvideClave;
        this.llaveCifrado = llaveCifrado == null ? "" : llaveCifrado.trim();
    }

    @Transactional(readOnly = true)
    public boolean estaActivo(AppUser user) {
        if (user == null) {
            return false;
        }
        SegundoFactor factor = factores.findByIdUsuario(user.getId()).orElse(null);
        return activoVigente(factor);
    }

    public void iniciarPendiente(HttpServletRequest request, AppUser user, boolean ingresoTemporal) {
        HttpSession session = request.getSession(true);
        session.removeAttribute("SPRING_SECURITY_CONTEXT");
        session.removeAttribute(OlvideClaveService.SESION_CLAVE_TEMPORAL);
        Desafio desafio = new Desafio();
        desafio.username = user.getUsername();
        desafio.ingresoTemporal = ingresoTemporal;
        desafio.venceEpochMs = System.currentTimeMillis() + VIGENCIA_MS;
        desafio.fallos = 0;
        session.setAttribute(SESION_PENDIENTE, desafio);
    }

    public Desafio desafioVigente(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object valor = session.getAttribute(SESION_PENDIENTE);
        if (!(valor instanceof Desafio)) {
            return null;
        }
        Desafio desafio = (Desafio) valor;
        if (desafio.venceEpochMs < System.currentTimeMillis()) {
            session.removeAttribute(SESION_PENDIENTE);
            return null;
        }
        return desafio;
    }

    public void cancelarPendiente(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(SESION_PENDIENTE);
        }
    }

    @Transactional
    public AppUser completarPendiente(HttpServletRequest request, String codigo) {
        Desafio desafio = desafioVigente(request);
        if (desafio == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El ingreso de segundo factor venció");
        }
        AppUser user = users.findWithMembershipsByUsername(desafio.username)
                .orElseThrow(() -> invalidarYFallar(request, "El ingreso de segundo factor venció"));
        if (!"ACTIVO".equals(user.getEstado()) || !estaActivo(user)) {
            cancelarPendiente(request);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El ingreso de segundo factor venció");
        }
        if (!consumirCodigo(user, codigo, user.getUsername())) {
            registrarFallo(request, desafio);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Código incorrecto");
        }
        cancelarPendiente(request);
        return user;
    }

    @Transactional(readOnly = true)
    public SegundoFactorViews.EstadoView estado(String username) {
        AppUser user = usuario(username);
        SegundoFactor factor = factores.findByIdUsuario(user.getId()).orElse(null);
        boolean activo = activoVigente(factor);
        boolean pendiente = factor != null
                && "ACTIVO".equals(factor.getEstado())
                && factor.getSecretoPendiente() != null
                && factor.getSecretoPendiente().length > 0;
        return new SegundoFactorViews.EstadoView(activo, pendiente);
    }

    @Transactional
    public SegundoFactorViews.InicioView iniciar(String username) {
        AppUser user = usuario(username);
        SegundoFactor factor = fila(user, username);
        if (activoVigente(factor)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El segundo factor ya está activo");
        }
        String secreto = Totp.generarSecreto();
        factor.setSecretoPendiente(cifrar(secreto));
        factor.setActivo(false);
        marcar(factor, username);
        factores.save(factor);
        return new SegundoFactorViews.InicioView(secreto, Totp.uri(user.getUsername(), secreto));
    }

    @Transactional
    public SegundoFactorViews.CodigosView confirmar(String username, String codigo) {
        AppUser user = usuario(username);
        SegundoFactor factor = factores.findByIdUsuario(user.getId()).orElse(null);
        if (factor == null || factor.getSecretoPendiente() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No hay un alta de segundo factor pendiente");
        }
        if (activoVigente(factor)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El segundo factor ya está activo");
        }
        String secreto = descifrar(factor.getSecretoPendiente());
        Long paso = Totp.verificar(secreto, codigo, null, Instant.now().getEpochSecond());
        if (paso == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código incorrecto");
        }
        factor.setSecretoCifrado(factor.getSecretoPendiente());
        factor.setSecretoPendiente(null);
        factor.setActivo(true);
        factor.setUltimoPasoUsado(paso);
        factor.setEstado("ACTIVO");
        marcar(factor, username);
        factores.save(factor);
        return new SegundoFactorViews.CodigosView(reemplazarCodigos(factor, username));
    }

    @Transactional
    public void desactivar(String username, String clave, String codigo) {
        AppUser user = usuario(username);
        exigirClave(user, clave);
        if (!estaActivo(user)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo");
        }
        if (!consumirCodigo(user, codigo, username)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código incorrecto");
        }
        SegundoFactor factor = factores.findByIdUsuario(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo"));
        apagar(factor, username);
    }

    @Transactional
    public void desactivarPorMaster(UUID idUsuario, String actor) {
        AppUser user = users.findById(idUsuario)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El usuario no existe"));
        if (!estaActivo(user)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo");
        }
        SegundoFactor factor = factores.findByIdUsuario(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo"));
        apagar(factor, actor);
    }

    private void apagar(SegundoFactor factor, String actor) {
        factor.setActivo(false);
        factor.setSecretoCifrado(null);
        factor.setSecretoPendiente(null);
        factor.setUltimoPasoUsado(null);
        marcar(factor, actor);
        factores.save(factor);
        inactivarCodigos(factor, actor);
    }

    @Transactional
    public SegundoFactorViews.CodigosView regenerarCodigos(String username, String clave, String codigo) {
        AppUser user = usuario(username);
        exigirClave(user, clave);
        if (!estaActivo(user)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo");
        }
        if (!consumirCodigo(user, codigo, username)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Código incorrecto");
        }
        SegundoFactor factor = factores.findByIdUsuario(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "El segundo factor no está activo"));
        return new SegundoFactorViews.CodigosView(reemplazarCodigos(factor, username));
    }

    boolean consumirCodigo(AppUser user, String codigo, String actor) {
        SegundoFactor factor = factores.findByIdUsuario(user.getId()).orElse(null);
        if (!activoVigente(factor)) {
            return false;
        }
        String secreto = descifrar(factor.getSecretoCifrado());
        Long paso = Totp.verificar(secreto, codigo, factor.getUltimoPasoUsado(), Instant.now().getEpochSecond());
        if (paso != null) {
            factor.setUltimoPasoUsado(paso);
            marcar(factor, actor);
            factores.save(factor);
            return true;
        }
        return consumirRespaldo(factor, codigo, actor);
    }

    private boolean consumirRespaldo(SegundoFactor factor, String codigo, String actor) {
        String normalizado = normalizarRespaldo(codigo);
        if (normalizado == null) {
            return false;
        }
        List<CodigoRespaldoSegundoFactor> vigentes =
                respaldos.findByIdSegundoFactorAndEstadoAndUsadoFalse(factor.getId(), "ACTIVO");
        for (CodigoRespaldoSegundoFactor respaldo : vigentes) {
            if (passwords.matches(normalizado, respaldo.getHashCodigo())) {
                respaldo.setUsado(true);
                respaldo.setFechaModificacion(OffsetDateTime.now());
                respaldo.setUsuarioModificacion(actor);
                respaldos.save(respaldo);
                return true;
            }
        }
        return false;
    }

    private List<String> reemplazarCodigos(SegundoFactor factor, String actor) {
        inactivarCodigos(factor, actor);
        List<String> claros = new ArrayList<String>();
        OffsetDateTime ahora = OffsetDateTime.now();
        for (int i = 0; i < CANTIDAD_CODIGOS; i++) {
            String claro = generarCodigoRespaldo();
            claros.add(claro);
            CodigoRespaldoSegundoFactor respaldo = new CodigoRespaldoSegundoFactor();
            respaldo.setId(UUID.randomUUID());
            respaldo.setIdSegundoFactor(factor.getId());
            respaldo.setHashCodigo(passwords.encode(claro));
            respaldo.setUsado(false);
            respaldo.setFechaCreacion(ahora);
            respaldo.setFechaModificacion(ahora);
            respaldo.setUsuarioCreacion(actor);
            respaldo.setUsuarioModificacion(actor);
            respaldo.setEstado("ACTIVO");
            respaldos.save(respaldo);
        }
        return claros;
    }

    private void inactivarCodigos(SegundoFactor factor, String actor) {
        List<CodigoRespaldoSegundoFactor> actuales = respaldos.findByIdSegundoFactorAndEstado(factor.getId(), "ACTIVO");
        OffsetDateTime ahora = OffsetDateTime.now();
        for (CodigoRespaldoSegundoFactor respaldo : actuales) {
            respaldo.setEstado("INACTIVO");
            respaldo.setFechaModificacion(ahora);
            respaldo.setUsuarioModificacion(actor);
            respaldos.save(respaldo);
        }
    }

    private SegundoFactor fila(AppUser user, String actor) {
        SegundoFactor existente = factores.findByIdUsuario(user.getId()).orElse(null);
        if (existente != null) {
            if (!"ACTIVO".equals(existente.getEstado())) {
                existente.setEstado("ACTIVO");
            }
            return existente;
        }
        OffsetDateTime ahora = OffsetDateTime.now();
        SegundoFactor factor = new SegundoFactor();
        factor.setId(UUID.randomUUID());
        factor.setIdUsuario(user.getId());
        factor.setActivo(false);
        factor.setFechaCreacion(ahora);
        factor.setFechaModificacion(ahora);
        factor.setUsuarioCreacion(actor);
        factor.setUsuarioModificacion(actor);
        factor.setEstado("ACTIVO");
        return factores.save(factor);
    }

    private void registrarFallo(HttpServletRequest request, Desafio desafio) {
        desafio.fallos++;
        HttpSession session = request.getSession(false);
        if (desafio.fallos >= MAX_FALLOS) {
            if (session != null) {
                session.removeAttribute(SESION_PENDIENTE);
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Demasiados intentos. Vuelve a ingresar usuario y clave");
        }
        if (session != null) {
            session.setAttribute(SESION_PENDIENTE, desafio);
        }
    }

    private ResponseStatusException invalidarYFallar(HttpServletRequest request, String mensaje) {
        cancelarPendiente(request);
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, mensaje);
    }

    private void exigirClave(AppUser user, String clave) {
        String texto = clave == null ? "" : clave;
        boolean claveNormal = user.getPasswordHash() != null && passwords.matches(texto, user.getPasswordHash());
        boolean claveTemporal = olvideClave.claveTemporalVigente(user)
                && user.getHashClaveTemporal() != null
                && passwords.matches(texto, user.getHashClaveTemporal());
        if (!claveNormal && !claveTemporal) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave actual no es correcta");
        }
    }

    private AppUser usuario(String username) {
        return users.findWithMembershipsByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private boolean activoVigente(SegundoFactor factor) {
        return factor != null
                && factor.isActivo()
                && "ACTIVO".equals(factor.getEstado())
                && factor.getSecretoCifrado() != null
                && factor.getSecretoCifrado().length > 0;
    }

    private void marcar(SegundoFactor factor, String actor) {
        factor.setFechaModificacion(OffsetDateTime.now());
        factor.setUsuarioModificacion(actor);
    }

    private byte[] cifrar(String secreto) {
        try {
            return CifradoAplicacion.cifrar(llaveCifrado, secreto);
        } catch (GeneralSecurityException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo proteger el secreto");
        }
    }

    private String descifrar(byte[] datos) {
        try {
            return CifradoAplicacion.descifrar(llaveCifrado, datos);
        } catch (GeneralSecurityException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer el secreto");
        }
    }

    private String generarCodigoRespaldo() {
        StringBuilder texto = new StringBuilder(LARGO_CODIGO_RESPALDO);
        for (int i = 0; i < LARGO_CODIGO_RESPALDO; i++) {
            texto.append(ALFABETO_RESPALDO.charAt(random.nextInt(ALFABETO_RESPALDO.length())));
        }
        return texto.toString();
    }

    static String normalizarRespaldo(String codigo) {
        if (codigo == null) {
            return null;
        }
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < codigo.length(); i++) {
            char caracter = codigo.charAt(i);
            if (caracter == '-' || Character.isWhitespace(caracter)) {
                continue;
            }
            texto.append(Character.toUpperCase(caracter));
        }
        if (texto.length() != LARGO_CODIGO_RESPALDO) {
            return null;
        }
        String normalizado = texto.toString().toUpperCase(Locale.ROOT);
        for (int i = 0; i < normalizado.length(); i++) {
            if (ALFABETO_RESPALDO.indexOf(normalizado.charAt(i)) < 0) {
                return null;
            }
        }
        return normalizado;
    }

    public static final class Desafio implements Serializable {
        private static final long serialVersionUID = 1L;
        String username;
        boolean ingresoTemporal;
        long venceEpochMs;
        int fallos;

        public String getUsername() {
            return username;
        }

        public boolean isIngresoTemporal() {
            return ingresoTemporal;
        }
    }
}
