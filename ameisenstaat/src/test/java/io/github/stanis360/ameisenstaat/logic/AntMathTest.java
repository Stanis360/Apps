package io.github.stanis360.ameisenstaat.logic;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

class AntMathTest {
    @Test
    void sharesAntsByWeight() {
        assertArrayEquals(new int[] {5, 5}, AntMath.share(10, new int[] {8, 8}, new int[] {1, 1}));
        assertArrayEquals(new int[] {3, 9}, AntMath.share(12, new int[] {20, 20}, new int[] {1, 3}));
        assertArrayEquals(new int[] {0, 8}, AntMath.share(50, new int[] {8, 8}, new int[] {0, 1}));
        assertArrayEquals(new int[] {0, 1, 0}, AntMath.share(1, new int[] {8, 8, 8}, new int[] {1, 3, 1}));
        assertArrayEquals(new int[0], AntMath.share(5, new int[0], new int[0]));
    }

    @Test
    void sharingNeverLosesOrInventsAnts() {
        Random random = new Random(3);
        for (int run = 0; run < 5000; run++) {
            int n = 1 + random.nextInt(20);
            int[] capacity = random.ints(n, 1, 500).toArray();
            int[] weight = random.ints(n, 0, 4).toArray();
            int ants = random.nextInt(3000);
            int[] share = AntMath.share(ants, capacity, weight);
            int room = 0;
            for (int i = 0; i < n; i++) {
                assertTrue(share[i] >= 0 && share[i] <= capacity[i] && (weight[i] > 0 || share[i] == 0));
                room += weight[i] > 0 ? capacity[i] : 0;
            }
            assertEquals(Math.min(ants, room), Arrays.stream(share).sum());
        }
    }

    @Test
    void breedingReachesTheTop() {
        Random random = new Random(9);
        int flights = 0;
        for (int run = 0; run < 500; run++) {
            int[] queen = {3, 2, 4, 1};
            int[] mate = {1, 4, 2, 3};
            while (Arrays.stream(queen).sum() < 40) {
                int[] child = new int[4];
                for (int i = 0; i < 4; i++) {
                    child[i] = AntMath.inherit(queen[i], mate[i], random.nextDouble(), random.nextDouble());
                }
                // Die beiden Besten bleiben, wie es ein Spieler machen würde.
                if (Arrays.stream(child).sum() >= Arrays.stream(queen).sum()) {
                    mate = queen;
                    queen = child;
                } else {
                    mate = child;
                }
                flights++;
            }
        }
        double average = flights / 500.0;
        System.out.println("Hochzeitsflüge bis zur Kaiserin: " + average);
        assertTrue(average > 10 && average < 80, "Flüge: " + average);
    }

    @Test
    void fungusFeedsMoreThanItEats() {
        double fed = AntMath.rate(Chamber.FUNGUS) * AntMath.tempo(1) / AntMath.hunger(1, 1);
        assertTrue(fed > 5, "Eine Pilzameise ernährt " + fed);
    }

    /** Zeigt grob, wie lange ein Volk bis zu welchem Ausbau braucht. */
    @Test
    void progressIsNeitherInstantNorEndless() {
        double jelly = 0;
        int nest = 1;
        int seconds = 0;
        for (int next = 2; next <= AntMath.MAX_LEVEL; next++) {
            // Zwei Brutkammern auf der Stufe des Nests, erst Kammern ausbauen, dann das Nest
            double need = AntMath.jelly(next, true) + (nest > 1 ? 4 * AntMath.jelly(nest, false) : 0);
            double gain = 2 * AntMath.capacity(nest, 2) * AntMath.rate(Chamber.BROOD) * AntMath.tempo(2 + nest);
            seconds += (int) (need / gain);
            nest = next;
            System.out.println("Nest Stufe " + nest + " nach " + seconds / 60 + " min");
        }
        assertTrue(seconds > 1800 && seconds < 8 * 3600, "Sekunden: " + seconds);
        assertEquals(0, jelly);
    }
}
