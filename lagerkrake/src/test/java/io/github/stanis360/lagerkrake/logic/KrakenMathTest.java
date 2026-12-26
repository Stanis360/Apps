package io.github.stanis360.lagerkrake.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class KrakenMathTest {
    @Test
    void growsExactlyAtTheThreshold() {
        assertEquals(1, KrakenMath.stage(0));
        for (int stage = 2; stage <= KrakenMath.MAX_STAGE; stage++) {
            assertEquals(stage - 1, KrakenMath.stage(KrakenMath.foodFor(stage) - 0.1));
            assertEquals(stage, KrakenMath.stage(KrakenMath.foodFor(stage)));
        }
        assertEquals(KrakenMath.MAX_STAGE, KrakenMath.stage(1e9));
    }

    @Test
    void everyStageIsBetter() {
        for (int stage = 2; stage <= KrakenMath.MAX_STAGE; stage++) {
            assertTrue(KrakenMath.arms(stage) > KrakenMath.arms(stage - 1));
            assertTrue(KrakenMath.boxes(stage) > KrakenMath.boxes(stage - 1));
            assertTrue(KrakenMath.reach(stage) > KrakenMath.reach(stage - 1));
            assertTrue(KrakenMath.craftTicks(stage, 1) < KrakenMath.craftTicks(stage - 1, 1));
        }
        assertEquals(1, KrakenMath.craftTicks(4, 1000));
    }
}
