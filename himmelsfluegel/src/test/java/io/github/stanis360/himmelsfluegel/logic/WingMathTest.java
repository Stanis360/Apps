package io.github.stanis360.himmelsfluegel.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WingMathTest {
    /** Sprintend im Kreativflug, so schnell trägt einen auch der Pylon. */
    private static final double PYLON = 21.6;

    @Test
    void everyStageAsksForMore() {
        for (int stage = 2; stage < WingMath.STAGES; stage++) {
            assertTrue(WingMath.metresNeeded(stage) > WingMath.metresNeeded(stage - 1));
        }
        assertEquals(0, WingMath.metresNeeded(WingMath.STAGES));
        assertEquals(0, WingMath.metalNeeded(WingMath.STAGES));
    }

    @Test
    void boostBeatsThePylonFromStageThree() {
        for (int stage = 3; stage <= WingMath.STAGES; stage++) {
            assertTrue(WingMath.boostSpeed(stage) > PYLON * 1.5);
            assertTrue(WingMath.boostSpeed(stage) > WingMath.boostSpeed(stage - 1));
            assertTrue(WingMath.boostSpeed(stage) / 20 < WingMath.LONGEST_STEP, "die Strecke muss zählen");
        }
    }

    /** Auch wer dauernd boostet und wartet, ist im Schnitt schneller als mit dem Pylon. */
    @Test
    void averageBeatsThePylonToo() {
        for (int stage = 3; stage <= WingMath.STAGES; stage++) {
            double use = WingMath.windUse(stage, false);
            double boosting = (1 / use) / (1 / use + 1 / WingMath.windGain());
            assertTrue(WingMath.boostSpeed(stage) * boosting + PYLON * (1 - boosting) > PYLON * 1.2);
        }
    }

    @Test
    void tailwindDoublesTheWind() {
        assertEquals(WingMath.windUse(3, false), WingMath.windUse(3, true) * 2, 1e-6);
        assertEquals(200, 1 / WingMath.windUse(3, false), 0.01);
    }

    @Test
    void tricksFitIntoTheSwitches() {
        int bits = 0;
        for (Trick trick : Trick.values()) {
            assertEquals(0, bits & trick.bit());
            bits |= trick.bit();
            assertTrue(trick.stage() >= 2 && trick.stage() <= WingMath.STAGES);
        }
    }

    @Test
    void strangeNumbersFromTheNetworkAreHarmless() {
        assertEquals(Mode.NONE, Mode.of(-5));
        assertEquals(Mode.ROLL_RIGHT, Mode.of(1000));
        Look.of(-1);
        Look.of(99);
    }
}
