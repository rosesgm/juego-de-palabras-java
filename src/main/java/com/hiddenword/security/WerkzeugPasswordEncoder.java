package com.hiddenword.security;

import org.bouncycastle.crypto.generators.SCrypt;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Hash de contraseñas compatible con werkzeug (generate_password_hash / check_password_hash).
 *
 * Así los usuarios que ya se registraron con la versión Python pueden iniciar
 * sesión en la versión Java con la misma contraseña, y al revés.
 *
 * Formatos soportados:
 *   scrypt:32768:8:1$salt$hash      (default de werkzeug 3.x, el que se genera aquí)
 *   pbkdf2:sha256:600000$salt$hash  (versiones anteriores de werkzeug)
 */
public class WerkzeugPasswordEncoder implements PasswordEncoder {

    private static final String SALT_CHARS =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int SALT_LENGTH = 16;
    private static final int SCRYPT_N = 32768;
    private static final int SCRYPT_R = 8;
    private static final int SCRYPT_P = 1;
    private static final int SCRYPT_KEY_LENGTH = 64;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String encode(CharSequence rawPassword) {
        String salt = generateSalt();
        String hash = scrypt(rawPassword.toString(), salt, SCRYPT_N, SCRYPT_R, SCRYPT_P);
        return "scrypt:" + SCRYPT_N + ":" + SCRYPT_R + ":" + SCRYPT_P + "$" + salt + "$" + hash;
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }
        String[] parts = encodedPassword.split("\\$", 3);
        if (parts.length != 3) {
            return false;
        }
        String method = parts[0];
        String salt = parts[1];
        String expected = parts[2];

        String actual;
        try {
            actual = hashInternal(method, salt, rawPassword.toString());
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(
                actual.getBytes(StandardCharsets.UTF_8),
                expected.getBytes(StandardCharsets.UTF_8));
    }

    private String hashInternal(String method, String salt, String password) {
        String[] args = method.split(":");
        switch (args[0]) {
            case "scrypt": {
                int n = args.length > 1 ? Integer.parseInt(args[1]) : SCRYPT_N;
                int r = args.length > 2 ? Integer.parseInt(args[2]) : SCRYPT_R;
                int p = args.length > 3 ? Integer.parseInt(args[3]) : SCRYPT_P;
                return scrypt(password, salt, n, r, p);
            }
            case "pbkdf2": {
                String algorithm = args.length > 1 ? args[1] : "sha256";
                int iterations = args.length > 2 ? Integer.parseInt(args[2]) : 1_000_000;
                return pbkdf2(password, salt, algorithm, iterations);
            }
            default:
                throw new IllegalArgumentException("Método de hash no soportado: " + method);
        }
    }

    private static String scrypt(String password, String salt, int n, int r, int p) {
        byte[] key = SCrypt.generate(
                password.getBytes(StandardCharsets.UTF_8),
                salt.getBytes(StandardCharsets.UTF_8),
                n, r, p, SCRYPT_KEY_LENGTH);
        return HexFormat.of().formatHex(key);
    }

    private static String pbkdf2(String password, String salt, String algorithm, int iterations) {
        int keyLengthBytes;
        String jcaName;
        switch (algorithm) {
            case "sha1":   keyLengthBytes = 20; jcaName = "PBKDF2WithHmacSHA1";   break;
            case "sha256": keyLengthBytes = 32; jcaName = "PBKDF2WithHmacSHA256"; break;
            case "sha512": keyLengthBytes = 64; jcaName = "PBKDF2WithHmacSHA512"; break;
            default: throw new IllegalArgumentException("Algoritmo no soportado: " + algorithm);
        }
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                    salt.getBytes(StandardCharsets.UTF_8), iterations, keyLengthBytes * 8);
            byte[] key = SecretKeyFactory.getInstance(jcaName).generateSecret(spec).getEncoded();
            return HexFormat.of().formatHex(key);
        } catch (GeneralSecurityException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private String generateSalt() {
        StringBuilder sb = new StringBuilder(SALT_LENGTH);
        for (int i = 0; i < SALT_LENGTH; i++) {
            sb.append(SALT_CHARS.charAt(random.nextInt(SALT_CHARS.length())));
        }
        return sb.toString();
    }
}
