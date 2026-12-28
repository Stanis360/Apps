package io.github.stanis360.lebendeswerk.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class WorkMathTest {
    @Test
    void chambersStayOpenWhenGrowing() {
        for (int stage = 1; stage < WorkMath.MAX_STAGE; stage++) {
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                assertTrue(!WorkMath.open(stage, c) || WorkMath.open(stage + 1, c));
            }
        }
        assertFalse(WorkMath.open(1, 3));
        assertFalse(WorkMath.open(4, -1));
        assertEquals(List.of(6, 12, 18, 27, 33), IntStream.rangeClosed(1, 5).mapToObj(WorkMath::rooms).toList());
    }

    @Test
    void neighboursAreMutual() {
        for (int stage = 1; stage <= WorkMath.MAX_STAGE; stage++) {
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                if (!WorkMath.open(stage, c)) {
                    continue;
                }
                int self = c;
                for (int n : WorkMath.neighbours(stage, c)) {
                    if (n >= 0) {
                        assertTrue(WorkMath.open(stage, n));
                        assertEquals(1, WorkMath.distance(c, n));
                        assertTrue(Arrays.stream(WorkMath.neighbours(stage, n)).anyMatch(x -> x == self));
                    }
                }
            }
        }
    }

    @Test
    void pulseFadesAndReachesFurtherWithLevel() {
        assertEquals(1, WorkMath.pulse(1, 1));
        assertEquals(0.85, WorkMath.pulse(2, 1), 1e-9);
        assertEquals(1, WorkMath.pulse(4, 4));
        assertEquals(0, WorkMath.pulse(20, 1));
    }

    @Test
    void influences() {
        assertEquals(30, Organ.STOMACH.influence(Organ.EMBER, 1));
        assertEquals(-30, Organ.KIDNEY.influence(Organ.EMBER, 1));
        assertEquals(125, Organ.LIVER.influence(Organ.NERVE, 4));
        assertEquals(0, Organ.HEART.influence(Organ.NERVE, 4));
        assertEquals(20, Organ.EMBER.influence(Organ.EMBER, 1));
    }
}
