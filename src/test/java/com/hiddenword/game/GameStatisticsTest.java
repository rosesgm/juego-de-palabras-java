/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.hiddenword.game;

import com.hiddenword.enums.Difficulty;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas del patrón Singleton en GameStatistics. */
class GameStatisticsTest {

    @Test
    void siempreDevuelveLaMismaInstancia() {
        assertSame(GameStatistics.getInstance(), GameStatistics.getInstance());
    }

    @Test
    void elConstructorEsPrivadoYLaClaseFinal() throws Exception {
        Constructor<GameStatistics> c = GameStatistics.class.getDeclaredConstructor();
        assertTrue(Modifier.isPrivate(c.getModifiers()));
        assertTrue(Modifier.isFinal(GameStatistics.class.getModifiers()));
    }

    @Test
    void cuentaPartidasPorDificultad() {
        GameStatistics stats = GameStatistics.getInstance();
        int startedBefore = stats.getStarted(Difficulty.DIFICIL);
        int wonBefore = stats.getWon(Difficulty.DIFICIL);
        int lostBefore = stats.getLost(Difficulty.DIFICIL);

        stats.registerStart(Difficulty.DIFICIL);
        stats.registerStart(Difficulty.DIFICIL);
        stats.registerWin(Difficulty.DIFICIL);
        stats.registerLoss(Difficulty.DIFICIL);

        assertEquals(startedBefore + 2, stats.getStarted(Difficulty.DIFICIL));
        assertEquals(wonBefore + 1, stats.getWon(Difficulty.DIFICIL));
        assertEquals(lostBefore + 1, stats.getLost(Difficulty.DIFICIL));
        assertEquals(3, stats.getRows().size());
    }

    @Test
    void variosHilosObtienenLaMismaInstanciaYNoSePierdenConteos() throws Exception {
        GameStatistics stats = GameStatistics.getInstance();
        int before = stats.getStarted(Difficulty.FACIL);
        Set<GameStatistics> instances = ConcurrentHashMap.newKeySet();

        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 1000; i++) {
            pool.submit(() -> {
                instances.add(GameStatistics.getInstance());
                GameStatistics.getInstance().registerStart(Difficulty.FACIL);
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));

        assertEquals(1, instances.size());
        assertEquals(before + 1000, stats.getStarted(Difficulty.FACIL));
    }
}