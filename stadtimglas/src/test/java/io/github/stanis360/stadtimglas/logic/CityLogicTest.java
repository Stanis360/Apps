package io.github.stanis360.stadtimglas.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CityLogicTest {
    @Test
    void lotNumbersSurviveEveryUpgrade() {
        for (int tier = 1; tier < CityGrid.MAX_TIER; tier++) {
            assertTrue(CityGrid.lots(tier + 1).containsAll(CityGrid.lots(tier)), "Stufe " + tier);
            assertTrue(CityGrid.lots(tier + 1).size() > CityGrid.lots(tier).size());
        }
        for (int lot = 0; lot < CityGrid.SIZE; lot++) {
            assertEquals(lot, CityGrid.index(CityGrid.column(lot), CityGrid.row(lot)));
        }
    }

    /** Höchstens zwei Drittel der Plätze dürfen für Wohnhäuser nötig sein, sonst steckt der Spieler fest. */
    @Test
    void everyUpgradeIsReachable() {
        for (int tier = 1; tier < CityGrid.MAX_TIER; tier++) {
            int homes = Math.ceilDiv(CityMath.populationFor(tier + 1) - CityMath.START_HOUSING, CityMath.perBuilding(tier));
            assertTrue(homes <= CityGrid.lots(tier).size() * 2 / 3, "Stufe " + tier + " braucht " + homes + " Häuser");
        }
    }

    @Test
    void housesStayUnderTheGlass() {
        for (int tier = 1; tier <= CityGrid.MAX_TIER; tier++) {
            for (int lot : CityGrid.lots(tier)) {
                assertTrue(CityGrid.headroom(tier, lot) > 0.3, "Stufe " + tier + ", Platz " + lot + ": " + CityGrid.headroom(tier, lot));
            }
        }
    }

    @Test
    void parksHelpAndSootHurts() {
        byte[] plan = new byte[CityGrid.SIZE];
        plan[CityGrid.index(1, 0)] = BuildingType.HOME.code();
        assertEquals(0, new CityStats(1, plan).green);
        plan[CityGrid.index(1, 1)] = BuildingType.PARK.code();
        assertEquals(1, new CityStats(1, plan).green);
        plan[CityGrid.index(1, -1)] = BuildingType.SMELTER.code();
        assertEquals(1, new CityStats(1, plan).soot);
        assertTrue(CityMath.happiness(false, 5, 1, 0, false) > CityMath.happiness(false, 0, 0, 1, false));
        assertTrue(CityMath.happiness(true, 0, 0, 1, false) >= 0.1);
    }

    @Test
    void amountsStepThroughTheList() {
        assertEquals(4, CityMath.nextAmount(1, true));
        assertEquals(1, CityMath.nextAmount(1, false));
        assertEquals(64, CityMath.nextAmount(50, true));
        assertEquals(Integer.MAX_VALUE, CityMath.nextAmount(65536, true));
        assertEquals(65536, CityMath.nextAmount(Integer.MAX_VALUE, false));
    }
}
