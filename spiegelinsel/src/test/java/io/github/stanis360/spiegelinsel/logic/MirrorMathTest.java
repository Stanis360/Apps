package io.github.stanis360.spiegelinsel.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MirrorMathTest {
    /** Die wichtigste Regel der Mod: Bauen und wieder Zerlegen verliert immer etwas. */
    @Test
    void neverReturnsEverything() {
        for (int tier = 1; tier <= MirrorMath.MAX_TIER; tier++) {
            for (int polish = 0; polish <= 5; polish++) {
                assertTrue(MirrorMath.yield(tier, polish, MirrorMath.MAX_RETURN_SETTING) <= MirrorMath.MAX_YIELD);
            }
        }
        assertTrue(MirrorMath.MAX_YIELD < 1);
        assertEquals(0.6, MirrorMath.maxYield(1, 0), 1e-9);
        assertEquals(0.93, MirrorMath.maxYield(5, 5), 1e-9);
    }

    @Test
    void sliderTradesMaterialForShimmer() {
        assertEquals(0, MirrorMath.yield(3, 2, 0), 1e-9);
        assertEquals(3, MirrorMath.shimmerForLoss(3, 0, 0), 1e-9);
        assertTrue(MirrorMath.shimmerForLoss(3, 0.9, 0) < MirrorMath.shimmerForLoss(3, 0.3, 0));
        assertEquals(9, MirrorMath.shimmerForLoss(3, 0, 8), 1e-9);
    }

    @Test
    void everyTierIsClearlyStronger() {
        assertEquals(24, MirrorMath.workPerTick(1, 2, 0, 0) * 1200, 1e-6);
        for (int tier = 2; tier <= MirrorMath.MAX_TIER; tier++) {
            int more = MirrorMath.machineLimit(tier);
            int less = MirrorMath.machineLimit(tier - 1);
            assertTrue(MirrorMath.workPerTick(tier, more, 0, 0) >= 5 * MirrorMath.workPerTick(tier - 1, less, 0, 0));
            assertTrue(MirrorMath.condensePerTick(tier, more, 0, 0) >= 7 * MirrorMath.condensePerTick(tier - 1, less, 0, 0));
            assertTrue(MirrorMath.radius(tier) > MirrorMath.radius(tier - 1));
        }
    }

    @Test
    void tooManyMachinesDoNotHelp() {
        assertEquals(MirrorMath.workPerTick(1, 2, 0, 0), MirrorMath.workPerTick(1, 50, 0, 0));
        assertEquals(MirrorMath.condensePerTick(2, 4, 3, 1), MirrorMath.condensePerTick(2, 99, 3, 1));
    }

    /** Der volle Spiegel schluckt etwa den Strom eines Ewigen Sturms. */
    @Test
    void fullMirrorEatsAStorm() {
        long full = MirrorMath.condensePerTick(5, 12, 8, 4);
        assertTrue(full > 15_000_000 && full < 25_000_000, "Strom: " + full);
    }

    @Test
    void costsAreSensible() {
        assertEquals(1, MirrorMath.repairCost(1));
        assertEquals(32, MirrorMath.repairCost(1561));
        assertEquals(2000, MirrorMath.copyCost(4, 1));
        assertEquals(7500, MirrorMath.copyCost(1, 5));
        assertEquals(80, MirrorMath.energyPerWork(5), 1e-9);
    }
}
