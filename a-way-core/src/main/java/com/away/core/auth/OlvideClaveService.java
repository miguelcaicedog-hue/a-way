package com.away.core.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OlvideClaveService {

    static final String MENSAJE = "Si la cuenta existe, enviamos una clave temporal al correo registrado.";
    public static final String SESION_CLAVE_TEMPORAL = "AWAY_INGRESO_CLAVE_TEMPORAL";

    private static final int MAX_INTENTOS = 5;
    private static final long VENTANA_MS = 15 * 60 * 1000L;
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final String NUMEROS = "23456789";
    private static final String ESPECIALES = "!@#$%*?";

    private final AppUserRepository users;
    private final PoliticaClaveRepository politicas;
    private final PasswordEncoder passwords;
    private final CorreoService correo;
    private final ClaveService claves;
    private final SecureRandom random = new SecureRandom();
    private final ConcurrentHashMap<String, Ventana> intentos = new ConcurrentHashMap<String, Ventana>();

    public OlvideClaveService(AppUserRepository users,
                              PoliticaClaveRepository politicas,
                              PasswordEncoder passwords,
                              CorreoService correo,
                              ClaveService claves) {
        this.users = users;
        this.politicas = politicas;
        this.passwords = passwords;
        this.correo = correo;
        this.claves = claves;
    }

    @Transactional
    public Map<String, String> pedir(String identificador, String ip) {
        String texto = identificador == null ? "" : identificador.trim();
        String origen = ip == null ? "" : ip.trim();
        if (texto.isEmpty() || limitado(origen + "|" + texto.toLowerCase(Locale.ROOT))) {
            return Collections.singletonMap("mensaje", MENSAJE);
        }
        AppUser user = users.buscarPorUsuarioOCorreo(texto).orElse(null);
        if (user == null || !"ACTIVO".equals(user.getEstado()) || !correoEnviable(user.getEmail())) {
            return Collections.singletonMap("mensaje", MENSAJE);
        }
        PoliticaClave politica = politicas.findFirstByEstado("ACTIVO").orElse(null);
        if (politica == null) {
            return Collections.singletonMap("mensaje", MENSAJE);
        }
        if (!correo.puedeEnviar(user.getEmail())) {
            return Collections.singletonMap("mensaje", MENSAJE);
        }
        String temporal = generar(politica);
        user.setHashClaveTemporal(passwords.encode(temporal));
        user.setClaveTemporal(true);
        user.setFechaVenceClaveTemporal(OffsetDateTime.now().plusMinutes(30));
        user.setFechaModificacion(OffsetDateTime.now());
        user.setUsuarioModificacion(user.getUsername());
        users.save(user);
        correo.enviarClaveTemporal(user.getEmail(), user.getUsername(), temporal);
        return Collections.singletonMap("mensaje", MENSAJE);
    }

    public boolean claveTemporalVigente(AppUser user) {
        return user != null
                && user.isClaveTemporal()
                && user.getFechaVenceClaveTemporal() != null
                && user.getFechaVenceClaveTemporal().isAfter(OffsetDateTime.now());
    }

    public boolean claveTemporalVencida(AppUser user) {
        return user != null
                && user.isClaveTemporal()
                && (user.getFechaVenceClaveTemporal() == null
                || !user.getFechaVenceClaveTemporal().isAfter(OffsetDateTime.now()));
    }

    public static boolean ingresoConClaveTemporal(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        HttpSession session = request.getSession(false);
        return session != null && Boolean.TRUE.equals(session.getAttribute(SESION_CLAVE_TEMPORAL));
    }

    private boolean correoEnviable(String email) {
        if (email == null) {
            return false;
        }
        String texto = email.trim().toLowerCase(Locale.ROOT);
        return !texto.isEmpty() && !texto.endsWith("@away.local");
    }

    private String generar(PoliticaClave politica) {
        int largo = Math.max(politica.getLongitudMinima(), 10);
        List<Character> clave = new ArrayList<Character>();
        clave.add(LETRAS.charAt(random.nextInt(LETRAS.length())));
        clave.add(NUMEROS.charAt(random.nextInt(NUMEROS.length())));
        clave.add(ESPECIALES.charAt(random.nextInt(ESPECIALES.length())));
        String alfabeto = LETRAS + NUMEROS + ESPECIALES;
        while (clave.size() < largo) {
            clave.add(alfabeto.charAt(random.nextInt(alfabeto.length())));
        }
        Collections.shuffle(clave, random);
        StringBuilder texto = new StringBuilder();
        for (Character caracter : clave) {
            texto.append(caracter);
        }
        String generada = texto.toString();
        if (!claves.faltantes(generada, politica).isEmpty()) {
            return generar(politica);
        }
        return generada;
    }

    private boolean limitado(String clave) {
        long ahora = System.currentTimeMillis();
        Ventana ventana = intentos.get(clave);
        if (ventana == null || ahora - ventana.inicio > VENTANA_MS) {
            intentos.put(clave, new Ventana(ahora, 1));
            return false;
        }
        ventana.cuenta++;
        return ventana.cuenta > MAX_INTENTOS;
    }

    private static final class Ventana {
        private final long inicio;
        private int cuenta;

        private Ventana(long inicio, int cuenta) {
            this.inicio = inicio;
            this.cuenta = cuenta;
        }
    }
}
