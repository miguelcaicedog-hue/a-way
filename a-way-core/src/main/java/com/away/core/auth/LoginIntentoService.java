package com.away.core.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginIntentoService {

    static final String MENSAJE_BLOQUEO = "Demasiados intentos. Espera 15 minutos.";
    private static final int MAX_INTENTOS = 5;
    private static final long VENTANA_MS = 15 * 60 * 1000L;

    private final ConcurrentHashMap<String, Ventana> intentos = new ConcurrentHashMap<String, Ventana>();

    public void exigirDisponible(String ip, String identificador) {
        if (bloqueado(clave(ip, identificador))) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, MENSAJE_BLOQUEO);
        }
    }

    public void registrarFallo(String ip, String identificador) {
        String clave = clave(ip, identificador);
        long ahora = System.currentTimeMillis();
        Ventana ventana = intentos.get(clave);
        if (ventana == null || ahora - ventana.inicio > VENTANA_MS) {
            intentos.put(clave, new Ventana(ahora, 1));
            return;
        }
        ventana.cuenta++;
    }

    public void limpiar(String ip, String identificador) {
        intentos.remove(clave(ip, identificador));
    }

    boolean bloqueado(String clave) {
        Ventana ventana = intentos.get(clave);
        if (ventana == null) {
            return false;
        }
        if (System.currentTimeMillis() - ventana.inicio > VENTANA_MS) {
            intentos.remove(clave);
            return false;
        }
        return ventana.cuenta >= MAX_INTENTOS;
    }

    static String clave(String ip, String identificador) {
        String origen = ip == null ? "" : ip.trim();
        String texto = identificador == null ? "" : identificador.trim().toLowerCase(Locale.ROOT);
        return origen + "|" + texto;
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
