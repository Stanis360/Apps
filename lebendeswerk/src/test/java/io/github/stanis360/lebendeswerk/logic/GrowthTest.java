package io.github.stanis360.lebendeswerk.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class GrowthTest {
    @Test
    void neverTouchesTheReserve() {
        Growth growth = new Growth();
        assertEquals(0, growth.bite(Long.MAX_VALUE), "Aus, bis man es einschaltet");
        growth.nextLimit();
        assertEquals(10_000, growth.limit());
        assertEquals(0, growth.bite(10_000));
        assertEquals(1, growth.bite(10_001));
        for (long stored = 5_000_000, left = stored; growth.bite(stored) > 0; left = stored) {
            stored -= growth.bite(stored);
            assertTrue(stored >= 10_000 && stored < left);
        }
    }

    @Test
    void manyKindsBeatOneAndThereIsNoEnd() {
        Growth one = new Growth();
        one.eat("stein", 50_000_000);
        Growth many = new Growth();
        for (int i = 0; i < 50; i++) {
            many.eat("sorte" + i, 1_000_000);
        }
        assertTrue(many.level() > 4 * one.level(), many.level() + " gegen " + one.level());
        int last = many.level();
        for (int i = 0; i < 50; i++) {
            many.eat("sorte" + i, 1_000_000_000);
        }
        assertTrue(many.level() > last);
    }

    @Test
    void levelsMatchTheirPrice() {
        Growth growth = new Growth();
        growth.eat("a", 999);
        assertEquals(0, growth.level());
        growth.eat("a", 2);
        assertEquals(1, growth.level());
        for (int i = 0; i < 3000; i++) {
            growth.eat("b" + i, 7919);
            Growth.View view = growth.view();
            assertTrue(view.progress() >= 0 && view.progress() < 1, "Fortschritt " + view.progress());
        }
    }

    @Test
    void levelsCanBeSpentTakenBackAndSaved() {
        Growth growth = new Growth();
        growth.eat("a", 5_000);
        growth.eat("b", 5_000);
        int level = growth.level();
        assertTrue(level >= 2);
        for (int i = 0; i < level; i++) {
            assertTrue(growth.spend(Growth.Branch.YIELD, true));
        }
        assertFalse(growth.spend(Growth.Branch.PACE, true));
        assertFalse(growth.spend(Growth.Branch.PACE, false));
        assertTrue(growth.spend(Growth.Branch.YIELD, false));
        assertTrue(growth.spend(Growth.Branch.PACE, true));
        growth.nextLimit();
        Growth copy = new Growth();
        copy.load(Map.copyOf(growth.eaten), growth.saved());
        assertEquals(level, copy.level());
        assertEquals(growth.limit(), copy.limit());
        assertArrayEquals(growth.view().spent(), copy.view().spent());
    }

    @Test
    void oreNeverBecomesALoop() {
        // Höchstens 7,5 Staub je Erzblock ohne Überfluss, aus 8 baut Mekanism wieder einen.
        assertTrue(7.5 * (1 + Growth.oreYield(Integer.MAX_VALUE / 2)) < 8);
        assertTrue(15 * (1 + Growth.oreYield(Integer.MAX_VALUE / 2)) < 16);
        assertTrue(Growth.yield(1_000_000) < 1);
    }
}
