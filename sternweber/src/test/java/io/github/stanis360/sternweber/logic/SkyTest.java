package io.github.stanis360.sternweber.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class SkyTest {
    private static Sky triangle(StarColor a, StarColor b, StarColor c, int size) {
        Sky sky = new Sky();
        sky.put(new Star(0, 0, a, size, true));
        sky.put(new Star(1, 0, b, size, true));
        sky.put(new Star(0, 1, c, size, true));
        sky.toggleLink(0, 1);
        sky.toggleLink(1, 13);
        sky.toggleLink(13, 0);
        return sky;
    }

    @Test
    void threeStarsOfSizeNGiveLevelN() {
        for (int size = 1; size <= StarMath.MAX_SIZE; size++) {
            Constellation c = triangle(StarColor.RED, StarColor.RED, StarColor.RED, size).constellations().getFirst();
            assertEquals(Shape.TRIANGLE, c.shape());
            assertEquals(size, StarMath.level(c.power(0, 0)));
        }
    }

    @Test
    void strongestColorWinsAndOthersCountHalf() {
        Constellation c = triangle(StarColor.BLUE, StarColor.GREEN, StarColor.GREEN, 1).constellations().getFirst();
        assertEquals(StarColor.GREEN, c.color());
        assertEquals(2.5, c.starPower(), 1e-9);
    }

    @Test
    void savingKeepsEverything() {
        Sky sky = triangle(StarColor.BLUE, StarColor.GREEN, StarColor.WHITE, 4);
        sky.toggleConstellation(0);
        Sky copy = new Sky();
        copy.load(sky.starsToInts(), sky.linksToInts());
        assertEquals(java.util.List.copyOf(sky.stars()), java.util.List.copyOf(copy.stars()));
        assertFalse(copy.constellations().getFirst().enabled());
    }

    @Test
    void removingAStarRemovesItsLinks() {
        Sky sky = triangle(StarColor.RED, StarColor.RED, StarColor.RED, 1);
        sky.remove(0);
        assertEquals(1, sky.links().size());
        sky.toggleLink(1, 13);
        assertTrue(sky.links().isEmpty());
        assertFalse(sky.toggleLink(1, 50), "Kein Stern in Zelle 50");
    }

    @Test
    void equalStarsMerge() {
        Pouch pouch = new Pouch();
        for (int i = 0; i < 27; i++) {
            pouch.add(StarColor.GOLD, 1);
        }
        assertEquals(4, pouch.best(StarColor.GOLD));
        assertEquals(1, pouch.count(StarColor.GOLD, 4));
        assertEquals(0, pouch.count(StarColor.GOLD, 1));
    }

    @Test
    void upgradeSwapsForLargerStars() {
        Sky sky = triangle(StarColor.RED, StarColor.RED, StarColor.BLUE, 1);
        Pouch pouch = new Pouch();
        pouch.add(StarColor.RED, 3);
        assertTrue(pouch.upgrade(sky));
        assertEquals(3, sky.star(0).size());
        assertEquals(1, sky.star(1).size());
        assertEquals(1, pouch.count(StarColor.RED, 1));
        assertFalse(pouch.upgrade(sky));
    }

    /** Spielt grob durch, wie schnell ein Spieler vorankommt, der immer das billigste Upgrade kauft. */
    @Test
    void progressTakesHoursNotMinutes() {
        Random random = new Random(1);
        Sky sky = new Sky();
        Pouch pouch = new Pouch();
        int[] levels = new int[Upgrade.COUNT];
        double light = 0;
        double total = 0;
        long nextFall = 0;
        double hoursToNewSky = -1;
        for (long t = 0; t < 12 * 72000 && hoursToNewSky < 0; t++) {
            if (t >= nextFall) {
                pouch.add(StarColor.byIndex(random.nextInt(6)), 1 + levels[Upgrade.SIZE.ordinal()]);
                nextFall = t + StarMath.fallInterval(levels[Upgrade.SPEED.ordinal()], 0, true);
                pouch.upgrade(sky);
                for (int cell = 0; cell < Sky.CELLS && sky.stars().size() < StarMath.places(levels[0]); cell++) {
                    if (sky.star(cell) == null) {
                        for (StarColor color : StarColor.values()) {
                            if (pouch.best(color) > 0) {
                                int size = pouch.best(color);
                                pouch.take(color, size);
                                sky.put(new Star(cell % Sky.WIDTH, cell / Sky.WIDTH, color, size, true));
                                break;
                            }
                        }
                    }
                }
            }
            double gain = StarMath.lightPerTick(sky.starPower(), levels[Upgrade.GLOW.ordinal()], 0, t % 24000 > 13000);
            light += gain;
            total += gain;
            Upgrade cheapest = null;
            for (Upgrade u : Upgrade.values()) {
                if (levels[u.ordinal()] < u.max && (cheapest == null || u.cost(levels[u.ordinal()]) < cheapest.cost(levels[cheapest.ordinal()]))) {
                    cheapest = u;
                }
            }
            if (cheapest != null && light >= cheapest.cost(levels[cheapest.ordinal()])) {
                light -= cheapest.cost(levels[cheapest.ordinal()]++);
            }
            if (t % 18000 == 0) {
                System.out.printf("%.2f h: Licht %.3g, Sterne %d, größter %d, Upgrades %s%n", t / 72000.0, total, sky.stars().size(),
                        sky.stars().stream().mapToInt(Star::size).max().orElse(0), java.util.Arrays.toString(levels));
            }
            if (StarMath.originFor(total) >= 1) {
                hoursToNewSky = t / 72000.0;
            }
        }
        System.out.println("Erster neuer Himmel nach Stunden: " + hoursToNewSky);
        assertTrue(hoursToNewSky > 1 && hoursToNewSky < 6, "Stunden: " + hoursToNewSky);
    }
}
