/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.hiddenword.game;
import com.hiddenword.enums.Difficulty;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 *
 * @author rosagabriela
 */
public final class GameStatistics {

    /** Contadores de una dificultad. */
    private static final class Counters {
        final AtomicInteger started = new AtomicInteger();
        final AtomicInteger won = new AtomicInteger();
        final AtomicInteger lost = new AtomicInteger();
    }

    /** La JVM crea INSTANCE la primera vez que se usa Holder. */
    private static final class Holder {
        private static final GameStatistics INSTANCE = new GameStatistics();
    }

    private final Map<Difficulty, Counters> counters = new EnumMap<>(Difficulty.class);
    private final LocalDateTime since;

    /** Constructor privado: la única forma de obtener el objeto es getInstance(). */
    private GameStatistics() {
        for (Difficulty d : Difficulty.values()) {
            counters.put(d, new Counters());
        }
        since = LocalDateTime.now();
    }

    /**
     * Punto de acceso global a la única instancia.
     *
     * @return Siempre el mismo objeto.
     */
    public static GameStatistics getInstance() {
        return Holder.INSTANCE;
    }

    /** Se llama cuando un jugador comienza una partida. */
    public void registerStart(Difficulty difficulty) {
        counters.get(difficulty).started.incrementAndGet();
    }

    /** Se llama cuando un jugador gana la partida. */
    public void registerWin(Difficulty difficulty) {
        counters.get(difficulty).won.incrementAndGet();
    }

    /** Se llama cuando un jugador se queda sin intentos. */
    public void registerLoss(Difficulty difficulty) {
        counters.get(difficulty).lost.incrementAndGet();
    }

    public int getStarted(Difficulty difficulty) {
        return counters.get(difficulty).started.get();
    }

    public int getWon(Difficulty difficulty) {
        return counters.get(difficulty).won.get();
    }

    public int getLost(Difficulty difficulty) {
        return counters.get(difficulty).lost.get();
    }

    /** Fecha y hora en que se creó la instancia (inicio del conteo). */
    public LocalDateTime getSince() {
        return since;
    }

    /** Una fila por dificultad, lista para mostrarse en el panel de administrador. */
    public List<Row> getRows() {
        List<Row> rows = new ArrayList<>();
        for (Difficulty d : Difficulty.values()) {
            rows.add(new Row(d.getLabel(), getStarted(d), getWon(d), getLost(d)));
        }
        return rows;
    }

    /** Fila de la tabla de estadísticas (con getters para Thymeleaf). */
    public static final class Row {
        private final String difficulty;
        private final int started;
        private final int won;
        private final int lost;

        Row(String difficulty, int started, int won, int lost) {
            this.difficulty = difficulty;
            this.started = started;
            this.won = won;
            this.lost = lost;
        }

        public String getDifficulty() { return difficulty; }
        public int getStarted() { return started; }
        public int getWon() { return won; }
        public int getLost() { return lost; }

        /** Partidas que siguen en curso o que se abandonaron. */
        public int getInProgress() {
            return Math.max(0, started - won - lost);
        }
    }
}