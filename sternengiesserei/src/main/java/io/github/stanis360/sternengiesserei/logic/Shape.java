package io.github.stanis360.sternengiesserei.logic;

import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** Was sich gießen lässt. {@code tag} ist der Ordner unter {@code c:}, in dem das fertige Teil steht. */
public enum Shape {
    INGOT("ingots", 90),
    NUGGET("nuggets", 10),
    PLATE("plates", 90),
    GEAR("gears", 360),
    ROD("rods", 90),
    BLOCK("storage_blocks", 810),
    PICKAXE(null, 270),
    AXE(null, 270),
    SHOVEL(null, 90),
    SWORD(null, 180);

    @Nullable
    public final String tag;
    public final int cost;

    Shape(@Nullable String tag, int cost) {
        this.tag = tag;
        this.cost = cost;
    }

    public boolean tool() {
        return tag == null;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
