package io.github.stanis360.schleimlabor.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SlimeMathTest {
    @Test
    void everySpeciesCanBeReached() {
        Set<Species> known = EnumSet.noneOf(Species.class);
        for (Species species : Species.values()) {
            if (species.wild()) {
                known.add(species);
            }
        }
        assertEquals(5, known.size());
        for (Species species : Species.values()) {
            if (!species.wild()) {
                assertTrue(known.contains(species.mother) && known.contains(species.father), species.name());
                assertSame(species, Species.cross(species.mother, species.father));
                assertSame(species, Species.cross(species.father, species.mother));
                known.add(species);
            }
        }
        assertNull(Species.cross(Species.WATER, Species.WATER));
    }

    @Test
    void noPairHasTwoResults() {
        Set<Set<Species>> pairs = new HashSet<>();
        for (Species species : Species.values()) {
            if (!species.wild()) {
                assertNotEquals(species.mother, species.father);
                assertTrue(pairs.add(Set.of(species.mother, species.father)), species.name());
            }
        }
    }

    @Test
    void breedingToTheTopTakesAFewDozenCrossings() {
        Random random = new Random(1);
        double total = 0;
        for (int run = 0; run < 500; run++) {
            Genes a = Genes.START;
            Genes b = Genes.START;
            int crossings = 0;
            while (!a.pure() || !b.pure()) {
                Genes child = Genes.child(a, b, random::nextInt);
                crossings++;
                if (child.sum() > Math.min(a.sum(), b.sum())) {
                    if (a.sum() <= b.sum()) {
                        a = child;
                    } else {
                        b = child;
                    }
                }
            }
            total += crossings;
        }
        double mean = total / 500;
        System.out.println("Kreuzungen bis reinrassig: " + mean);
        assertTrue(mean > 20 && mean < 80, "im Schnitt " + mean);
    }

    @Test
    void growingAlwaysPays() {
        for (int size = 1; size < SlimeMath.MAX_SIZE; size++) {
            assertTrue(SlimeMath.bulk(size + 1) == 4 * SlimeMath.bulk(size));
            assertTrue(SlimeMath.growGel(size) <= 64 && SlimeMath.growPlastic(size) <= 64);
            assertTrue(SlimeMath.reach(size + 1) > SlimeMath.reach(size));
        }
        Genes best = new Genes(10, 10, 10, 5);
        assertTrue(best.pure());
        assertEquals(0.6, SlimeMath.bonus(best), 1e-9);
        assertEquals(0, SlimeMath.bonus(Genes.START), 1e-9);
    }
}
