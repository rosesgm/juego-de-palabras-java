package com.hiddenword.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

/**
 * Configuración de seguridad (equivalente a LoginManager + @login_required de Flask).
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // La versión Flask no usaba tokens CSRF y el JS hace fetch sin token,
            // así que se desactiva para mantener el mismo comportamiento.
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeHttpRequests(auth -> auth
                // Rutas públicas
                .requestMatchers("/", "/signup", "/api/login", "/api/register",
                                 "/static/**", "/error").permitAll()
                // Todo lo demás requiere sesión (= @login_required)
                .anyRequest().authenticated())
            // Si no hay sesión, manda al login (= login_manager.login_view = 'index')
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/")))
            // El login lo hace AuthController vía /api/login (JSON), no el formulario de Spring
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)
            // GET /logout, igual que en Flask (logout.js redirige a /logout)
            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/logout", "GET"))
                .logoutSuccessUrl("/")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID"));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new WerkzeugPasswordEncoder();
    }
}
