package com.away.core.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class CifradoAplicacionTest {

    @Test
    void cifraYDescifraConAesGcm() throws Exception {
        String llave = "llave-de-prueba-away";
        String secreto = "MFRGGZDFMZTWQ2LK";
        byte[] cifrado = CifradoAplicacion.cifrar(llave, secreto);
        assertFalse(new String(cifrado).contains(secreto));
        assertEquals(secreto, CifradoAplicacion.descifrar(llave, cifrado));
        byte[] otro = CifradoAplicacion.cifrar(llave, secreto);
        assertNotEquals(new String(cifrado), new String(otro));
    }
}
