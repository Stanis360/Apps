package io.github.stanis360.schwarzesloch.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HoleMathTest {
    private static double energyPerTick(int stage, int orbits, int nearness, int pull, int saving, int twins) {
        return orbits * HoleMath.killsPerTick(stage, nearness, pull, twins) * HoleMath.energyPerKill(stage, 20, false, nearness, saving);
    }

    @Test
    void stageNeedsMassAndRing() {
        assertEquals(0, HoleMath.stage(63, 5));
        assertEquals(1, HoleMath.stage(64, 5));
        assertEquals(1, HoleMath.stage(1_000_000, 1));
        assertEquals(5, HoleMath.stage(1_000_000, 5));
    }

    @Test
    void everyRingReachesItsOwnStage() {
        for (int tier = 1; tier <= HoleMath.MAX_STAGE; tier++) {
            assertEquals(tier, HoleMath.stage(HoleMath.massCapacity(tier), tier));
        }
    }

    @Test
    void firstHoleRunsOnTheFirstLittleStorm() {
        double use = energyPerTick(1, 1, 0, 0, 0, 0);
        assertTrue(use > 2 && use < 40, "Verbrauch: " + use);
    }

    @Test
    void fullQuasarFitsTheEternalStorm() {
        double use = energyPerTick(5, 9, 100, 8, 5, 4);
        assertTrue(use > 2_000_000 && use < 20_000_000, "Verbrauch: " + use);
    }

    @Test
    void energyStorageHoldsAWhileOfFullPower() {
        for (int stage = 1; stage <= HoleMath.MAX_STAGE; stage++) {
            double use = energyPerTick(stage, HoleMath.orbits(stage), 100, 8, 0, 4);
            assertTrue(HoleMath.energyCapacity(stage) > use * 20, "Stufe " + stage + " braucht " + use);
        }
    }

    @Test
    void beingCloserIsFasterButLessEfficient() {
        assertEquals(4, HoleMath.killsPerTick(3, 100, 0, 0) / HoleMath.killsPerTick(3, 0, 0, 0), 1e-9);
        assertEquals(4, HoleMath.energyPerKill(3, 20, false, 100, 0) / HoleMath.energyPerKill(3, 20, false, 0, 0), 1e-9);
    }

    @Test
    void strongMobsNeedBigHoles() {
        assertEquals(1, HoleMath.stageFor(20));
        assertEquals(2, HoleMath.stageFor(40));
        assertEquals(3, HoleMath.stageFor(100));
        assertEquals(4, HoleMath.stageFor(300));
        assertEquals(5, HoleMath.stageFor(500));
    }

    @Test
    void shadowLevels() {
        assertEquals(1, HoleMath.level(9));
        assertEquals(2, HoleMath.level(10));
        assertEquals(3, HoleMath.level(40));
        assertEquals(HoleMath.MAX_LEVEL, HoleMath.level(HoleMath.killsForLevel(HoleMath.MAX_LEVEL)));
        assertEquals(HoleMath.MAX_LEVEL, HoleMath.level(Long.MAX_VALUE));
        assertEquals(2.8, HoleMath.lootFactor(HoleMath.MAX_LEVEL), 1e-9);
    }

    /** Eine Umlaufbahn zieht immer gleich viel Strom, egal wie stark der Mob ist. */
    @Test
    void strongMobsTakeLongerButDrawTheSamePower() {
        double zombie = HoleMath.energyPerKill(4, 20, false, 0, 0) / HoleMath.effort(20, false);
        assertEquals(zombie, HoleMath.energyPerKill(4, 300, true, 0, 0) / HoleMath.effort(300, true), 1e-6);
        assertEquals(150, HoleMath.effort(300, true), 1e-9);
        assertEquals(1, HoleMath.effort(4, false), 1e-9);
    }
}
