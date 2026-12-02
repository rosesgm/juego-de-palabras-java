package com.hiddenword.controllers;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.hiddenword.entities.Level;
import com.hiddenword.entities.User;
import com.hiddenword.enums.Difficulty;
import com.hiddenword.game.GameState;
import com.hiddenword.persistence.LevelRepository;
import com.hiddenword.security.Crypto;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import com.hiddenword.game.GameStatistics;
import com.hiddenword.game.DifficultySettings;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rutas del jugador: /game, /game/{num}, /api/game/start, /api/answer, /victory.
 * Todas requieren sesión (ver SecurityConfig).
 *
 * La partida (dificultad, nivel actual e intentos) se guarda en la sesión del
 * servidor con {@link GameState}. La dificultad solo se elige en /api/game/start,
 * es decir, al comenzar una partida; después ya no se puede cambiar.
 */
@Controller
public class GameController {

    record StartRequest(String difficulty) {}

    record AnswerRequest(@JsonProperty("level_number") Integer levelNumber, String answer) {}

    private final LevelRepository levelRepository;
    private final Crypto crypto;

    public GameController(LevelRepository levelRepository, Crypto crypto) {
        this.levelRepository = levelRepository;
        this.crypto = crypto;
    }

    @GetMapping({"/game", "/game/{num}"})
    public String game(@PathVariable(required = false) Integer num,
                       @AuthenticationPrincipal User currentUser,
                       HttpSession session,
                       Model model) {
        int n = (num == null) ? 0 : num;
        List<Level> niveles = levelRepository.getAll();
        GameState partida = activeGame(session);
        model.addAttribute("currentUser", currentUser);

        // Evita bucle infinito si la BD está vacía
        if (niveles.isEmpty()) {
            model.addAttribute("nivel", null);
            model.addAttribute("total", 0);
            return "game";
        }

        // /game: bienvenida, donde se elige la dificultad
        if (n == 0) {
            model.addAttribute("welcome", true);
            model.addAttribute("difficulties", Difficulty.values());
            // Singleton: la dificultad marcada por defecto sale de DifficultySettings
            model.addAttribute("defaultDifficulty", DifficultySettings.getInstance().getDefaultDifficulty());
            model.addAttribute("partida", partida);
            return "game";
            
        }

        // Sin partida iniciada no se puede jugar: primero hay que elegir dificultad
        if (partida == null) {
            return "redirect:/game";
        }

        // Solo se puede jugar el nivel actual (no se vale saltarse niveles)
        if (n != partida.getCurrentLevel()) {
            return "redirect:/game/" + partida.getCurrentLevel();
        }

        Level nivel = levelRepository.getByNumber(n);
        if (nivel == null) {
            // El nivel se borró a mitad de la partida
            session.removeAttribute(GameState.SESSION_KEY);
            return "redirect:/game";
        }

        model.addAttribute("nivel", nivel);
        model.addAttribute("total", niveles.size());
        model.addAttribute("partida", partida);
        if (partida.getDifficulty().isRevealFirstLetter()) {
            model.addAttribute("patron", nivel.revealPattern(crypto));
        }
        return "game";
    }

    /**
     * Comienza una partida nueva con la dificultad elegida.
     * Si ya había una partida, se descarta y se empieza desde el primer nivel.
     */
    @PostMapping("/api/game/start")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> start(@RequestBody StartRequest data, HttpSession session) {
        Difficulty difficulty = Difficulty.fromName(data.difficulty());
        if (difficulty == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("success", false, "message", "Elige una dificultad válida"));
        }

        List<Level> niveles = levelRepository.getAll();
        if (niveles.isEmpty()) {
            return ResponseEntity.status(409)
                    .body(Map.of("success", false, "message", "Aún no hay niveles configurados"));
        }

        int firstLevel = niveles.get(0).getLevelNumber();
        session.setAttribute(GameState.SESSION_KEY, new GameState(difficulty, firstLevel));
        GameStatistics.getInstance().registerStart(difficulty);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "difficulty", difficulty.getLabel(),
                "attempts", difficulty.getAttempts(),
                "redirect", "/game/" + firstLevel));
    }

    @PostMapping("/api/answer")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> checkAnswer(@RequestBody AnswerRequest data, HttpSession session) {
        GameState partida = activeGame(session);
        if (partida == null) {
            return ResponseEntity.status(409).body(Map.of(
                    "success", false,
                    "message", "Primero elige una dificultad para comenzar la partida",
                    "redirect", "/game"));
        }

        int current = partida.getCurrentLevel();
        if (data.levelNumber() != null && data.levelNumber() != current) {
            return ResponseEntity.status(409).body(Map.of(
                    "success", false,
                    "message", "Ese no es tu nivel actual",
                    "redirect", "/game/" + current));
        }

        Level nivel = levelRepository.getByNumber(current);
        if (nivel == null) {
            session.removeAttribute(GameState.SESSION_KEY);
            return ResponseEntity.status(404).body(Map.of(
                    "success", false, "message", "Nivel no encontrado", "redirect", "/game"));
        }

        Map<String, Object> body = new LinkedHashMap<>();

        if (nivel.checkAnswer(data.answer(), crypto)) {
            Integer next = nextLevelNumber(current);
            body.put("success", true);
            if (next == null) {
                partida.markFinished();
                GameStatistics.getInstance().registerWin(partida.getDifficulty());
                body.put("finished", true);
                body.put("redirect", "/victory");
            } else {
                partida.advanceTo(next);
                body.put("finished", false);
                body.put("redirect", "/game/" + next);
            }
            session.setAttribute(GameState.SESSION_KEY, partida);
            
            
            return ResponseEntity.ok(body);
        }

        int left = partida.registerWrongAnswer();
        body.put("success", false);
        body.put("attemptsLeft", left);

        if (partida.isOutOfAttempts()) {
            // Perdió: la partida termina y vuelve a la bienvenida a elegir dificultad
            session.removeAttribute(GameState.SESSION_KEY);
            GameStatistics.getInstance().registerLoss(partida.getDifficulty());   // NUEVO
            body.put("gameOver", true);
            body.put("message", "Se acabaron los intentos");
            body.put("redirect", "/game");
        } else {
            session.setAttribute(GameState.SESSION_KEY, partida);
            body.put("gameOver", false);
            body.put("message", "Respuesta incorrecta");
        }
        return ResponseEntity.ok(body);
    }

    @GetMapping("/victory")
    public String victory(@AuthenticationPrincipal User currentUser, HttpSession session, Model model) {
        Object attr = session.getAttribute(GameState.SESSION_KEY);
        if (!(attr instanceof GameState partida) || !partida.isFinished()) {
            // Solo se llega aquí ganando una partida
            return "redirect:/game";
        }
        // La partida terminó: la siguiente vez se vuelve a elegir dificultad
        session.removeAttribute(GameState.SESSION_KEY);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("dificultad", partida.getDifficulty().getLabel());
        return "victory";
    }

    /** La partida en curso, o null si no hay (o si ya se ganó). */
    private static GameState activeGame(HttpSession session) {
        Object attr = session.getAttribute(GameState.SESSION_KEY);
        if (attr instanceof GameState partida && !partida.isFinished()) {
            return partida;
        }
        return null;
    }

    /** Número del nivel que sigue después de {@code current}, o null si era el último. */
    private Integer nextLevelNumber(int current) {
        for (Level l : levelRepository.getAll()) {
            if (l.getLevelNumber() > current) {
                return l.getLevelNumber();
            }
        }
        return null;
    }
}
