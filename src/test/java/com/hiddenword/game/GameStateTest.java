package com.hiddenword.game;

import com.hiddenword.enums.Difficulty;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de la lógica de la partida y las dificultades (sin Spring ni base de datos).
 */
class GameStateTest {

    @Test
    void cadaDificultadTieneSusIntentos() {
        assertEquals(5, new GameState(Difficulty.FACIL, 1).getAttemptsLeft());
        assertEquals(3, new GameState(Difficulty.NORMAL, 1).getAttemptsLeft());
        assertEquals(2, new GameState(Difficulty.DIFICIL, 1).getAttemptsLeft());
    }

    @Test
    void pierdeAlAcabarseLosIntentos() {
        GameState partida = new GameState(Difficulty.DIFICIL, 1);
        assertEquals(1, partida.registerWrongAnswer());
        assertFalse(partida.isOutOfAttempts());
        assertEquals(0, partida.registerWrongAnswer());
        assertTrue(partida.isOutOfAttempts());
        // No baja de cero
        assertEquals(0, partida.registerWrongAnswer());
    }

    @Test
    void alAvanzarRecuperaIntentosYConservaLaDificultad() {
        GameState partida = new GameState(Difficulty.NORMAL, 1);
        partida.registerWrongAnswer();
        partida.advanceTo(2);
        assertEquals(2, partida.getCurrentLevel());
        assertEquals(3, partida.getAttemptsLeft());
        assertEquals(Difficulty.NORMAL, partida.getDifficulty());
    }

    @Test
    void ganar() {
        GameState partida = new GameState(Difficulty.FACIL, 1);
        assertFalse(partida.isFinished());
        partida.markFinished();
        assertTrue(partida.isFinished());
    }

    @Test
    void requiereDificultad() {
        assertThrows(IllegalArgumentException.class, () -> new GameState(null, 1));
    }

    @Test
    void leeLaDificultadQueMandaElNavegador() {
        assertEquals(Difficulty.FACIL, Difficulty.fromName("facil"));
        assertEquals(Difficulty.DIFICIL, Difficulty.fromName(" DIFICIL "));
        assertNull(Difficulty.fromName("imposible"));
        assertNull(Difficulty.fromName(null));
    }

    @Test
    void reglasDeCadaDificultad() {
        assertTrue(Difficulty.FACIL.isShowHint());
        assertTrue(Difficulty.FACIL.isRevealFirstLetter());
        assertTrue(Difficulty.NORMAL.isShowHint());
        assertFalse(Difficulty.NORMAL.isRevealFirstLetter());
        assertFalse(Difficulty.DIFICIL.isShowHint());
        assertEquals("2 intentos por nivel · sin pista", Difficulty.DIFICIL.getDescription());
    }
}
