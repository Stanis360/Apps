package io.github.stanis360.inselfang.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class FangMathTest {
    @Test
    void threeEqualIslandsMakeTheNextSize() {
        for (int size = 1; size < FangMath.MAX_SIZE; size++) {
            assertEquals(size, FangMath.level(FangMath.mass(size)));
            assertEquals(size, FangMath.level(FangMath.mass(size) * 3 - 1));
            assertEquals(FangMath.mass(size + 1), FangMath.mass(size) * 3);
            assertTrue(FangMath.radius(size + 1) > FangMath.radius(size));
        }
        assertEquals(4, FangMath.size(FangMath.mass(6), 4));
        assertEquals(0.5, FangMath.levelProgress(18), 1e-9);
    }

    @Test
    void rarityChancesAlwaysAddUp() {
        for (int lenses = 0; lenses <= 4; lenses++) {
            for (int percent = 0; percent <= 100; percent += 25) {
                double[] chances = FangMath.rarityChances(lenses, percent);
                assertEquals(1, Arrays.stream(chances).sum(), 1e-9);
                assertTrue(Arrays.stream(chances).allMatch(c -> c > 0));
            }
        }
    }

    @Test
    void theWinchOnlyOffersWhatItCanHold() {
        for (int tier = 1; tier <= FangMath.MAX_TIER; tier++) {
            for (double roll = 0; roll < 1; roll += 0.01) {
                int size = FangMath.pickSize(tier, roll);
                assertTrue(size >= 1 && size <= tier);
            }
        }
    }

    @Test
    void powerAndDrumsMakeItFaster() {
        double plain = FangMath.pullSpeed(1, 1, 0, false);
        assertEquals(3 * plain, FangMath.pullSpeed(1, 1, 0, true), 1e-12);
        assertTrue(FangMath.pullSpeed(1, 2, 0, false) > plain);
        assertTrue(1 / plain <= 20 * 60);
        assertTrue(1 / FangMath.pullSpeed(6, 6, 16, true) < 20 * 20);
    }

    @Test
    void yieldGrowsWithEveryUpgrade() {
        double base = FangMath.yieldPerMinute(1, 1, 0, 0, 1);
        assertTrue(FangMath.yieldPerMinute(3, 1, 0, 0, 1) > base);
        assertTrue(FangMath.yieldPerMinute(1, 1.5, 0, 0, 1) > base);
        assertEquals(1.5 * base, FangMath.yieldPerMinute(1, 1, 1, 0, 1), 1e-9);
        assertTrue(FangMath.yieldPerMinute(1, 1, 0, 13, 1) > 2 * base);
    }

    @Test
    void levelsBeyondTheLargestSizeStayWorthwhileButTame() {
        double full = FangMath.yieldPerMinute(FangMath.mass(6), 1, 0, 0, 1);
        double next = FangMath.yieldPerMinute(FangMath.mass(7), 1, 0, 0, 1);
        assertTrue(next > 1.2 * full && next < 1.3 * full);
        // Ein ganzer Tag Steuermann mit allem Drum und Dran bleibt in der Größenordnung eines Sonnensystems.
        double day = FangMath.yieldPerMinute(8_000_000, Rarity.LEGENDARY.yield, 8, 13, 1.25);
        assertTrue(day > 300_000 && day < 1_000_000, "Ertrag nach einem Tag: " + day);
    }
}
