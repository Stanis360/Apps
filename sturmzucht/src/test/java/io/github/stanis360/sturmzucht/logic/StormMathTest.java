package io.github.stanis360.sturmzucht.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StormMathTest {
    @Test
    void heartLimitsTheSize() {
        assertEquals(20, StormMath.targetSize(1, 100, 100));
        assertEquals(100, StormMath.targetSize(5, 100, 100));
        assertEquals(50, StormMath.targetSize(5, 50, 50), 1e-9);
        assertEquals(0, StormMath.targetSize(5, 0, 100));
    }

    @Test
    void stagesStartRightAfterTheOldOne() {
        assertEquals(0, StormMath.stage(0));
        assertEquals(1, StormMath.stage(0.1));
        assertEquals(1, StormMath.stage(20));
        assertEquals(2, StormMath.stage(20.1));
        assertEquals(5, StormMath.stage(100));
    }

    @Test
    void powerRisesFromCoalGeneratorToEndgame() {
        assertEquals(80, StormMath.energyPerTick(20, 1, 0, 0), 1e-6);
        assertEquals(120_000, StormMath.energyPerTick(100, 1, 0, 0), 1e-6);
        double max = StormMath.energyPerTick(100, StormMath.maxDust(), 8, 8);
        assertTrue(max > 15e6 && max < 25e6, "Maximum: " + max);
        double before = 0;
        for (double size = 1; size <= 100; size += 0.5) {
            double now = StormMath.energyPerTick(size, 0, 0, 0);
            assertTrue(now > before, "Strom fällt bei Größe " + size);
            before = now;
        }
    }

    @Test
    void heatMakesManyStrikesAndWaterStrongOnes() {
        double balanced = StormMath.strikesPerSecond(50, 50, 50, 0);
        assertEquals(2, balanced, 1e-9);
        assertTrue(StormMath.strikesPerSecond(50, 25, 100, 0) > balanced);
        assertTrue(StormMath.strikesPerSecond(50, 100, 25, 0) < balanced);
    }

    @Test
    void savingNeverMakesItFree() {
        assertTrue(StormMath.upkeep(100, 5) > 0);
        assertEquals(0.25, StormMath.upkeep(20, 0), 1e-9);
        assertEquals(1, StormMath.upkeep(40, 0), 1e-9);
    }
}
