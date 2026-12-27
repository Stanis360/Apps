package io.github.stanis360.schleichrohre.line;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SplitTest {
    private static int[] fill(int amount, int first, int[] room, int expectedRest) {
        int[] got = new int[room.length];
        int rest = Split.evenly(amount, room.length, first, 1, (i, n) -> {
            int fits = Math.min(n, room[i] - got[i]);
            got[i] += fits;
            return fits;
        });
        assertEquals(expectedRest, rest);
        return got;
    }

    @Test
    void sharesEvenly() {
        assertArrayEquals(new int[] {4, 4, 4}, fill(12, 0, new int[] {99, 99, 99}, 0));
    }

    @Test
    void oneAtATimeStartsAtTheTurn() {
        assertArrayEquals(new int[] {0, 0, 1}, fill(1, 2, new int[] {9, 9, 9}, 0));
    }

    @Test
    void whatOneCannotTakeGoesToTheOthers() {
        assertArrayEquals(new int[] {2, 14, 14}, fill(30, 0, new int[] {2, 50, 50}, 0));
    }

    @Test
    void keepsWhatNobodyTakes() {
        assertArrayEquals(new int[] {3, 1}, fill(10, 1, new int[] {3, 1}, 6));
        assertArrayEquals(new int[0], fill(5, 0, new int[0], 5));
    }

    @Test
    void unevenAmountsDifferByOneAtMost() {
        assertArrayEquals(new int[] {2, 1, 1}, fill(4, 0, new int[] {9, 9, 9}, 0));
    }

    @Test
    void everyoneGetsTheSameOverTime() {
        for (int chunk : new int[] {1, 4, 16}) {
            for (int amount : new int[] {1, 4, 8, 16, 50}) {
                int[] got = new int[3];
                int turn = 0;
                for (int run = 0; run < 48; run++) {
                    assertEquals(0, Split.evenly(amount, 3, turn, chunk, (i, n) -> {
                        got[i] += n;
                        return n;
                    }));
                    turn = Split.next(turn, amount, 3, chunk);
                }
                int most = Math.max(got[0], Math.max(got[1], got[2]));
                int least = Math.min(got[0], Math.min(got[1], got[2]));
                assertTrue(most - least <= 50, chunk + "/" + amount + ": " + got[0] + " " + got[1] + " " + got[2]);
            }
        }
    }

    @Test
    void inOrderFillsTheFirstOne() {
        int[] got = new int[2];
        assertEquals(0, Split.inOrder(10, 2, (i, n) -> {
            int fits = Math.min(n, 7);
            got[i] = fits;
            return fits;
        }));
        assertArrayEquals(new int[] {7, 3}, got);
    }
}
