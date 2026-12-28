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
        assertEquals(Mode.DASH_RIGHT, Mode.of(1000));
        Look.of(-1);
        Look.of(99);
    }

    /** Alte Welten kennen die Aussehen und Schalter nur als Nummern. */
    @Test
    void savedNumbersStayTheSame() {
        assertEquals(java.util.List.of(Look.FEATHER, Look.STAR, Look.LIVING, Look.TECH), java.util.List.of(Look.values()));
        assertEquals(java.util.List.of(Trick.FREE, Trick.CATCH, Trick.BOOST, Trick.HOVER, Trick.ROLL, Trick.DIVE, Trick.HOME, Trick.DASH), java.util.List.of(Trick.values()));
        assertTrue(Look.SHOWN.containsAll(java.util.List.of(Look.values())));
    }

    @Test
    void dashesGetStronger() {
        assertEquals(0, WingMath.dashCharges(1));
        assertEquals(1, WingMath.dashCharges(2));
        assertEquals(2, WingMath.dashCharges(3));
        assertEquals(3, WingMath.dashCharges(4));
        assertEquals(3, WingMath.dashCharges(5));
        for (int stage = 2; stage <= WingMath.STAGES; stage++) {
            double way = 0;
            for (int tick = 0; tick <= WingMath.DASH_TICKS; tick++) {
                assertTrue(tick == 0 || WingMath.dashStep(stage, tick) < WingMath.dashStep(stage, tick - 1));
                way += WingMath.dashStep(stage, tick);
            }
            assertTrue(way > 9 && way < 15, "Stufe " + stage + ": " + way);
            assertTrue(WingMath.boostSpeed(stage) / 20 + WingMath.dashStep(stage, 0) < WingMath.LONGEST_STEP, "auch mit Boost zählt die Strecke");
        }
    }
}
