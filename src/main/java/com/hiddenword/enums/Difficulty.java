package com.hiddenword.enums;

import com.hiddenword.game.DifficultySettings;

/**
 * Dificultades del juego. El jugador elige una al comenzar la partida
 * y queda fija hasta que la partida termina (gana, pierde o cierra sesión).
 *
 * Las reglas de cada dificultad (intentos, pista, primera letra) están
 * en el Singleton DifficultySettings.
 */
public enum Difficulty {

    /** 5 intentos por nivel, pista y además se revela la primera letra. */
    FACIL("Fácil"),

    /** 3 intentos por nivel y pista (así funcionaba el juego original). */
    NORMAL("Normal"),

    /** 2 intentos por nivel y sin pista: solo la imagen. */
    DIFICIL("Difícil");

    private final String label;

    Difficulty(String label) {
        this.label = label;
    }

    /** Nombre para mostrar en pantalla. */
    public String getLabel() {
        return label;
    }

    /** Intentos por nivel. Se leen del Singleton DifficultySettings. */
    public int getAttempts() {
        return DifficultySettings.getInstance().getAttempts(this);
    }

    /** Si se muestra la pista. Se lee del Singleton DifficultySettings. */
    public boolean isShowHint() {
        return DifficultySettings.getInstance().isShowHint(this);
    }

    /** Si se revela la primera letra. Se lee del Singleton DifficultySettings. */
    public boolean isRevealFirstLetter() {
        return DifficultySettings.getInstance().isRevealFirstLetter(this);
    }

    /**
     * Descripción corta para la pantalla de bienvenida.
     *
     * @return Por ejemplo "5 intentos por nivel · pista + primera letra".
     */
    public String getDescription() {
        String hint;
        if (isRevealFirstLetter()) {
            hint = "pista + primera letra";
        } else if (isShowHint()) {
            hint = "con pista";
        } else {
            hint = "sin pista";
        }
        return getAttempts() + " intentos por nivel · " + hint;
    }

    /**
     * Convierte el texto que manda el navegador ("FACIL", "normal"...) al enum.
     *
     * @param value Nombre de la dificultad.
     * @return La dificultad, o null si no existe.
     */
    public static Difficulty fromName(String value) {
        if (value == null) {
            return null;
        }
        for (Difficulty d : values()) {
            if (d.name().equalsIgnoreCase(value.trim())) {
                return d;
            }
        }
        return null;
    }
}