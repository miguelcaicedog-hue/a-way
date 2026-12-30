package com.away.core.auth;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpTest {

    private static final String SECRETO_RFC = Totp.base32("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void vectoresRfc6238Sha1SeisDigitos() {
        assertEquals("287082", Totp.codigo(SECRETO_RFC, 59L));
        assertEquals("081804", Totp.codigo(SECRETO_RFC, 1111111109L));
        assertEquals("050471", Totp.codigo(SECRETO_RFC, 1111111111L));
        assertEquals("005924", Totp.codigo(SECRETO_RFC, 1234567890L));
        assertEquals("279037", Totp.codigo(SECRETO_RFC, 2000000000L));
        assertEquals("353130", Totp.codigo(SECRETO_RFC, 20000000000L));
    }

    @Test
    void ventanaAceptaPasoAnteriorYSiguiente() {
        long ahora = 1111111111L;
        String anterior = Totp.codigo(SECRETO_RFC, ahora - Totp.PERIODO_SEGUNDOS);
        String siguiente = Totp.codigo(SECRETO_RFC, ahora + Totp.PERIODO_SEGUNDOS);
        String fuera = Totp.codigo(SECRETO_RFC, ahora + 2L * Totp.PERIODO_SEGUNDOS);
        assertNotNull(Totp.verificar(SECRETO_RFC, anterior, null, ahora));
        assertNotNull(Totp.verificar(SECRETO_RFC, siguiente, null, ahora));
        assertNull(Totp.verificar(SECRETO_RFC, fuera, null, ahora));
    }

    @Test
    void noReutilizaElMismoPaso() {
        long ahora = 1111111111L;
        String codigo = Totp.codigo(SECRETO_RFC, ahora);
        Long paso = Totp.verificar(SECRETO_RFC, codigo, null, ahora);
        assertNotNull(paso);
        assertNull(Totp.verificar(SECRETO_RFC, codigo, paso, ahora));
    }

    @Test
    void uriOtpauthUsaParametrosDeGoogleAuthenticator() {
        String uri = Totp.uri("master", "MFRGGZDFMZTWQ2LK");
        assertTrue(uri.startsWith("otpauth://totp/A-WAY:master?"));
        assertTrue(uri.contains("secret=MFRGGZDFMZTWQ2LK"));
        assertTrue(uri.contains("issuer=A-WAY"));
        assertTrue(uri.contains("algorithm=SHA1"));
        assertTrue(uri.contains("digits=6"));
        assertTrue(uri.contains("period=30"));
    }

    @Test
    void base32IdaYVuelta() {
        byte[] original = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
        assertEquals("GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ", Totp.base32(original));
        assertEquals("12345678901234567890", new String(Totp.deBase32(Totp.base32(original)), StandardCharsets.US_ASCII));
    }
}
