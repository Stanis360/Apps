package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.logic.OwnSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Namen und Erklärungen der eigenen Zauber. */
public final class SpellText {
    private SpellText() {}

    /** Vorlagen haben einen eigenen Namen, alles andere heißt nach erster Farbe und Form. */
    public static MutableComponent name(OwnSpell spell) {
        if (spell.isEmpty()) {
            return Component.translatable("gui.sternweber.own.empty");
        }
        for (OwnSpell.Template template : OwnSpell.Template.values()) {
            if (template.spell.equals(spell)) {
                return template(template);
            }
        }
        return Component.translatable("own.sternweber." + spell.shape().id() + "." + spell.colors().getFirst().id());
    }

    public static MutableComponent template(OwnSpell.Template template) {
        return Component.translatable("own.sternweber.template." + template.id());
    }

    public static MutableComponent star(OwnSpell spell, int index) {
        return Component.translatable("own.sternweber.does." + spell.describe(index));
    }
}
