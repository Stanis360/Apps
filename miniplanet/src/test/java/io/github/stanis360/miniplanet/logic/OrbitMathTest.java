package io.github.stanis360.miniplanet.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OrbitMathTest {
    private static final int[] STARS = {0, 0, 0, 96};

    @Test
    void fullStarShellAtMaximum() {
        assertEquals(2_000_000, OrbitMath.shellPower(STARS, 100, 100, 5, 0, false), 1);
        assertEquals(10_000_000, OrbitMath.shellPower(STARS, 100, 100, 5, 8, false), 1);
        assertEquals(5_000_000, OrbitMath.shellPower(STARS, 100, 100, 5, 8, true), 1);
    }

    @Test
    void bestPlatesCountFirstAndOnly96Fit() {
        double mixed = OrbitMath.shellPower(new int[] {96, 0, 0, 96}, 100, 100, 5, 0, false);
        assertEquals(OrbitMath.shellPower(STARS, 100, 100, 5, 0, false), mixed, 1e-6);
        assertEquals(1, OrbitMath.shellCover(300, 100));
    }

    @Test
    void fourCoolersAreEnoughForAClosedShell() {
        assertTrue(OrbitMath.shellTargetHeat(1, 100, 0) > OrbitMath.OVERHEAT);
        assertTrue(OrbitMath.shellTargetHeat(1, 100, 4) < OrbitMath.OVERHEAT);
        assertEquals(0, OrbitMath.shellTargetHeat(0, 100, 4));
    }

    @Test
    void everythingGrowsWithLevels() {
        for (int level = 1; level < OrbitMath.MAX_MOON_LEVEL; level++) {
            assertTrue(OrbitMath.moonGrowthCost(level + 1) > OrbitMath.moonGrowthCost(level) || level + 1 == OrbitMath.MAX_MOON_LEVEL);
            assertTrue(OrbitMath.moonRollsPerSecond(level + 1, 0) > OrbitMath.moonRollsPerSecond(level, 0));
        }
        for (int nova = 0; nova < OrbitMath.MAX_NOVA; nova++) {
            assertTrue(OrbitMath.novaLoot(nova + 1) > OrbitMath.novaLoot(nova));
            assertTrue(OrbitMath.novaRemnants(nova + 1) > OrbitMath.novaRemnants(nova));
        }
    }
}
