package com.hiddenword.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

/**
 * Cifrado Fernet (equivalente a security/crypto.py).
 *
 * Implementa la especificación Fernet tal cual la usa la librería
 * "cryptography" de Python, así que una palabra cifrada desde Python
 * se puede descifrar aquí y viceversa, siempre que se use la misma SECRET_KEY.
 *
 * Formato del token (en base64 url-safe):
 *   versión (1 byte = 0x80) | timestamp (8) | IV (16) | texto cifrado AES-128-CBC | HMAC-SHA256 (32)
 */
@Component
public class Crypto {

    private static final byte VERSION = (byte) 0x80;
    private static final int HMAC_LENGTH = 32;
    private static final int HEADER_LENGTH = 1 + 8 + 16;

    private final byte[] signingKey;
    private final byte[] encryptionKey;
    private final SecureRandom random = new SecureRandom();

    /**
     * @param secretKey Clave Fernet de 44 caracteres (la SECRET_KEY del .env).
     */
    public Crypto(@Value("${hiddenword.secret-key}") String secretKey) {
        byte[] key;
        try {
            key = Base64.getUrlDecoder().decode(secretKey.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("SECRET_KEY no es una clave Fernet válida (base64).", e);
        }
        if (key.length != 32) {
            throw new IllegalStateException("SECRET_KEY debe ser una clave Fernet de 32 bytes.");
        }
        this.signingKey = Arrays.copyOfRange(key, 0, 16);
        this.encryptionKey = Arrays.copyOfRange(key, 16, 32);
    }

    /**
     * Cifra un texto.
     *
     * @param value Texto plano.
     * @return Token Fernet.
     */
    public String encrypt(String value) {
        try {
            byte[] iv = new byte[16];
            random.nextBytes(iv);

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new IvParameterSpec(iv));
            byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(HEADER_LENGTH + ciphertext.length + HMAC_LENGTH);
            buffer.put(VERSION);
            buffer.putLong(System.currentTimeMillis() / 1000);
            buffer.put(iv);
            buffer.put(ciphertext);
            byte[] signed = Arrays.copyOf(buffer.array(), HEADER_LENGTH + ciphertext.length);
            buffer.put(hmac(signed));

            return Base64.getUrlEncoder().encodeToString(buffer.array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Error al cifrar", e);
        }
    }

    /**
     * Descifra un token Fernet.
     *
     * @param token Token cifrado.
     * @return Texto plano.
     * @throws IllegalArgumentException si el token no es válido o se cifró con otra clave.
     */
    public String decrypt(String token) {
        byte[] data;
        try {
            data = Base64.getUrlDecoder().decode(token.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Token inválido", e);
        }
        if (data.length < HEADER_LENGTH + 16 + HMAC_LENGTH || data[0] != VERSION) {
            throw new IllegalArgumentException("Token inválido");
        }

        int signedLength = data.length - HMAC_LENGTH;
        byte[] signed = Arrays.copyOfRange(data, 0, signedLength);
        byte[] receivedHmac = Arrays.copyOfRange(data, signedLength, data.length);
        try {
            if (!MessageDigest.isEqual(hmac(signed), receivedHmac)) {
                throw new IllegalArgumentException("Token inválido (firma incorrecta)");
            }
            byte[] iv = Arrays.copyOfRange(data, 9, HEADER_LENGTH);
            byte[] ciphertext = Arrays.copyOfRange(data, HEADER_LENGTH, signedLength);

            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new IvParameterSpec(iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException("Token inválido", e);
        }
    }

    private byte[] hmac(byte[] data) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(signingKey, "HmacSHA256"));
        return mac.doFinal(data);
    }
}
