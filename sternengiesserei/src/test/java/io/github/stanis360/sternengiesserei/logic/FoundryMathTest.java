package io.github.stanis360.sternengiesserei.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

class FoundryMathTest {
    @Test
    void sharesEvenly() {
        assertArrayEquals(new int[] {5, 5}, FoundryMath.share(10, new int[] {90, 90}));
        assertArrayEquals(new int[] {2, 8}, FoundryMath.share(10, new int[] {2, 90}));
        assertArrayEquals(new int[] {1, 1, 0}, FoundryMath.share(2, new int[] {9, 9, 9}));
        assertArrayEquals(new int[] {3}, FoundryMath.share(10, new int[] {3}));
        assertArrayEquals(new int[0], FoundryMath.share(10, new int[0]));
    }

    @Test
    void sharingNeverLosesOrInventsMetal() {
        Random random = new Random(4);
        for (int run = 0; run < 5000; run++) {
            int[] room = random.ints(1 + random.nextInt(12), 0, 900).toArray();
            int total = random.nextInt(5000);
            int[] share = FoundryMath.share(total, room);
            assertEquals(Math.min(total, Arrays.stream(room).sum()), Arrays.stream(share).sum());
            for (int i = 0; i < room.length; i++) {
                assertTrue(share[i] >= 0 && share[i] <= room[i]);
            }
        }
    }

    @Test
    void everyLevelIsBetter() {
        for (int level = 1; level < FoundryMath.MAX_LEVEL; level++) {
            assertTrue(FoundryMath.speed(level + 1, 0, 0) >= 4 * FoundryMath.speed(level, 0, 0));
            assertTrue(FoundryMath.yield(level + 1, false) > FoundryMath.yield(level, false));
            assertTrue(FoundryMath.fuel(level + 1) < FoundryMath.fuel(level));
            assertTrue(FoundryMath.tap(level) * 20 >= FoundryMath.speed(level, FoundryMath.MAX_BELLOWS, 0) * FoundryMath.yield(level, true) / 3);
        }
    }

    /** Acht Rohmetalle lassen sich mit Mekanism zu einem Erzblock pressen, daraus darf nie mehr werden. */
    @Test
    void pressingOreNeverPaysOff() {
        assertTrue(2 * FoundryMath.yield(FoundryMath.MAX_LEVEL, true) <= 8 * FoundryMath.INGOT);
    }

    /** Der kleinste Tiegel muss den Ausbau fassen können. */
    @Test
    void upgradesFitIntoTheSmallestCrucible() {
        for (int level = 1; level < FoundryMath.MAX_LEVEL; level++) {
            assertTrue(FoundryMath.upgradeCost(level) <= FoundryMath.capacity(level, 1));
        }
    }
}
