package io.github.stanis360.beutegolem.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GolemMathTest {
    @Test
    void levelsMatchTheirThresholds() {
        for (int level = 1; level <= GolemMath.MAX_LEVEL; level++) {
            long needed = GolemMath.experienceFor(level);
            assertEquals(level, GolemMath.level(needed));
            if (level > 1) {
                assertEquals(level - 1, GolemMath.level(needed - 1));
            }
        }
        assertEquals(GolemMath.MAX_LEVEL, GolemMath.level(Long.MAX_VALUE / 2));
        assertEquals(1, GolemMath.levelProgress(Long.MAX_VALUE / 2));
    }

    @Test
    void runeSlotsOpenWithLevels() {
        assertEquals(1, GolemMath.runeSlots(1));
        assertEquals(2, GolemMath.runeSlots(10));
        assertEquals(3, GolemMath.runeSlots(49));
        assertEquals(GolemMath.RUNE_SLOTS, GolemMath.runeSlots(GolemMath.MAX_LEVEL));
    }

    @Test
    void randomRoundingKeepsTheAverage() {
        long sum = 0;
        for (int i = 0; i < 1000; i++) {
            sum += GolemMath.roundRandomly(2.3, i / 1000.0);
        }
        assertEquals(2300, sum);
        assertEquals(4, GolemMath.roundRandomly(4, 0));
    }

    @Test
    void outlookWarnsInTime() {
        assertEquals(GolemMath.Outlook.SAFE, GolemMath.outlook(1, 5, 0, 40));
        assertEquals(GolemMath.Outlook.RISKY, GolemMath.outlook(3, 6, 0, 40));
        assertEquals(GolemMath.Outlook.DEADLY, GolemMath.outlook(5, 6, 0, 40));
        assertEquals(GolemMath.Outlook.SAFE, GolemMath.outlook(5, 6, 5, 40));
    }

    @Test
    void attackTicksStayInRange() {
        assertEquals(13, GolemMath.attackTicks(1.6));
        assertEquals(40, GolemMath.attackTicks(0.01));
        assertTrue(GolemMath.attackTicks(1000) >= 4);
        assertTrue(GolemMath.walkTicks(GolemMath.MAX_RUNE) > 20);
    }
}
