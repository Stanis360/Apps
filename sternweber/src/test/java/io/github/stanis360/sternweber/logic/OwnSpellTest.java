package io.github.stanis360.sternweber.logic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class OwnSpellTest {
    @Test
    void teleportsDoNotSuitAnEye() {
        assertFalse(OwnSpell.Template.BLINK.spell.suitsEye());
        assertTrue(OwnSpell.Template.HARVEST.spell.suitsEye());
        assertTrue(OwnSpell.Template.COLLECT.spell.suitsEye());
        assertTrue(OwnSpell.Template.MELT.spell.suitsEye());
    }

    @Test
    void sameColorsInARowBecomeOneStrongerStep() {
        OwnSpell spell = OwnSpell.Template.MELT.spell;
        assertEquals(List.of(new OwnSpell.Step(StarColor.GOLD, 2), new OwnSpell.Step(StarColor.RED, 1), new OwnSpell.Step(StarColor.VIOLET, 1)), spell.steps());
        assertEquals(2, spell.strength(StarColor.GOLD));
        assertEquals(0, spell.strength(StarColor.BLUE));
        assertEquals(48, spell.cost());
    }

    @Test
    void takesAtMostFiveStars() {
        OwnSpell spell = OwnSpell.EMPTY;
        for (int i = 0; i < 8; i++) {
            spell = spell.add(StarColor.RED);
        }
        assertEquals(OwnSpell.MAX_STARS, spell.colors().size());
        assertEquals(OwnSpell.MAX_STARS - 1, spell.remove(0).colors().size());
    }

    /** Das Menü erklärt jeden Stern. Kein möglicher Zauber darf dabei einen fehlenden Text zeigen. */
    @Test
    void everySpellIsExplainedInBothLanguages() throws IOException {
        for (String language : List.of("de_de", "en_us")) {
            String lang = Files.readString(Path.of("src/main/resources/assets/sternweber/lang/" + language + ".json"));
            for (Shape shape : Shape.values()) {
                List<OwnSpell> spells = new ArrayList<>(List.of(new OwnSpell(shape, List.of())));
                for (int i = 0; i < spells.size(); i++) {
                    OwnSpell spell = spells.get(i);
                    if (!spell.isEmpty()) {
                        String key = "\"own.sternweber.does." + spell.describe(spell.colors().size() - 1) + "\"";
                        assertTrue(lang.contains(key), language + ": " + key);
                    }
                    if (spell.colors().size() < 3) {
                        for (StarColor color : StarColor.values()) {
                            spells.add(spell.add(color));
                        }
                    }
                }
                for (StarColor color : StarColor.values()) {
                    assertTrue(lang.contains("\"own.sternweber." + shape.id() + "." + color.id() + "\""));
                }
            }
            for (OwnSpell.Template template : OwnSpell.Template.values()) {
                assertTrue(lang.contains("\"own.sternweber.template." + template.id() + ".hint\""), template.id());
            }
        }
    }

    @Test
    void aLargerSkyMakesOwnSpellsStronger() {
        assertEquals(1, StarMath.ownLevel(0, 1));
        assertTrue(StarMath.ownLevel(30 * StarMath.starPower(8), 1) >= 9);
        Sky sky = new Sky();
        sky.put(new Star(0, 0, StarColor.RED, 3, true));
        sky.put(new Star(1, 0, StarColor.BLUE, 1, true));
        assertEquals(StarColor.RED, sky.focus());
        assertEquals(null, new Sky().focus());
    }
}
