package io.github.stanis360.waldriese.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GiantMathTest {
    @Test
    void stagesFollowGrowth() {
        for (int stage = 0; stage < GiantMath.STAGES; stage++) {
            assertEquals(stage, GiantMath.stage(GiantMath.growthFor(stage)));
            if (stage > 0) {
                assertEquals(stage - 1, GiantMath.stage(GiantMath.growthFor(stage) - 1));
            }
        }
        assertEquals(GiantMath.STAGES - 1, GiantMath.stage(Integer.MAX_VALUE));
    }

    @Test
    void everythingImprovesWithSize() {
        for (int stage = 1; stage < GiantMath.STAGES; stage++) {
            assertTrue(GiantMath.scale(stage) > GiantMath.scale(stage - 1));
            assertTrue(GiantMath.speed(stage, 0) > GiantMath.speed(stage - 1, 0));
            assertTrue(GiantMath.capacity(stage) > GiantMath.capacity(stage - 1));
            assertTrue(GiantMath.pullTicks(stage, 0) < GiantMath.pullTicks(stage - 1, 0));
            assertTrue(GiantMath.soil(stage, 0) > GiantMath.soil(stage - 1, 0));
            assertTrue(GiantMath.herdRoom(stage) > GiantMath.herdRoom(stage - 1));
        }
    }

    @Test
    void roomMatchesStage() {
        for (int place = 0; place < GiantMath.HERD; place++) {
            int stage = GiantMath.stageForRoom(place);
            assertTrue(GiantMath.herdRoom(stage) > place);
            assertTrue(stage == 0 || GiantMath.herdRoom(stage - 1) <= place);
        }
    }
}
