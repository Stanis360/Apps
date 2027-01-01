package io.github.stanis360.luftschloss.plan;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Womit ein Gebäude leuchtet. Fehlt die Mod dazu, leuchtet es mit Seelaternen. */
public enum Lamp {
    /** Der erste Lichtblock aus einer Mod, der da ist. */
    AUTO(null, false),
    SIMPLY("simplylight:illuminant_%sblock_on", false),
    /** In der Akzentfarbe. */
    SIMPLY_COLOR("simplylight:illuminant_%sblock_on", true),
    LUMINAX("luminax:%sluminax_block", false),
    LUMINAX_COLOR("luminax:%sluminax_block", true),
    SEA_LANTERN("minecraft:sea_lantern", false),
    GLOWSTONE("minecraft:glowstone", false),
    SHROOMLIGHT("minecraft:shroomlight", false),
    /** Wie vor Version 0.3: Seelaternen und Pilzlichter, je nach Stil. */
    CLASSIC(null, false),
    /** Reinraumlicht aus Leerenwerk, beim Stil Reinraum von selbst gewählt. */
    CLEANROOM("leerenwerk:reinraumlicht", false);

    private final String id;
    public final boolean colored;

    Lamp(String id, boolean colored) {
        this.id = id;
        this.colored = colored;
    }

    /** Was in der Auswahl steht. */
    public static List<Lamp> choices() {
        return Arrays.stream(values()).filter(lamp -> lamp == AUTO || lamp != CLASSIC && lamp.exists()).toList();
    }

    public boolean exists() {
        return id != null && find(Plan.NO_ACCENT) != null;
    }

    /** @param accent Farbnummer oder {@link Plan#NO_ACCENT}, dann weiß */
    public BlockState state(int accent) {
        if (this == AUTO) {
            return (SIMPLY.exists() ? SIMPLY : LUMINAX).state(accent);
        }
        Block block = id == null ? null : find(colored ? accent : Plan.NO_ACCENT);
        return (block == null ? Blocks.SEA_LANTERN : block).defaultBlockState();
    }

    private Block find(int accent) {
        DyeColor color = accent < 0 ? DyeColor.WHITE : DyeColor.byId(accent);
        // Bei Simply Light hat der weiße Block keine Farbe im Namen
        String prefix = color == DyeColor.WHITE && id.startsWith("simplylight") ? "" : color.getName() + "_";
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id.formatted(prefix))).orElse(null);
    }

    public String key() {
        return "luftschloss.lamp." + name().toLowerCase(Locale.ROOT);
    }
}
