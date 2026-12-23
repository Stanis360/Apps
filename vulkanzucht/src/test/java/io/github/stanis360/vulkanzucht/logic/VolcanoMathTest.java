package io.github.stanis360.vulkanzucht.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class VolcanoMathTest {
    private static List<Layer> layers(Object... parts) {
        List<Layer> list = new ArrayList<>();
        for (int i = 0; i < parts.length; i += 2) {
            list.addAll(Collections.nCopies((int) parts[i + 1], (Layer) parts[i]));
        }
        return list;
    }

    private static double steam(List<Layer> layers, int upgrades, int calderas) {
        return VolcanoMath.heat(layers, upgrades, calderas) * VolcanoMath.bonus(layers).steam();
    }

    private static void near(double expected, double actual) {
        assertTrue(actual > expected / 1.6 && actual < expected * 1.6, "Erwartet rund " + expected + ", war " + actual);
    }

    /** Die Zielwerte entsprechen den Stufen der Sturmzucht, damit beide Wege gleich weit tragen. */
    @Test
    void matchesTheStormAtEveryStage() {
        assertEquals(40, steam(List.of(), 0, 0), 0.01);
        near(140, steam(layers(Layer.SLAG, 4), 0, 0));
        near(1_500, steam(layers(Layer.BASALT, 4, Layer.REDSTONE, 4), 2, 0));
        near(25_000, steam(layers(Layer.DIAMOND, 6, Layer.REDSTONE, 7), 4, 1));
        near(290_000, steam(layers(Layer.DIAMOND, 9, Layer.REDSTONE, 10), 6, 3));
        near(20_000_000, steam(layers(Layer.STAR, 26), 8, 10));
    }

    @Test
    void wildVolcanoesGiveMoreThanTameOnes() {
        List<Layer> all = layers(Layer.STAR, 26);
        double heat = VolcanoMath.heat(all, 8, 10);
        double cycle = VolcanoMath.cycleTicks(26, 0);
        double wild = VolcanoMath.eruptionEnergy(heat * cycle, all) / cycle;
        assertEquals(steam(all, 8, 10) * 1.25, wild, 1);
        assertTrue(wild < 30_000_000, "Zu viel Strom: " + wild);
    }

    @Test
    void everyLayerAndUpgradeHelps() {
        for (Layer layer : Layer.values()) {
            for (int n = 0; n < 26; n++) {
                assertTrue(steam(layers(layer, n + 1), 0, 0) > steam(layers(layer, n), 0, 0));
            }
        }
        assertTrue(steam(List.of(), 1, 0) > steam(List.of(), 0, 0));
        assertTrue(steam(List.of(), 0, 1) > steam(List.of(), 0, 0));
        assertTrue(VolcanoMath.cycleTicks(5, 1) < VolcanoMath.cycleTicks(5, 0));
        assertTrue(VolcanoMath.hunger(List.of(), 5) > 0);
    }

    @Test
    void storageHoldsACollapse() {
        List<Layer> all = layers(Layer.STAR, 26);
        double heat = VolcanoMath.heat(all, 8, 10);
        double collapse = VolcanoMath.eruptionEnergy(heat * VolcanoMath.cycleTicks(26, 8), all) * VolcanoMath.CALDERA_BONUS;
        assertTrue(VolcanoMath.energyCapacity(heat, all, 8) > collapse);
    }

    @Test
    void stagesFollowTheLayers() {
        assertEquals(1, VolcanoMath.stage(0));
        assertEquals(1, VolcanoMath.stage(4));
        assertEquals(2, VolcanoMath.stage(5));
        assertEquals(5, VolcanoMath.stage(26));
    }

    @Test
    void theCheapestLayerGivesWay() {
        List<Layer> mix = List.of(Layer.DIAMOND, Layer.SLAG, Layer.REDSTONE);
        assertEquals(1, VolcanoMath.replaceIndex(mix, Layer.STAR));
        assertEquals(2, VolcanoMath.replaceIndex(List.of(Layer.DIAMOND, Layer.DIAMOND, Layer.REDSTONE), Layer.DIAMOND));
        assertEquals(-1, VolcanoMath.replaceIndex(List.of(Layer.STAR), Layer.STAR));
    }

    @Test
    void calderasNeedAFullMountainOfTheRightTier() {
        assertTrue(!VolcanoMath.canCollapse(2, 8, 0));
        assertTrue(VolcanoMath.canCollapse(3, 13, 0));
        assertTrue(!VolcanoMath.canCollapse(3, 12, 0));
        assertTrue(!VolcanoMath.canCollapse(3, 13, 3));
        assertTrue(VolcanoMath.canCollapse(5, 26, 9));
        assertTrue(!VolcanoMath.canCollapse(5, 26, 10));
    }

    @Test
    void theConeNarrowsTowardsTheCrater() {
        for (int step = 0; step < 10; step++) {
            assertTrue(VolcanoMath.radius(26, step / 10.0) > VolcanoMath.radius(26, (step + 1) / 10.0));
        }
        assertEquals(VolcanoMath.footRadius(26), VolcanoMath.radius(26, 0), 1e-9);
    }
}
