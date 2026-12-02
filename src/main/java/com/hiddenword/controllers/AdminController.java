package com.hiddenword.controllers;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.hiddenword.entities.User;
import com.hiddenword.persistence.LevelRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import com.hiddenword.game.GameStatistics;

import java.util.Map;

/**
 * Rutas del administrador: /admin y /api/level.
 */
@Controller
public class AdminController {

    record LevelRequest(@JsonProperty("level_number") Integer levelNumber, String hint, String word) {}

    private final LevelRepository levelRepository;

    public AdminController(LevelRepository levelRepository) {
        this.levelRepository = levelRepository;
    }

    @GetMapping("/admin")
    public String admin(@AuthenticationPrincipal User currentUser, Model model) {
        // Equivalente a @admin_required: si no es admin, lo manda al juego
        if (currentUser == null || !currentUser.isAdmin()) {
            return "redirect:/game";
        }
        model.addAttribute("niveles", levelRepository.getAll());
        GameStatistics stats = GameStatistics.getInstance();
        model.addAttribute("stats", stats.getRows());
        model.addAttribute("statsSince", stats.getSince());
        return "admin";
       
    }

    @PostMapping("/api/level")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> saveLevel(@AuthenticationPrincipal User currentUser,
                                                         @RequestBody LevelRequest data) {
        if (currentUser == null || !currentUser.isAdmin()) {
            return ResponseEntity.status(403).body(Map.of("success", false, "message", "No autorizado"));
        }

        if (data.levelNumber() == null || data.hint() == null || data.hint().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Faltan campos"));
        }

        // Si la palabra viene vacía, solo se actualiza la pista
        // (es lo que ofrece admin.js con "¿Sin nueva palabra?").
        boolean success = (data.word() == null || data.word().isBlank())
                ? levelRepository.updateHint(data.levelNumber(), data.hint())
                : levelRepository.update(data.levelNumber(), data.hint(), data.word());

        if (success) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Nivel guardado"));
        }
        return ResponseEntity.status(500).body(Map.of("success", false, "message", "Error al guardar"));
    }
}
