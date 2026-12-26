package io.github.stanis360.lebendeswerkzeug.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LifeMathTest {
    @Test
    void everyStageIsBetter() {
        for (int s = 2; s <= LifeMath.STAGES; s++) {
            assertTrue(LifeMath.maxFood(s) > LifeMath.maxFood(s - 1));
            assertTrue(LifeMath.damage(s) > LifeMath.damage(s - 1));
            assertTrue(LifeMath.speed(s, false, false, false) > LifeMath.speed(s - 1, false, false, false));
            assertTrue(LifeMath.maxBuds(s) > LifeMath.maxBuds(s - 1));
            assertTrue(LifeMath.interval(s) < LifeMath.interval(s - 1));
        }
        assertEquals(0, LifeMath.growthNeeded(LifeMath.STAGES));
    }

    @Test
    void biteNeverWastesMoreThanOnePiece() {
        assertEquals(0, LifeMath.bites(500, 500, 80, 64));
        assertEquals(1, LifeMath.bites(499, 500, 80, 64));
        assertEquals(5, LifeMath.bites(100, 500, 80, 64));
        assertEquals(3, LifeMath.bites(0, 500, 80, 3));
    }

    @Test
    void talentsLearnInOrderAndRespectTheCap() {
        for (Talent talent : Talent.values()) {
            assertEquals(0, talent.level(talent.needed(1) - 1, 5));
            assertEquals(1, talent.level(talent.needed(1), 1));
            assertEquals(1, talent.level(talent.needed(3), 1));
            assertEquals(2, talent.level(talent.needed(3), 3));
            assertEquals(3, talent.level(talent.needed(3), 4));
        }
    }

    @Test
    void threeTraitsPerStage() {
        assertEquals(LifeMath.STAGES * Trait.PER_STAGE, Trait.values().length);
        assertEquals(1, Trait.QUICK.stage());
        assertEquals(5, Trait.TUNNEL.stage());
        assertTrue(Trait.EVERGREEN.bit() < 31);
    }
}
