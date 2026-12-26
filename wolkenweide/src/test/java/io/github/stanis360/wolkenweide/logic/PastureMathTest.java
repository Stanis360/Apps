package io.github.stanis360.wolkenweide.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PastureMathTest {
    @Test
    void everyStageIsBetterThanTheOneBefore() {
        for (int tier = 2; tier <= PastureMath.MAX_TIER; tier++) {
            assertTrue(PastureMath.places(tier) > PastureMath.places(tier - 1));
            assertTrue(PastureMath.speed(tier) > PastureMath.speed(tier - 1));
            assertTrue(PastureMath.decorPlaces(tier) > PastureMath.decorPlaces(tier - 1));
            assertTrue(PastureMath.radius(tier) > PastureMath.radius(tier - 1));
            assertTrue(PastureMath.shown(tier) <= PastureMath.places(tier));
        }
    }

    @Test
    void moodAddsUp() {
        assertEquals(1, PastureMath.mood(1, false, false, false));
        assertEquals(2, PastureMath.mood(1, true, false, false));
        assertEquals(1.75 * 2 * 1.5, PastureMath.mood(PastureMath.COMPANY, true, true, true), 1e-9);
    }

    /** Von ganz unten bis ganz oben wächst der Ertrag auf das Mehrhundertfache. */
    @Test
    void pastureScales() {
        double start = PastureMath.places(1) * PastureMath.speed(1);
        double end = PastureMath.places(5) * PastureMath.speed(5) * PastureMath.mood(96, true, true, true);
        assertTrue(end / start > 300, "Faktor " + end / start);
    }

    @Test
    void feedLastsAWhile() {
        for (int tier = 1; tier <= PastureMath.MAX_TIER; tier++) {
            double minutes = PastureMath.feedCapacity(tier) / (PastureMath.hunger(PastureMath.places(tier), tier) * 60);
            assertTrue(minutes > 20, "Stufe " + tier + ": " + minutes);
        }
    }

    @Test
    void birthsNeedAPair() {
        assertEquals(0, PastureMath.births(1, 1, false));
        assertTrue(PastureMath.births(8, 1, false) > PastureMath.births(2, 1, false));
        assertEquals(2 * PastureMath.births(6, 3, false), PastureMath.births(6, 3, true), 1e-9);
    }
}
