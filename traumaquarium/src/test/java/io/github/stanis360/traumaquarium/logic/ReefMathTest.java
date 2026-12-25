package io.github.stanis360.traumaquarium.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReefMathTest {
    private static int water(int size) {
        int inner = ReefMath.tankSize(size) - 2;
        return inner * inner * (ReefMath.tankHeight(size) - 1);
    }

    @Test
    void biggestTankOfEachStageFillsTheStage() {
        for (int tier = 1; tier <= ReefMath.MAX_TIER; tier++) {
            int places = ReefMath.places(tier, water(tier));
            assertTrue(places >= ReefMath.maxPlaces(tier) * 0.65, "Stufe " + tier + ": " + places);
        }
        assertEquals(36, ReefMath.places(5, water(5)));
        assertTrue(water(5) <= Tank.MAX_CELLS);
        assertEquals(0, ReefMath.places(5, 0));
    }

    @Test
    void waterForPlacesIsExact() {
        for (int places = 1; places <= 36; places++) {
            int water = ReefMath.waterForPlaces(places);
            assertTrue(ReefMath.placesForWater(water) >= places && ReefMath.placesForWater(water - 1) < places, "Plätze " + places);
        }
    }

    /** Das ist der Kern der Mod: Man muss sich immer entscheiden. */
    @Test
    void notEverythingFits() {
        int all = Coral.values().length;
        for (Species species : Species.values()) {
            all += species.space();
        }
        assertTrue(all > ReefMath.maxPlaces(5) * 1.3, "Alles zusammen braucht " + all);
    }

    @Test
    void everySpeciesCanBeBred() {
        Set<Species> have = EnumSet.noneOf(Species.class);
        for (int round = 0; round < 6; round++) {
            for (Species s : Species.values()) {
                if (s.mother == null || have.contains(s.mother) && have.contains(s.father)) {
                    have.add(s);
                }
            }
        }
        assertEquals(Species.values().length, have.size());
        for (Species s : Species.values()) {
            if (s.mother != null) {
                assertNotNull(s.father);
                assertSame(s, Species.child(s.mother, s.father), "Doppelte Kreuzung für " + s);
                assertSame(s, Species.child(s.father, s.mother));
                assertTrue(s.mother.tier < s.tier && s.father.tier < s.tier);
            }
        }
        assertNull(Species.child(Species.AEHRLING, Species.AEHRLING));
    }

    @Test
    void refiningNeverGetsStuck() {
        int a = 1;
        int b = 1;
        int broods = 0;
        while (a < 10 || b < 10) {
            ReefMath.Brood brood = ReefMath.breed(Species.ERZWELS, a, Species.ERZWELS, b);
            assertSame(ReefMath.Match.REFINE, brood.match());
            if (a <= b) {
                a = brood.quality();
            } else {
                b = brood.quality();
            }
            assertTrue(++broods < 30);
        }
        assertEquals(18, broods);
        assertSame(ReefMath.Match.PERFECT, ReefMath.breed(Species.ERZWELS, 10, Species.ERZWELS, 10).match());
        assertSame(ReefMath.Match.TOO_WEAK, ReefMath.breed(Species.GREIFKRAKE, 2, Species.KIESELBEISSER, 9).match());
        assertSame(ReefMath.Match.CROSS, ReefMath.breed(Species.GREIFKRAKE, 3, Species.KIESELBEISSER, 3).match());
        assertFalse(ReefMath.breed(Species.STERNENWAL, 10, Species.AEHRLING, 10).works());
    }

    /** Rohstoffe und Strom dürfen im Vollausbau rund die Hälfte mehr bringen, nicht ein Vielfaches. */
    @Test
    void machineBonusStaysModest() {
        double whale = ReefMath.effect(Species.STERNENWAL, 10, 5, 0);
        assertEquals(0.42, whale, 0.001);
        double best = ReefMath.effect(Species.ERZWELS, 10, 5, whale);
        assertTrue(best > 0.4 && best < 0.65, "Erzwels: " + best);
        assertEquals(0.03, ReefMath.effect(Species.ERZWELS, 1, 0, 0), 1e-9);
    }

    @Test
    void coralsFinishAndRoundingIsFair() {
        double growth = 1;
        int seconds = 0;
        while (growth < ReefMath.MAX_CORAL && seconds < 20_000) {
            growth = Math.min(ReefMath.MAX_CORAL, growth + ReefMath.coralGrowth(growth));
            seconds++;
        }
        assertEquals(130 * 60, seconds, 10);
        assertEquals(3, ReefMath.roundRandomly(2.3, 0.2));
        assertEquals(2, ReefMath.roundRandomly(2.3, 0.4));
    }
}
