package io.github.stanis360.luftschloss.plan;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** Die Reinraum-Blöcke aus der Mod Leerenwerk. Fehlt die Mod, steht ein Vanilla-Block an der Stelle. */
public enum Clean {
    PLATE("reinraumplatte", Blocks.WHITE_CONCRETE, DyeColor.WHITE),
    TILE("reinraumfliese", Blocks.LIGHT_GRAY_CONCRETE, DyeColor.LIGHT_GRAY),
    FRAME("reinraumrahmen", Blocks.GRAY_CONCRETE, DyeColor.GRAY),
    GLASS("reinraumglas", Blocks.LIGHT_BLUE_STAINED_GLASS, null),
    LIGHT("reinraumlicht", Blocks.SEA_LANTERN, null),
    STRIP("reinraumlichtstreifen", Blocks.LIGHT_BLUE_CONCRETE, DyeColor.LIGHT_BLUE),
    GRATE("reinraumgitter", Blocks.LIGHT_GRAY_STAINED_GLASS, null),
    HAZARD("warnstreifen", Blocks.YELLOW_CONCRETE, DyeColor.YELLOW);

    private final ResourceLocation id;
    public final Block fallback;
    /** Beton, der die Stelle einnimmt, wenn jemand ein Betonmuster auswählt. */
    @Nullable
    public final DyeColor concrete;

    Clean(String name, Block fallback, @Nullable DyeColor concrete) {
        id = ResourceLocation.fromNamespaceAndPath("leerenwerk", name);
        this.fallback = fallback;
        this.concrete = concrete;
    }

    public boolean exists() {
        return BuiltInRegistries.BLOCK.containsKey(id);
    }

    /** Erst beim Bauen aufrufen, vorher sind die Blöcke fremder Mods noch nicht da. */
    public Block block() {
        return BuiltInRegistries.BLOCK.getOptional(id).filter(block -> block != Blocks.AIR).orElse(fallback);
    }
}
