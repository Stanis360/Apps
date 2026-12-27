package io.github.stanis360.albtraumfaenger.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class DreamMathTest {
    @Test
    void biggerNetsReachDeeperAndHoldMore() {
        for (int tier = 2; tier <= DreamMath.MAX_TIER; tier++) {
            assertTrue(DreamMath.maxDepth(tier) > DreamMath.maxDepth(tier - 1));
            assertTrue(DreamMath.fearSlots(tier) >= DreamMath.fearSlots(tier - 1));
            assertTrue(DreamMath.ringRadius(tier) > DreamMath.ringRadius(tier - 1));
        }
        assertEquals(DreamMath.MAX_FEARS, DreamMath.fearSlots(DreamMath.MAX_TIER));
    }

    @Test
    void depthMakesEverythingHarderAndRicher() {
        for (int depth = 2; depth <= 100; depth++) {
            assertTrue(DreamMath.fearCost(depth) >= DreamMath.fearCost(depth - 1));
            assertTrue(DreamMath.health(depth, 1) >= DreamMath.health(depth - 1, 1));
            assertTrue(DreamMath.pause(depth) <= DreamMath.pause(depth - 1));
            assertTrue(DreamMath.orbSpeed(depth) > DreamMath.orbSpeed(depth - 1));
            assertTrue(DreamMath.shards(depth, 1, 1) >= DreamMath.shards(depth - 1, 1, 1));
        }
    }

    @Test
    void theDeepestDreamStillFitsOneStackOfFear() {
        assertTrue(DreamMath.fearCost(DreamMath.maxDepth(DreamMath.MAX_TIER)) <= 64);
    }

    @Test
    void firstDreamsGiveNoPearls() {
        assertEquals(0, DreamMath.pearls(DreamMath.PEARL_DEPTH - 1, 1));
        assertEquals(1, DreamMath.pearls(DreamMath.PEARL_DEPTH, 1));
        assertEquals(7, DreamMath.pearls(100, 3));
    }

    @Test
    void stayingAwakeAtMostDoubles() {
        assertEquals(1, DreamMath.tired(0));
        assertEquals(1.2, DreamMath.tired(24000), 1e-9);
        assertEquals(2, DreamMath.tired(24000L * 1000), 1e-9);
    }

    @Test
    void packedFearsSurviveTheTrip() {
        for (Fear a : Fear.values()) {
            assertEquals(List.of(a), Fear.unpack(Fear.pack(List.of(a))));
            for (Fear b : Fear.values()) {
                for (Fear c : Fear.values()) {
                    assertEquals(List.of(a, b, c), Fear.unpack(Fear.pack(List.of(a, b, c))));
                }
            }
        }
        assertEquals(List.of(), Fear.unpack(0));
    }
}
