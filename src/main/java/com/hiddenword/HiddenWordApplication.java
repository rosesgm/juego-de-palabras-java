package com.hiddenword;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * Punto de entrada de la aplicación (equivalente a app.run() en app.py).
 *
 * Se excluye UserDetailsServiceAutoConfiguration porque el login se hace a mano
 * en AuthController (igual que User.check_login + login_user en Flask), así
 * Spring no crea el usuario de prueba "user" con contraseña generada.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class HiddenWordApplication {

    public static void main(String[] args) {
        SpringApplication.run(HiddenWordApplication.class, args);
    }
}
