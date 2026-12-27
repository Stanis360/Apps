package io.github.stanis360.weltenbaum.logic;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/**
 * Alle Zweigsorten. Grundsorten lassen sich bauen oder in Wildfrüchten finden, die übrigen entstehen, wenn ihre beiden
 * Eltern an benachbarten Ästen wachsen. Was die Früchte enthalten, steht als Datenpaket in {@code weltenbaum/fruits/}.
 */
public enum Sort {
    WILD(0x63B93C, 1, 1, 1, 0, null, null),
    COPPER(0xF08A3C, 1, 1, 1, 0, null, null),
    FROST(0xD8F1FF, 1, 1.2, 1, 3, null, null),
    EMBER(0xD8344F, 2, 1.2, 2, 5, null, null),
    GOLD(0xFFCF33, 2, 1.4, 2, 6, null, null),
    AMETHYST(0xA765EA, 2, 1.2, 2, 5, null, null),
    SOOT(0x4B4F5E, 2, 1, 1, 0, WILD, EMBER),
    CRAG(0x8C9A86, 1, 1, 1, 0, WILD, COPPER),
    IRON(0xA9B9C6, 1, 1.2, 2, 0, COPPER, FROST),
    BLOOM(0xFF8FE0, 2, 1.2, 2, 5, WILD, AMETHYST),
    SPARK(0xFF4B2E, 2, 1.2, 2, 6, COPPER, EMBER),
    BLAZE(0xFFA51E, 3, 1.6, 3, 9, GOLD, EMBER),
    EMERALD(0x22C98A, 3, 2, 4, 5, WILD, GOLD),
    TIDE(0x3E9BE8, 3, 1.6, 3, 6, FROST, EMERALD),
    DIAMOND(0x4FE3E0, 3, 2.4, 4, 7, FROST, AMETHYST),
    ENDER(0x1F7A78, 3, 1.6, 3, 5, AMETHYST, EMBER),
    SPELL(0x7C6CFF, 4, 2, 4, 9, AMETHYST, EMERALD),
    ANCIENT(0x7A4A3C, 4, 4, 6, 4, BLAZE, DIAMOND),
    STAR(0xFFE6F6, 5, 6, 8, 11, ENDER, EMERALD),
    DAWN(0xFF7FB6, 6, 10, 12, 9, STAR, ANCIENT);

    public final int color;
    /** Ab dieser Baumgröße wächst der Zweig an. */
    public final int minStage;
    /** So viel länger als eine Wildfrucht braucht eine Frucht zum Reifen. */
    public final double ripenFactor;
    /** Nährstoffe pro reifer Frucht. */
    public final int need;
    /** Leuchtkraft der reifen Frucht zusätzlich zum Grundleuchten. */
    public final int glow;
    @Nullable
    public final Sort parentA;
    @Nullable
    public final Sort parentB;

    Sort(int color, int minStage, double ripenFactor, int need, int glow, @Nullable Sort parentA, @Nullable Sort parentB) {
        this.color = color;
        this.minStage = minStage;
        this.ripenFactor = ripenFactor;
        this.need = need;
        this.glow = glow;
        this.parentA = parentA;
        this.parentB = parentB;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public boolean isBasic() {
        return parentA == null;
    }

    /** Welche neue Sorte zwischen zwei Nachbarn entsteht, oder {@code null}. */
    @Nullable
    public static Sort cross(Sort a, Sort b) {
        for (Sort sort : values()) {
            if (sort.parentA != null && (sort.parentA == a && sort.parentB == b || sort.parentA == b && sort.parentB == a)) {
                return sort;
            }
        }
        return null;
    }

    public static Sort byIndex(int index) {
        Sort[] all = values();
        return index >= 0 && index < all.length ? all[index] : WILD;
    }
}
