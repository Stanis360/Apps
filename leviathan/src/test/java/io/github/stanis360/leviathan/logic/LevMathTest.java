package io.github.stanis360.leviathan.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LevMathTest {
    @Test
    void chainsReachDeeper() {
        assertEquals(2, LevMath.deepestZone(1));
        assertEquals(LevMath.ZONES, LevMath.deepestZone(LevMath.MAX_TIER));
        for (int zone = 2; zone <= LevMath.ZONES; zone++) {
            assertTrue(LevMath.depth(zone) > LevMath.depth(zone - 1));
            assertTrue(LevMath.catchOres(zone, 1, false, 0) > LevMath.catchOres(zone - 1, 1, false, 0));
            assertTrue(LevMath.dockRate(zone, 1, 0, 0, 0, 0) > LevMath.dockRate(zone - 1, 1, 0, 0, 0, 0));
        }
    }

    @Test
    void appetiteStaysPositive() {
        assertTrue(LevMath.appetite(1, 1, LevMath.MAX_GENE, 4) > 0);
        assertTrue(LevMath.appetite(7, 10, LevMath.MAX_GENE, 4) < LevMath.appetite(7, 10, 0, 0));
    }

    @Test
    void moltingPaysOff() {
        assertTrue(LevMath.dockRate(5, 10, 0, 1, 0, 0) > LevMath.dockRate(5, 10, 0, 0, 0, 0));
        assertTrue(LevMath.elderScales(0) >= 2, "Eine Häutung muss für die letzte Kette reichen");
    }

    @Test
    void genesImproveOverTime() {
        double sum = 0;
        for (int i = 0; i < 1000; i++) {
            sum += LevMath.inherit(4, 5, i / 1000.0);
        }
        assertTrue(sum / 1000 > 5.2);
        assertEquals(LevMath.MAX_GENE, LevMath.inherit(10, 10, 0));
        assertEquals(0, LevMath.inherit(0, 0, 0.99));
    }
}
