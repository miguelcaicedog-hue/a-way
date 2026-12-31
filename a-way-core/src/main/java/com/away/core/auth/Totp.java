package com.away.core.auth;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

final class Totp {

    static final int DIGITOS = 6;
    static final int PERIODO_SEGUNDOS = 30;
    static final int VENTANA = 1;
    static final String EMISOR = "A-WAY";

    private static final String ALFABETO_BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int SECRETO_BYTES = 20;
    private static final int MODULO = 1_000_000;

    private Totp() {
    }

    static String generarSecreto() {
        byte[] bytes = new byte[SECRETO_BYTES];
        new SecureRandom().nextBytes(bytes);
        return base32(bytes);
    }

    static String codigo(String secretoBase32, long epochSeconds) {
        return codigoEnPaso(secretoBase32, paso(epochSeconds));
    }

    static Long verificar(String secretoBase32, String codigo, Long ultimoPasoUsado, long epochSeconds) {
        String esperado = normalizarCodigo(codigo);
        if (esperado == null) {
            return null;
        }
        long actual = paso(epochSeconds);
        Long coincidencia = null;
        for (int delta = -VENTANA; delta <= VENTANA; delta++) {
            long candidato = actual + delta;
            if (candidato < 0) {
                continue;
            }
            String generado = codigoEnPaso(secretoBase32, candidato);
            if (iguales(esperado, generado)) {
                coincidencia = candidato;
            }
        }
        if (coincidencia == null) {
            return null;
        }
        if (ultimoPasoUsado != null && coincidencia <= ultimoPasoUsado) {
            return null;
        }
        return coincidencia;
    }

    static String uri(String usuario, String secretoBase32) {
        String cuenta = usuario == null ? "" : usuario.trim();
        String etiqueta = url(EMISOR) + ":" + url(cuenta);
        return "otpauth://totp/" + etiqueta
                + "?secret=" + secretoBase32
                + "&issuer=" + url(EMISOR)
                + "&algorithm=SHA1"
                + "&digits=" + DIGITOS
                + "&period=" + PERIODO_SEGUNDOS;
    }

    static long paso(long epochSeconds) {
        return epochSeconds / PERIODO_SEGUNDOS;
    }

    static String codigoEnPaso(String secretoBase32, long paso) {
        try {
            byte[] secreto = deBase32(secretoBase32);
            byte[] mensaje = ByteBuffer.allocate(8).putLong(paso).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(secreto, "HmacSHA1"));
            byte[] hmac = mac.doFinal(mensaje);
            int offset = hmac[hmac.length - 1] & 0x0f;
            int binario = ((hmac[offset] & 0x7f) << 24)
                    | ((hmac[offset + 1] & 0xff) << 16)
                    | ((hmac[offset + 2] & 0xff) << 8)
                    | (hmac[offset + 3] & 0xff);
            int otp = binario % MODULO;
            return String.format(Locale.ROOT, "%0" + DIGITOS + "d", otp);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No se pudo calcular el código TOTP", exception);
        }
    }

    static String base32(byte[] datos) {
        StringBuilder texto = new StringBuilder((datos.length * 8 + 4) / 5);
        int buffer = 0;
        int bits = 0;
        for (byte dato : datos) {
            buffer = (buffer << 8) | (dato & 0xff);
            bits += 8;
            while (bits >= 5) {
                texto.append(ALFABETO_BASE32.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            texto.append(ALFABETO_BASE32.charAt((buffer << (5 - bits)) & 31));
        }
        return texto.toString();
    }

    static byte[] deBase32(String texto) {
        String limpio = texto == null ? "" : texto.trim().replace("=", "").toUpperCase(Locale.ROOT);
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El secreto TOTP está vacío");
        }
        int buffer = 0;
        int bits = 0;
        byte[] salida = new byte[limpio.length() * 5 / 8];
        int indice = 0;
        for (int i = 0; i < limpio.length(); i++) {
            int valor = ALFABETO_BASE32.indexOf(limpio.charAt(i));
            if (valor < 0) {
                throw new IllegalArgumentException("El secreto TOTP no es Base32");
            }
            buffer = (buffer << 5) | valor;
            bits += 5;
            if (bits >= 8) {
                salida[indice++] = (byte) ((buffer >> (bits - 8)) & 0xff);
                bits -= 8;
            }
        }
        if (indice == salida.length) {
            return salida;
        }
        byte[] recorte = new byte[indice];
        System.arraycopy(salida, 0, recorte, 0, indice);
        return recorte;
    }

    static String normalizarCodigo(String codigo) {
        if (codigo == null) {
            return null;
        }
        StringBuilder digitos = new StringBuilder();
        for (int i = 0; i < codigo.length(); i++) {
            char caracter = codigo.charAt(i);
            if (caracter >= '0' && caracter <= '9') {
                digitos.append(caracter);
            } else if (!Character.isWhitespace(caracter)) {
                return null;
            }
        }
        if (digitos.length() != DIGITOS) {
            return null;
        }
        return digitos.toString();
    }

    private static boolean iguales(String izquierda, String derecha) {
        byte[] a = izquierda.getBytes(StandardCharsets.US_ASCII);
        byte[] b = derecha.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(a, b);
    }

    private static String url(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
