package com.hiddenword;

import com.hiddenword.enums.Profile;
import com.hiddenword.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Prueba de punta a punta con una BD H2 en memoria (modo MySQL):
 * registro, login, panel de admin, juego y victoria.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:hiddenword;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always",
        "hiddenword.secret-key=q3S8m1y6cX0n0QkQ4d3b8H1l5i9Yv7oZ2pJtXnE6R0A="
})
@AutoConfigureMockMvc
class FlujoCompletoTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;

    private MockHttpSession login(String email, String password, String expectedRedirect) throws Exception {
        MockHttpSession session = new MockHttpSession();
        mvc.perform(post("/api/login").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redirect").value(expectedRedirect));
        return session;
    }

    private org.springframework.test.web.servlet.ResultActions start(MockHttpSession session, String difficulty)
            throws Exception {
        return mvc.perform(post("/api/game/start").session(session).contentType(MediaType.APPLICATION_JSON)
                .content("{\"difficulty\":\"" + difficulty + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions answer(MockHttpSession session, int level, String answer)
            throws Exception {
        return mvc.perform(post("/api/answer").session(session).contentType(MediaType.APPLICATION_JSON)
                .content("{\"level_number\":" + level + ",\"answer\":\"" + answer + "\"}"));
    }

    @Test
    void flujoCompleto() throws Exception {
        // Sin sesión: /game manda al login
        mvc.perform(get("/game")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/"));

        // Páginas públicas
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("btn-login")));
        mvc.perform(get("/signup")).andExpect(status().isOk());
        mvc.perform(get("/static/css/styles.css")).andExpect(status().isOk());

        // Registro de jugador (y correo repetido)
        String registro = "{\"nombre\":\"Rosa\",\"email\":\"rosa@test.com\",\"password\":\"clave1\"}";
        mvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isOk());
        mvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON).content(registro))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("El correo electrónico ya se encuentra registrado"));

        // Login incorrecto
        mvc.perform(post("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rosa@test.com\",\"password\":\"mal\"}"))
                .andExpect(status().isUnauthorized());

        // Admin configura el nivel 1 y solo la pista del nivel 2
        users.save("Admin", "admin@test.com", "admin1", Profile.ADMIN);
        MockHttpSession admin = login("admin@test.com", "admin1", "/admin");
        mvc.perform(get("/admin").session(admin)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nivel 1 — My Little Pony")));
        mvc.perform(post("/api/level").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level_number\":1,\"hint\":\"Pony mágico\",\"word\":\"Twilight\"}"))
                .andExpect(jsonPath("$.success").value(true));
        mvc.perform(post("/api/level").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level_number\":2,\"hint\":\"Grupo de k-pop\",\"word\":\"\"}"))
                .andExpect(jsonPath("$.success").value(true));

        // Jugador
        MockHttpSession player = login("rosa@test.com", "clave1", "/game");
        mvc.perform(get("/admin").session(player)).andExpect(redirectedUrl("/game"));
        mvc.perform(post("/api/level").session(player).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level_number\":1,\"hint\":\"x\",\"word\":\"y\"}"))
                .andExpect(status().isForbidden());

        // El admin también configura la palabra del nivel 2 para poder ganar
        mvc.perform(post("/api/level").session(admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"level_number\":2,\"hint\":\"Grupo de k-pop\",\"word\":\"Lisa\"}"))
                .andExpect(jsonPath("$.success").value(true));

        // ----- Bienvenida: se elige la dificultad -----
        mvc.perform(get("/game").session(player)).andExpect(status().isOk())
                .andExpect(content().string(containsString("¡Bienvenido, <span>Rosa</span>!")))
                .andExpect(content().string(containsString("value=\"FACIL\"")))
                .andExpect(content().string(containsString("value=\"NORMAL\"")))
                .andExpect(content().string(containsString("value=\"DIFICIL\"")))
                .andExpect(content().string(not(containsString("Continuar partida"))));

        // Sin partida no se puede jugar ni responder
        mvc.perform(get("/game/1").session(player)).andExpect(redirectedUrl("/game"));
        answer(player, 1, "twilight").andExpect(status().isConflict())
                .andExpect(jsonPath("$.redirect").value("/game"));

        // Dificultad inválida
        start(player, "IMPOSIBLE").andExpect(status().isBadRequest());

        // ----- Difícil: 2 intentos y sin pista -----
        start(player, "DIFICIL").andExpect(status().isOk())
                .andExpect(jsonPath("$.redirect").value("/game/1"))
                .andExpect(jsonPath("$.attempts").value(2));
        mvc.perform(get("/game/1").session(player)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Modo difícil: sin pista")))
                .andExpect(content().string(not(containsString("Pony mágico"))))
                .andExpect(content().string(containsString("difficulty-badge difficulty-dificil")))
                .andExpect(content().string(containsString("line-height: 1;\">2</span>")))
                .andExpect(content().string(containsString("data-nivel=\"1\"")))
                .andExpect(content().string(containsString("data-total=\"2\"")))
                .andExpect(content().string(containsString("/static/imagenes/fondo_login/levels/nivel_1.png")));

        // No se vale saltarse niveles
        mvc.perform(get("/game/2").session(player)).andExpect(redirectedUrl("/game/1"));
        mvc.perform(get("/game/99").session(player)).andExpect(redirectedUrl("/game/1"));
        answer(player, 2, "lisa").andExpect(status().isConflict())
                .andExpect(jsonPath("$.redirect").value("/game/1"));

        // Dos errores = pierde y vuelve a elegir dificultad
        answer(player, 1, "rarity").andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.attemptsLeft").value(1))
                .andExpect(jsonPath("$.gameOver").value(false));
        // Recargar la página no devuelve los intentos
        mvc.perform(get("/game/1").session(player))
                .andExpect(content().string(containsString("line-height: 1;\">1</span>")));
        answer(player, 1, "applejack").andExpect(jsonPath("$.gameOver").value(true))
                .andExpect(jsonPath("$.redirect").value("/game"));
        mvc.perform(get("/game/1").session(player)).andExpect(redirectedUrl("/game"));

        // ----- Fácil: 5 intentos, pista y primera letra -----
        start(player, "FACIL").andExpect(jsonPath("$.attempts").value(5));
        mvc.perform(get("/game/1").session(player)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Pony mágico")))
                .andExpect(content().string(containsString("T _ _ _ _ _ _ _")))
                .andExpect(content().string(containsString("line-height: 1;\">5</span>")));

        // Aún no gana: /victory no se puede abrir
        mvc.perform(get("/victory").session(player)).andExpect(redirectedUrl("/game"));

        answer(player, 1, "  twilight ").andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.finished").value(false))
                .andExpect(jsonPath("$.redirect").value("/game/2"));

        // La bienvenida ofrece continuar con la misma dificultad
        mvc.perform(get("/game").session(player)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Continuar partida")))
                .andExpect(content().string(containsString("href=\"/game/2\"")))
                .andExpect(content().string(containsString("data-en-curso=\"true\"")));

        // Nivel 2: intentos completos otra vez
        mvc.perform(get("/game/2").session(player)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Grupo de k-pop")))
                .andExpect(content().string(containsString("L _ _ _")))
                .andExpect(content().string(containsString("line-height: 1;\">5</span>")));

        answer(player, 2, "LISA").andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.finished").value(true))
                .andExpect(jsonPath("$.redirect").value("/victory"));

        mvc.perform(get("/victory").session(player)).andExpect(status().isOk())
                .andExpect(content().string(containsString("¡Lo lograste, <span>Rosa</span>!")))
                .andExpect(content().string(containsString("Fácil")));
        // La partida terminó: hay que elegir dificultad de nuevo
        mvc.perform(get("/victory").session(player)).andExpect(redirectedUrl("/game"));
        mvc.perform(get("/game/1").session(player)).andExpect(redirectedUrl("/game"));

        // ----- Cambiar de dificultad solo empieza una partida nueva desde el nivel 1 -----
        start(player, "NORMAL");
        answer(player, 1, "twilight").andExpect(jsonPath("$.redirect").value("/game/2"));
        start(player, "DIFICIL").andExpect(jsonPath("$.redirect").value("/game/1"));
        mvc.perform(get("/game/2").session(player)).andExpect(redirectedUrl("/game/1"));
        mvc.perform(get("/game/1").session(player))
                .andExpect(content().string(containsString("difficulty-badge difficulty-dificil")))
                .andExpect(content().string(containsString("line-height: 1;\">2</span>")));

        // Logout
        mvc.perform(get("/logout").session(player)).andExpect(redirectedUrl("/"));
    }
}
