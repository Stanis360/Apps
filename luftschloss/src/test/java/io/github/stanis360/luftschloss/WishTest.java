package io.github.stanis360.luftschloss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.stanis360.luftschloss.plan.BuildKind;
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
    void unknownWordsChangeNothing() {
        assertNull(Wish.parse("blubb", base()));
    }
}
