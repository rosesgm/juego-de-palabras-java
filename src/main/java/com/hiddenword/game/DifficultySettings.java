/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.hiddenword.game;

import com.hiddenword.enums.Difficulty;

import java.util.EnumMap;
import java.util.Map;

/**
 * Patrón Singleton: configuración única de las dificultades del juego.
 *
 * Aquí viven las reglas de cada dificultad (intentos, pista y primera letra).
 * Toda la aplicación consulta esta misma instancia, así que si se cambia
 * un valor aquí, cambia en todo el juego.
 *
 * Variante: inicialización temprana (eager). La JVM crea la instancia
 * una sola vez al cargar la clase, lo que la hace segura entre hilos.
 */
public final class DifficultySettings {

    /** Reglas de una dificultad. Es inmutable: nadie puede cambiarlas por fuera. */
    public static final class Rules {
        private final int attempts;
        private final boolean showHint;
        private final boolean revealFirstLetter;

        private Rules(int attempts, boolean showHint, boolean revealFirstLetter) {
            this.attempts = attempts;
            this.showHint = showHint;
            this.revealFirstLetter = revealFirstLetter;
        }

        public int getAttempts() {
            return attempts;
        }

        public boolean isShowHint() {
            return showHint;
        }

        public boolean isRevealFirstLetter() {
            return revealFirstLetter;
        }
    }

    // 1. La única instancia, creada al cargar la clase
    private static final DifficultySettings INSTANCE = new DifficultySettings();

    private final Map<Difficulty, Rules> rules = new EnumMap<>(Difficulty.class);
    private final Difficulty defaultDifficulty;

    // 2. Constructor privado: nadie más puede usar new
    private DifficultySettings() {
        rules.put(Difficulty.FACIL, new Rules(5, true, true));
        rules.put(Difficulty.NORMAL, new Rules(3, true, false));
        rules.put(Difficulty.DIFICIL, new Rules(2, false, false));
        defaultDifficulty = Difficulty.NORMAL;
    }

    // 3. Punto de acceso global
    public static DifficultySettings getInstance() {
        return INSTANCE;
    }

    /** Reglas completas de una dificultad. */
    public Rules getRules(Difficulty difficulty) {
        return rules.get(difficulty);
    }

    /** Intentos por nivel en esa dificultad. */
    public int getAttempts(Difficulty difficulty) {
        return rules.get(difficulty).getAttempts();
    }

    /** Si se muestra la pista del admin. */
    public boolean isShowHint(Difficulty difficulty) {
        return rules.get(difficulty).isShowHint();
    }

    /** Si se revela la primera letra y el largo de la palabra. */
    public boolean isRevealFirstLetter(Difficulty difficulty) {
        return rules.get(difficulty).isRevealFirstLetter();
    }

    /** Dificultad que aparece marcada por defecto en la pantalla de inicio. */
    public Difficulty getDefaultDifficulty() {
        return defaultDifficulty;
    }
}