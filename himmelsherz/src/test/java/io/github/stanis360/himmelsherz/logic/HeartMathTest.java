package io.github.stanis360.himmelsherz.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HeartMathTest {
    @Test
    void amountsNeverVanish() {
        assertEquals(1, HeartMath.scaled(1, 0.01));
        assertEquals(32, HeartMath.scaled(64, 0.5));
        assertEquals(4096, HeartMath.scaled(4096, 1));
    }

    @Test
    void ritualEndsExactlyAfterItsTime() {
        double progress = 0;
        int ticks = 0;
        while (progress < 1 && ticks < 20_000) {
            progress = HeartMath.advance(progress, true, 12_000);
            ticks++;
        }
        assertTrue(Math.abs(ticks - 12_000) <= 1, "waren " + ticks);
    }

    @Test
    void missingPowerRunsBackwardsButNeverBelowZero() {
        assertTrue(HeartMath.advance(0.5, false, 100) < 0.5);
        assertEquals(0, HeartMath.advance(0, false, 100));
        assertEquals(0, HeartMath.stumble(0.01));
    }

    @Test
    void heartGetsFaster() {
        assertTrue(HeartMath.beatTicks(1) < HeartMath.beatTicks(0));
        assertTrue(HeartMath.calmTicks(1, 0) > 0);
        assertTrue(HeartMath.calmTicks(1, 0.5) < HeartMath.calmTicks(0, 0.5));
    }

    /** Wer nie eine Säule berührt, soll nicht ans Ziel kommen. Ein einzelner Patzer darf aber nicht viel kosten. */
    @Test
    void ignoringThePillarsLeadsNowhere() {
        double perCalm = HeartMath.calmTicks(0, 0.5) / 12_000.0;
        assertTrue(HeartMath.STUMBLE > perCalm, "Verpassen muss mehr kosten, als die Pause bringt");
        assertTrue(HeartMath.STUMBLE < 0.1);
    }

    @Test
    void briefNumbers() {
        assertEquals("12.345", HeartMath.brief(12_345));
        assertEquals("1,5 Mio", HeartMath.brief(1_500_000));
        assertEquals("40 Bio", HeartMath.brief(40_000_000_000_000L));
        assertEquals("39,9 Bio", HeartMath.brief(39_990_000_000_000L));
    }
}
