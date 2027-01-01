package io.github.stanis360.luftschloss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.stanis360.luftschloss.plan.BuildKind;
import io.github.stanis360.luftschloss.plan.Carving;
import io.github.stanis360.luftschloss.plan.Lamp;
import io.github.stanis360.luftschloss.plan.Option;
import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.RoofKind;
import io.github.stanis360.luftschloss.plan.Style;
import io.github.stanis360.luftschloss.plan.Wish;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class WishTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Plan base() {
        return Plan.standard(BuildKind.HOUSE, Style.TIMBER, 5);
    }

    @Test
    void understandsKindStyleColorAndFloors() {
        Plan plan = Wish.parse("Hochhaus in Schwarz mit Rot, 6 Stockwerke", base());
        assertEquals(BuildKind.TOWER_HOUSE, plan.kind());
        assertEquals(Style.MONO, plan.style());
        assertEquals(DyeColor.RED.getId(), plan.accent());
        assertEquals(6, plan.floors());
    }

    @Test
    void blackAndWhiteIsModern() {
        assertEquals(Style.MODERN, Wish.parse("schwarz-weiß", base()).style());
        assertEquals(BuildKind.HOUSE, Wish.parse("schwarz-weiß", base()).kind());
    }

    @Test
    void readsSizeAndRoof() {
        Plan plan = Wish.parse("graue Halle 21x17 mit Flachdach", base());
        assertEquals(BuildKind.HALL, plan.kind());
        assertEquals(21, plan.width());
        assertEquals(17, plan.depth());
        assertEquals(RoofKind.FLAT, plan.roof());
    }

    @Test
    void towerAsExtraKeepsTheHouse() {
        Plan plan = Wish.parse("Haus mit Turm ohne Garten", base().withOptions(Option.GARDEN.bit()));
        assertEquals(BuildKind.HOUSE, plan.kind());
        assertTrue(plan.has(Option.TOWER));
        assertFalse(plan.has(Option.GARDEN));
    }

    @Test
    void machineHallGetsItsThemeColor() {
        assertEquals(DyeColor.YELLOW.getId(), Wish.parse("Halle für Strom", base()).accent());
    }

    @Test
    void numbersStayInsideTheLimits() {
        Plan plan = Wish.parse("Haus 99x99 mit 99 Stockwerken", base());
        assertTrue(plan.width() <= BuildKind.HOUSE.maxWidth && plan.depth() <= BuildKind.HOUSE.maxDepth && plan.floors() <= BuildKind.HOUSE.maxFloors);
    }

    @Test
    void unknownWordsRollABuildingForMachines() {
        assertNull(Wish.parse("blubb", base()));
        for (int dice = 0; dice < 200; dice++) {
            Wish.Result result = Wish.read("blubb", base(), dice);
            assertFalse(result.known());
            assertTrue(result.plan().kind().industrial() || result.plan().kind() == BuildKind.HALL);
            assertTrue(result.plan().style().modern());
            assertEquals(result, Wish.read("blubb", base(), dice));
        }
        assertTrue(java.util.stream.IntStream.range(0, 50).mapToObj(i -> Wish.read("blubb", base(), i).plan().kind()).distinct().count() > 5);
    }

    @Test
    void readsMeasuresCellarAndRoof() {
        Plan plan = Wish.parse("Fabrik 40 breit, 50 lang, 18 Blöcke hoch mit Keller und Sheddach", base());
        assertEquals(BuildKind.FACTORY, plan.kind());
        assertEquals(40, plan.width());
        assertEquals(50, plan.depth());
        assertEquals(4, plan.floors());
        assertTrue(plan.has(Option.CELLAR));
        assertEquals(RoofKind.SHED, plan.roof());
        Plan other = Wish.parse("Lager Breite 30 Länge: 35 Tonnendach ohne Keller", plan);
        assertEquals(30, other.width());
        assertEquals(35, other.depth());
        assertEquals(RoofKind.BARREL, other.roof());
        assertFalse(other.has(Option.CELLAR));
        assertEquals(21, Wish.parse("Labor 25x21x15", base()).depth());
        assertEquals(3, Wish.parse("Labor 25x21x15", base()).floors());
    }

    @Test
    void surpriseKeepsWhatWasAskedFor() {
        for (int dice = 0; dice < 50; dice++) {
            Plan plan = Wish.read("irgendwas in Rot, 30 breit", base(), dice).plan();
            assertEquals(DyeColor.RED.getId(), plan.accent());
            assertTrue(plan.width() == 30 || plan.kind().maxWidth < 30 || plan.kind().round() && plan.width() == 31);
        }
    }

    @Test
    void baseWordsGiveGiantBuildings() {
        assertEquals(BuildKind.MEGA_BLOCK, Wish.parse("riesige Basis in Schwarz", base()).kind());
        assertEquals(BuildKind.WAREHOUSE, Wish.parse("Lagerhalle", base()).kind());
        assertEquals(BuildKind.DATACENTER, Wish.parse("Haus für mein ME System", base()).kind());
        assertEquals(BuildKind.CONTROL_TOWER, Wish.parse("Kontrollturm", base()).kind());
    }

    @Test
    void lampsAndPatternsAreUnderstood() {
        Plan plan = Wish.parse("Fabrik mit Paneelen, Warnstreifen und Luminax", base());
        assertEquals(Lamp.LUMINAX, plan.finish().lamp());
        assertEquals(Carving.PANEL, plan.finish().wall());
        assertEquals(Carving.CHIPPED_HAZARD, plan.finish().frame());
        assertEquals(Carving.AUTO, plan.finish().floor());
        assertEquals(Lamp.SIMPLY_COLOR, Wish.parse("farbiges Licht", base()).finish().lamp());
        assertEquals(Lamp.LUMINAX, Wish.read("irgendwas", plan, 5).plan().finish().lamp());
    }

    @Test
    void cleanroomWishes() {
        assertEquals(Style.CLEANROOM, Wish.parse("Reinraum", base()).style());
        assertTrue(Wish.parse("Reinraum", base()).kind().clean());
        String[][] wishes = {{"Chemiehalle", "CLEAN_CHEMISTRY"}, {"großes Rechenzentrum", "CLEAN_DATACENTER"}, {"Starterhalle", "CLEAN_STARTER"}, {"Erzverarbeitung", "CLEAN_ORE"},
                {"Schmelzhalle 31 breit", "CLEAN_SMELTER"}, {"Elektronik-Reinraum", "CLEAN_ELECTRONICS"}, {"Hochtechnik-Labor", "CLEAN_LAB"}, {"Gewächshaus im Reinraum-Stil", "CLEAN_BIO"},
                {"Kraftwerkshalle", "CLEAN_POWER"}, {"Reinraum für Autocrafting", "CLEAN_CRAFTING"}, {"Reinraum-Lager", "CLEAN_STORAGE"}, {"Bohrplattform", "CLEAN_DRILL"},
                {"Wohnmodul", "CLEAN_HOME"}, {"Komplettwerk", "CLEAN_COMPLEX"}, {"Halle der Weltmaschine", "CLEAN_WORLD"}, {"cleanroom chemistry hall", "CLEAN_CHEMISTRY"}};
        for (String[] wish : wishes) {
            Plan plan = Wish.parse(wish[0], base().withAccent(3));
            assertEquals(BuildKind.valueOf(wish[1]), plan.kind(), wish[0]);
            assertEquals(Style.CLEANROOM, plan.style(), wish[0]);
            assertEquals(Plan.NO_ACCENT, plan.accent(), wish[0]);
        }
        assertEquals(DyeColor.RED.getId(), Wish.parse("Chemiehalle mit Rot", base()).accent());
        assertEquals(Style.MONO, Wish.parse("schwarze Chemiehalle", base()).style());
        assertEquals(BuildKind.LAB, Wish.parse("schwarzes Labor", base()).kind());
    }
}
