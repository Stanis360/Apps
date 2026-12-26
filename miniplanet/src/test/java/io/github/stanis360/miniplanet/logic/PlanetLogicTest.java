package io.github.stanis360.miniplanet.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlanetLogicTest {
    @Test
    void cellsAreSortedFromCoreOutwards() {
        assertEquals(new PlanetShape.Cell(0, 0, 0, 0), PlanetShape.cell(0));
        for (int i = 1; i < PlanetShape.count(7); i++) {
            assertTrue(PlanetShape.cell(i).distance() >= PlanetShape.cell(i - 1).distance());
        }
    }

    @Test
    void smallerPlanetIsPrefixOfBiggerOne() {
        for (int r = 3; r <= 7; r++) {
            int count = PlanetShape.count(r);
            assertTrue(count > PlanetShape.count(r - 1));
            for (int i = 0; i < count; i++) {
                PlanetShape.Cell c = PlanetShape.cell(i);
                assertTrue(PlanetShape.isInside(c.x(), c.y(), c.z(), r));
            }
        }
    }

    @Test
    void lasersLeaveACoreStanding() {
        for (int tier = 1; tier <= PlanetMath.MAX_TIER; tier++) {
            int r = PlanetMath.radius(tier);
            assertTrue(PlanetShape.firstHarvestable(r) >= 1);
            assertTrue(PlanetShape.firstHarvestable(r) < PlanetShape.count(r) / 2);
        }
    }

    @Test
    void startSettingsAreFree() {
        assertEquals(0, PlanetMath.energyPerBlock(1, 10, 10));
        assertTrue(PlanetMath.energyPerBlock(1, 50, 50) > 0);
        assertTrue(PlanetMath.energyPerBlock(3, 50, 50) > PlanetMath.energyPerBlock(1, 50, 50));
    }

    @Test
    void oreChanceDropsAwayFromSweetSpot() {
        double exact = PlanetMath.closeness(35, 25, 35, 25, 14);
        double near = PlanetMath.closeness(45, 25, 35, 25, 14);
        double far = PlanetMath.closeness(95, 95, 35, 25, 14);
        assertEquals(1, exact, 1e-9);
        assertTrue(near < exact && far < 0.001);
    }

    @Test
    void mixingIsNeverFreeAndKeepsRareOresRare() {
        assertEquals(PlanetMath.energyPerBlock(5, 60, 60), PlanetMath.mixedEnergyPerBlock(5, 0, 0));
        assertEquals(PlanetMath.energyPerBlock(5, 100, 100), PlanetMath.mixedEnergyPerBlock(5, 100, 100));
        double ironToDiamond = PlanetMath.mixedWeight(12) / PlanetMath.mixedWeight(3);
        assertTrue(ironToDiamond > 1.5 && ironToDiamond < 4, "Eisen zu Diamant: " + ironToDiamond);
    }

    /**
     * Ein Sieb von Hand schafft höchstens 1800 Kies pro Stunde und liefert mit Fadennetz etwa 0,55 Erzbrocken pro Kies
     * (4 Brocken = 1 Erz) plus rund 0,16 Kohle und Edelsteine, zusammen etwa 540 Erze pro Stunde.
     */
    @Test
    void startIsNotStrongerThanOneSieveAndEndgameIsMuchStronger() {
        double sieve = 1800 * (0.55 / 4 + 0.16);
        double start = 72_000 * PlanetMath.blocksPerTick(1, 0) * PlanetMath.maxOreChance(1, 0);
        double end = 72_000 * PlanetMath.blocksPerTick(5, 8) * PlanetMath.maxOreChance(5, 8);
        assertTrue(start > sieve * 0.5 && start < sieve, "Start: " + start + ", Sieb: " + sieve);
        assertTrue(end > start * 100, "Endgame: " + end);
    }
}
