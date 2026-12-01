package com.hiddenword.enums;

/**
 * Dificultades del juego. El jugador elige una al comenzar la partida
 * y queda fija hasta que la partida termina (gana, pierde o cierra sesión).
 *
 * Para ajustar el balance del juego basta con cambiar los valores de aquí.
 */
public enum Difficulty {

    /** 5 intentos por nivel, pista y además se revela la primera letra. */
    FACIL("Fácil", 5, true, true),

    /** 3 intentos por nivel y pista (así funcionaba el juego original). */
    NORMAL("Normal", 3, true, false),

    /** 2 intentos por nivel y sin pista: solo la imagen. */
    DIFICIL("Difícil", 2, false, false);

    private final String label;
    private final int attempts;
    private final boolean showHint;
    private final boolean revealFirstLetter;

    Difficulty(String label, int attempts, boolean showHint, boolean revealFirstLetter) {
        this.label = label;
        this.attempts = attempts;
        this.showHint = showHint;
        this.revealFirstLetter = revealFirstLetter;
    }

    /** Nombre para mostrar en pantalla. */
    public String getLabel() {
        return label;
    }

    /** Intentos que tiene el jugador en cada nivel. */
    public int getAttempts() {
        return attempts;
    }

    /** Si se muestra la pista que configuró el admin. */
    public boolean isShowHint() {
        return showHint;
    }

    /** Si se revela la primera letra y el largo de la palabra. */
    public boolean isRevealFirstLetter() {
        return revealFirstLetter;
    }

    /**
     * Descripción corta para la pantalla de bienvenida.
     *
     * @return Por ejemplo "5 intentos por nivel · pista + primera letra".
     */
    public String getDescription() {
        String hint;
        if (revealFirstLetter) {
            hint = "pista + primera letra";
        } else if (showHint) {
            hint = "con pista";
        } else {
            hint = "sin pista";
        }
        return attempts + " intentos por nivel · " + hint;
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
