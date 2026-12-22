package io.github.stanis360.weltenbaum.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TreeLogicTest {
    private static final long[] SEEDS = {1, 42, -77, 123456789L, 987654321987L};

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    void everyCrownCarriesAllItsFruits(int stage) {
        for (long seed : SEEDS) {
            TreeShape shape = TreeShape.build(stage, seed);
            System.out.println(shape);
            assertEquals(TreeMath.sites(stage), shape.fruits.size());
            for (int site = 0; site < shape.fruits.size(); site++) {
                assertEquals(TreeMath.fruitsPerCrown(stage), shape.fruits.get(site).size(), "Größe " + stage + " Ast " + site + " Seed " + seed);
            }
            assertNull(shape.at(0, 0, 0), "Das Wurzelherz darf nie überwachsen werden");
            assertEquals(stage >= TreeMath.CROWN_FRUIT_STAGE, shape.crownBud != null);
        }
    }

    @Test
    void samePlanEveryTime() {
        assertEquals(TreeShape.build(4, 7).cells, TreeShape.build(4, 7).cells);
    }

    /** Läuft vom Eingang los wie ein Spieler: zwei Blöcke Kopffreiheit, höchstens einen Block hoch springen. */
    @ParameterizedTest
    @ValueSource(ints = {4, 5, 6})
    void stairsReachEveryBranchAndTheTop(int stage) {
        for (long seed : SEEDS) {
            TreeShape shape = TreeShape.build(stage, seed);
            Set<Integer> seen = new HashSet<>();
            Deque<int[]> queue = new ArrayDeque<>();
            queue.add(new int[] {0, 0, 14});
            int highest = 0;
            Set<Integer> balconies = new HashSet<>();
            while (!queue.isEmpty()) {
                int[] p = queue.poll();
                highest = Math.max(highest, p[1]);
                TreeShape.Cell floor = shape.at(p[0], p[1] - 1, p[2]);
                if (floor != null && floor.role() == TreeShape.Role.PLANK) {
                    balconies.add(p[1] - 1);
                }
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    for (int dy = -3; dy <= 1; dy++) {
                        int x = p[0] + d[0];
                        int y = p[1] + dy;
                        int z = p[2] + d[1];
                        if (Math.hypot(x, z) > 16 || !stands(shape, x, y, z) || dy > 0 && !passable(shape, p[0], p[1] + 2, p[2])) {
                            continue;
                        }
                        if (seen.add(TreeShape.key(x, y, z))) {
                            queue.add(new int[] {x, y, z});
                        }
                    }
                }
            }
            assertTrue(balconies.size() >= TreeMath.sites(stage) - 1, "Größe " + stage + " Seed " + seed + ": nur Ebenen " + balconies);
            int top = shape.cells.stream().filter(c -> c.role() == TreeShape.Role.PLANK).mapToInt(TreeShape.Cell::y).max().orElse(0);
            assertTrue(highest > top, "Größe " + stage + " Seed " + seed);
        }
    }

    private static boolean passable(TreeShape shape, int x, int y, int z) {
        TreeShape.Cell c = shape.at(x, y, z);
        return c == null || switch (c.role()) {
            case DRAPE, DRAPE_TIP, CORD, FRUIT, STEP_LOW -> true;
            default -> false;
        };
    }

    private static boolean stands(TreeShape shape, int x, int y, int z) {
        TreeShape.Cell below = shape.at(x, y - 1, z);
        TreeShape.Cell here = shape.at(x, y, z);
        boolean ground = y == 0 || below != null && !passable(shape, x, y - 1, z)
                || below != null && below.role() == TreeShape.Role.STEP_LOW
                || here != null && here.role() == TreeShape.Role.STEP_LOW;
        return ground && passable(shape, x, y, z) && passable(shape, x, y + 1, z)
                && !(shape.at(x, y + 1, z) != null && shape.at(x, y + 1, z).role() == TreeShape.Role.STEP_LOW);
    }

    @Test
    void crossingIsSymmetricAndReachable() {
        assertEquals(Sort.IRON, Sort.cross(Sort.FROST, Sort.COPPER));
        assertEquals(Sort.IRON, Sort.cross(Sort.COPPER, Sort.FROST));
        assertNull(Sort.cross(Sort.WILD, Sort.WILD));
        for (Sort sort : Sort.values()) {
            if (!sort.isBasic()) {
                assertEquals(sort, Sort.cross(sort.parentA, sort.parentB), "Kreuzung doppelt vergeben");
                assertTrue(sort.minStage >= Math.max(sort.parentA.minStage, sort.parentB.minStage));
            }
        }
    }

    @Test
    void neighborsFormARingAroundTheTop() {
        assertTrue(TreeMath.areNeighbors(0, 1, 2));
        assertTrue(TreeMath.areNeighbors(0, 7, 12));
        assertTrue(TreeMath.areNeighbors(1, 11, 12));
        assertTrue(TreeMath.areNeighbors(5, 6, 12));
        assertTrue(!TreeMath.areNeighbors(5, 7, 12));
        assertTrue(!TreeMath.areNeighbors(5, 5, 12));
        assertNotNull(Sort.byIndex(99));
    }

    @Test
    void progressIsAlwaysAnImprovement() {
        for (int stage = 2; stage <= TreeMath.MAX_STAGE; stage++) {
            assertTrue(TreeMath.sites(stage) > TreeMath.sites(stage - 1));
            assertTrue(TreeMath.blocksPerTick(stage, 0) > TreeMath.blocksPerTick(stage - 1, 0));
        }
        assertTrue(TreeMath.upkeepFactor(5) > 0);
        assertEquals(1, TreeMath.fruitsPerHarvest(1, 0));
    }
}
