package com.away.core.config;

import java.security.GeneralSecurityException;

public final class CifradoAplicacion {

    private CifradoAplicacion() {
    }

    public static byte[] cifrar(String llave, String texto) throws GeneralSecurityException {
        return CifradoSecretos.cifrar(llave, texto);
    }

    public static String descifrar(String llave, byte[] datos) throws GeneralSecurityException {
        return CifradoSecretos.descifrarTexto(llave, datos);
    }
}
