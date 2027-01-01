package io.github.stanis360.luftschloss.build;

import io.github.stanis360.luftschloss.plan.Clean;
import io.github.stanis360.luftschloss.plan.Mat;
import io.github.stanis360.luftschloss.plan.Style;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Ein Stil zusammen mit der gewählten Akzentfarbe. */
final class Palette {
    private static final DyeColor[] BRIGHT = {DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.CYAN, DyeColor.BLUE, DyeColor.PURPLE, DyeColor.MAGENTA};

    final Style style;
    final boolean modern;
    final boolean colorful;
    final boolean hasAccent;
    /** Nur mit Akzentfarbe gesetzt. */
    final DyeColor color;
    final Block frame;
    final Block wall;
    final Block base;
    final Mat plinth;
    final Mat roof;
    final Mat trim;
    final Block floor;
    /** Dachfläche bei modernen Bauten. */
    final Block deck;
    final Block fence;
    final Block lantern;
    final Block pane;
    final Block glass;
    final Block carpet;
    /** Fester Block in der Akzentfarbe, ohne Akzentfarbe unauffällig. */
    final Block accent;
    final Block strip;
    /** Abdeckung der Kabelkanäle. */
    final Block grate;
    /** Umrandung der Stellplätze. */
    final Block hazard;
    final List<Block> flowers;

    Palette(Style style, int accentId) {
        this.style = style;
        boolean clean = style == Style.CLEANROOM;
        modern = style.modern();
        colorful = style == Style.COLORFUL;
        hasAccent = accentId >= 0;
        color = hasAccent ? DyeColor.byId(accentId) : null;
        frame = clean ? Clean.FRAME.block() : style.frame;
        wall = colorful && hasAccent ? dyed(color, "concrete") : clean ? Clean.PLATE.block() : style.wall;
        base = colorful && hasAccent ? dyed(color, "concrete") : clean ? Clean.PLATE.block() : style.base;
        plinth = style.plinth;
        roof = style.roof;
        trim = style.trim;
        floor = clean ? Clean.TILE.block() : style.floor;
        deck = clean ? Clean.PLATE.block() : style == Style.MODERN || style == Style.COLORFUL ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRAY_CONCRETE;
        fence = style.fence;
        lantern = style.lantern;
        // In Schwarz-Weiß bleibt das Glas ruhig, die Farbe sitzt auf Streifen und Kanten.
        pane = hasAccent && !modern ? dyed(color, "stained_glass_pane") : style.pane;
        glass = clean ? Clean.GLASS.block() : BuiltInRegistries.BLOCK.get(BuiltInRegistries.BLOCK.getKey(pane).withPath(path -> path.substring(0, path.length() - "_pane".length())));
        carpet = hasAccent ? dyed(color, "carpet") : style.carpet;
        accent = hasAccent ? colorful ? style.wall : dyed(color, "concrete") : clean ? Clean.STRIP.block() : style.frame;
        strip = clean ? hasAccent ? dyed(color, "concrete") : Clean.STRIP.block() : hasAccent ? accent : dyed(DyeColor.LIGHT_BLUE, "concrete");
        grate = clean ? Clean.GRATE.block() : Clean.GRATE.fallback;
        hazard = clean ? Clean.HAZARD.block() : Clean.HAZARD.fallback;
        flowers = style.flowers;
    }

    Block flower(RandomSource random) {
        return flowers.get(random.nextInt(flowers.size()));
    }

    /** Wandfarbe eines Wandstücks. Nur bunte Gebäude ohne Akzentfarbe wechseln ab. */
    Block wall(int floor, int section) {
        if (colorful && !hasAccent) {
            return dyed(BRIGHT[Math.floorMod(section + floor * 3, BRIGHT.length)], "concrete");
        }
        return floor == 0 ? base : wall;
    }

    static Block dyed(DyeColor color, String what) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(color.getName() + "_" + what));
    }
}
