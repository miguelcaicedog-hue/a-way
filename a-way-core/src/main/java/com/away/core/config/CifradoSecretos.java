package com.away.core.config;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

final class CifradoSecretos {

    private static final int NONCE = 12;
    private static final int TAG_BITS = 128;

    private CifradoSecretos() {
    }

    static byte[] cifrar(String llave, String texto) throws GeneralSecurityException {
        byte[] nonce = new byte[NONCE];
        new SecureRandom().nextBytes(nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, clave(llave), new GCMParameterSpec(TAG_BITS, nonce));
        byte[] cifrado = cipher.doFinal(texto.getBytes(StandardCharsets.UTF_8));
        byte[] salida = new byte[nonce.length + cifrado.length];
        System.arraycopy(nonce, 0, salida, 0, nonce.length);
        System.arraycopy(cifrado, 0, salida, nonce.length, cifrado.length);
        return salida;
    }

    static String descifrarTexto(String llave, byte[] datos) throws GeneralSecurityException {
        if (datos == null || datos.length <= NONCE) {
            throw new GeneralSecurityException("El secreto no se puede descifrar");
        }
        byte[] nonce = new byte[NONCE];
        System.arraycopy(datos, 0, nonce, 0, NONCE);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, clave(llave), new GCMParameterSpec(TAG_BITS, nonce));
        byte[] claro = cipher.doFinal(datos, NONCE, datos.length - NONCE);
        return new String(claro, StandardCharsets.UTF_8);
    }

    private static SecretKeySpec clave(String llave) throws GeneralSecurityException {
        byte[] resumen = MessageDigest.getInstance("SHA-256").digest(llave.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(resumen, "AES");
    }
}
