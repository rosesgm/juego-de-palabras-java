package com.hiddenword.controllers;

import com.hiddenword.entities.User;
import com.hiddenword.enums.Profile;
import com.hiddenword.persistence.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

/**
 * Rutas de inicio de sesión y registro: /, /api/login, /signup, /api/register.
 * (/logout lo maneja Spring Security, ver SecurityConfig.)
 */
@Controller
public class AuthController {

    record LoginRequest(String email, String password) {}

    record RegisterRequest(String nombre, String email, String password) {}

    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public AuthController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/")
    public String index(@AuthenticationPrincipal User currentUser) {
        if (currentUser != null) {
            return currentUser.isAdmin() ? "redirect:/admin" : "redirect:/game";
        }
        return "index";
    }

    @PostMapping("/api/login")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest data,
                                                     HttpServletRequest request,
                                                     HttpServletResponse response) {
        User user = userRepository.checkLogin(data.email(), data.password());

        if (user == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("success", false, "message", "Correo o contraseña incorrectos."));
        }

        // Equivalente a login_user(user): guarda al usuario en la sesión.
        // Se cambia el ID de sesión para evitar ataques de fijación de sesión.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "redirect", user.isAdmin() ? "/admin" : "/game"));
    }

    @GetMapping("/signup")
    public String signup(@AuthenticationPrincipal User currentUser) {
        if (currentUser != null) {
            return currentUser.isAdmin() ? "redirect:/admin" : "redirect:/game";
        }
        return "signup";
    }

    @PostMapping("/api/register")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> register(@RequestBody RegisterRequest data) {
        try {
            if (isBlank(data.nombre()) || isBlank(data.email()) || isBlank(data.password())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false, "error", "Todos los campos son obligatorios"));
            }

            if (userRepository.getByEmail(data.email()) != null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("success", false,
                                "error", "El correo electrónico ya se encuentra registrado"));
            }

            boolean success = userRepository.save(data.nombre(), data.email(), data.password(), Profile.PLAYER);

            if (success) {
                return ResponseEntity.ok(Map.of("message", "Usuario registrado exitosamente"));
            }
            return ResponseEntity.status(500).body(Map.of("error", "Error al guardar en la base de datos"));

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            return ResponseEntity.status(500).body(Map.of("error", "Error en el servidor"));
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isEmpty();
    }
}
