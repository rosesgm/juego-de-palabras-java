package com.hiddenword.game;

import com.hiddenword.enums.Difficulty;

import java.io.Serializable;

/**
 * Partida en curso de un jugador. Se guarda en la sesión del servidor
 * (no en el navegador), así que el jugador no puede cambiar la dificultad
 * ni recuperar intentos desde la consola a mitad del juego.
 *
 * La dificultad es final: solo se elige al crear la partida.
 */
public class GameState implements Serializable {

    /** Nombre del atributo en la HttpSession. */
    public static final String SESSION_KEY = "partida";

    private static final long serialVersionUID = 1L;

    private final Difficulty difficulty;
    private int currentLevel;
    private int attemptsLeft;
    private boolean finished;

    /**
     * Crea una partida nueva.
     *
     * @param difficulty Dificultad elegida.
     * @param firstLevel Número del primer nivel.
     */
    public GameState(Difficulty difficulty, int firstLevel) {
        if (difficulty == null) {
            throw new IllegalArgumentException("La dificultad es obligatoria");
        }
        this.difficulty = difficulty;
        this.currentLevel = firstLevel;
        this.attemptsLeft = difficulty.getAttempts();
        this.finished = false;
    }

    /**
     * Pasa al siguiente nivel y recupera todos los intentos.
     *
     * @param nextLevel Número del siguiente nivel.
     */
    public void advanceTo(int nextLevel) {
        this.currentLevel = nextLevel;
        this.attemptsLeft = difficulty.getAttempts();
    }

    /**
     * Resta un intento por respuesta incorrecta.
     *
     * @return Intentos que quedan.
     */
    public int registerWrongAnswer() {
        if (attemptsLeft > 0) {
            attemptsLeft--;
        }
        return attemptsLeft;
    }

    /** true si ya no le quedan intentos en el nivel actual. */
    public boolean isOutOfAttempts() {
        return attemptsLeft <= 0;
    }

    /** Marca la partida como ganada. */
    public void markFinished() {
        this.finished = true;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getCurrentLevel() {
        return currentLevel;
    }

    public int getAttemptsLeft() {
        return attemptsLeft;
    }

    public boolean isFinished() {
        return finished;
    }
}
