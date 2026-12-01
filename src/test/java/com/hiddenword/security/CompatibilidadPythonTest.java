package com.hiddenword.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifica que la versión Java lee lo que generó la versión Python
 * (valores generados con cryptography.Fernet y werkzeug.generate_password_hash).
 */
class CompatibilidadPythonTest {

    private static final String TEST_KEY = "q3S8m1y6cX0n0QkQ4d3b8H1l5i9Yv7oZ2pJtXnE6R0A=";

    @Test
    void descifraTokenGeneradoEnPython() {
        Crypto crypto = new Crypto(TEST_KEY);
        String token = "gAAAAABq95yKu5SCDZn2Gwmkm6OqeTQTZgFHoXrNX97uZbVyijyYWW6YRrF1EaX0ceUkzCrOA-bceNs_nKBDcW4pCmdr7qg8zg==";
        assertEquals("Pikachu", crypto.decrypt(token));
    }

    @Test
    void cifraYDescifra() {
        Crypto crypto = new Crypto(TEST_KEY);
        String token = crypto.encrypt("Ñandú");
        assertEquals("Ñandú", crypto.decrypt(token));
    }

    @Test
    void rechazaTokenNoCifrado() {
        Crypto crypto = new Crypto(TEST_KEY);
        assertThrows(IllegalArgumentException.class, () -> crypto.decrypt("palabra"));
    }

    @Test
    void verificaHashScryptDeWerkzeug() {
        WerkzeugPasswordEncoder encoder = new WerkzeugPasswordEncoder();
        String hash = "scrypt:32768:8:1$IDbmcpSZzfUFYxZ8$940d432e359ce55403aba5091353f2053912df01dc000199c134b1cf659ad43a5579229ef6e5a015b2e3d8911e617f09ffe65e675b7862de558bfdd2ad37d136";
        assertTrue(encoder.matches("secreta123", hash));
        assertFalse(encoder.matches("otra", hash));
    }

    @Test
    void verificaHashPbkdf2DeWerkzeug() {
        WerkzeugPasswordEncoder encoder = new WerkzeugPasswordEncoder();
        String hash = "pbkdf2:sha256:1000$mRAAaJ1Aj0WzsNw9$597537c1c7a781cc5560bd49c240e77a617b308a4dbca8def4dd2d1fca6fcd5b";
        assertTrue(encoder.matches("secreta123", hash));
        assertFalse(encoder.matches("otra", hash));
    }

    @Test
    void generaHashQueSeVerifica() {
        WerkzeugPasswordEncoder encoder = new WerkzeugPasswordEncoder();
        String hash = encoder.encode("hola");
        assertTrue(hash.startsWith("scrypt:32768:8:1$"));
        assertTrue(encoder.matches("hola", hash));
    }
}
