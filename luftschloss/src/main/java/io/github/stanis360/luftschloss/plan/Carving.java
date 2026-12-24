package io.github.stanis360.luftschloss.plan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;

/** Alle Betonmuster, die ein Meißel aus gewöhnlichem Beton macht (Chisel Reborn, Chipped). Jedes gibt es in allen 16 Farben. */
public enum Carving {
    /** Nach Stil und Würfel aus einer Auswahl, die zusammenpasst. */
    AUTO(null),
    PLAIN("minecraft:%s_concrete"),
    ARRAY("chisel:array/%s_concrete"), BRAID("chisel:braid/%s_concrete"), CHAOTIC_BRICKS("chisel:chaotic_bricks/%s_concrete"),
    CHAOTIC_MEDIUM("chisel:chaotic_medium/%s_concrete"), CHAOTIC_SMALL("chisel:chaotic_small/%s_concrete"), CIRCULAR("chisel:circular/%s_concrete"),
    CRACKED("chisel:cracked/%s_concrete"), CRACKED_BRICKS("chisel:cracked_bricks/%s_concrete"), CUT("chisel:cut/%s_concrete"),
    DENT("chisel:dent/%s_concrete"), ENCASED_BRICKS("chisel:encased_bricks/%s_concrete"), FRENCH("chisel:french/%s_concrete"),
    JELLYBEAN("chisel:jellybean/%s_concrete"), LARGE_TILE("chisel:large_tile/%s_concrete"), LAYER("chisel:layer/%s_concrete"),
    MOSAIC("chisel:mosaic/%s_concrete"), ORNATE("chisel:ornate/%s_concrete"), PANEL("chisel:panel/%s_concrete"), PILLAR("chisel:pillar/%s_concrete"),
    PRISM("chisel:prism/%s_concrete"), RAW("chisel:raw/%s_concrete"), ROAD("chisel:road/%s_concrete"), SLANT("chisel:slant/%s_concrete"),
    SMALL_BRICKS("chisel:small_bricks/%s_concrete"), SOFT_BRICKS("chisel:soft_bricks/%s_concrete"), SOLID_BRICKS("chisel:solid_bricks/%s_concrete"),
    TILES_MEDIUM("chisel:tiles_medium/%s_concrete"), TILES_SMALL("chisel:tiles_small/%s_concrete"), TRIPLE_BRICKS("chisel:triple_bricks/%s_concrete"),
    TWIST("chisel:twist/%s_concrete"), WEAVER("chisel:weaver/%s_concrete"), ZAG("chisel:zag/%s_concrete"), CHIPPED_BRICKS("chipped:%s_concrete_bricks"),
    CHIPPED_PANEL("chipped:%s_concrete_panel"), CHIPPED_PILLAR("chipped:%s_concrete_pillar"), CHIPPED_TILES("chipped:%s_concrete_tiles"),
    CHIPPED_BOLTED("chipped:bolted_%s_concrete"), CHIPPED_CREEPER("chipped:creeper_%s_concrete"), CHIPPED_GRID("chipped:grid_%s_concrete"),
    CHIPPED_GRILL("chipped:grill_%s_concrete"), CHIPPED_HAZARD("chipped:hazard_%s_concrete"), CHIPPED_MOSAIC("chipped:mosaic_%s_concrete"),
    CHIPPED_PEGGED("chipped:pegged_%s_concrete"), CHIPPED_RAILED("chipped:railed_%s_concrete"), CHIPPED_REINFORCED("chipped:reinforced_%s_concrete"),
    CHIPPED_RUSTED("chipped:rusted_%s_concrete"), CHIPPED_SMOOTH("chipped:smooth_%s_concrete"), CHIPPED_STACKED("chipped:stacked_%s_concrete"),
    CHIPPED_STOP("chipped:stop_%s_concrete"), CHIPPED_STRIPED("chipped:striped_%s_concrete"), CHIPPED_WARNING("chipped:warning_%s_concrete"),
    CHIPPED_WIRED("chipped:wired_%s_concrete");

    private static final Map<Block, Block> PLAIN_OF = new HashMap<>();
    private static final Map<Block, List<Block>> CARVED = new HashMap<>();

    private final String id;
    private final Block[] blocks = new Block[DyeColor.values().length];

    Carving(String id) {
        this.id = id;
    }

    /** Alles, was in dieser Mod-Zusammenstellung da ist. */
    public static List<Carving> choices() {
        load();
        return Arrays.stream(values()).filter(p -> p == AUTO || p.exists()).toList();
    }

    public boolean exists() {
        load();
        return blocks[0] != null;
    }

    /** Fehlt die Mod, bleibt der Beton glatt. */
    public Block block(DyeColor color) {
        load();
        Block block = blocks[color.getId()];
        return block != null ? block : PLAIN.blocks[color.getId()];
    }

    /** Der gewöhnliche Beton zu einem Muster, sonst null. Auch glatter Beton liefert sich selbst. */
    @Nullable
    public static Block plain(Block block) {
        load();
        return PLAIN_OF.get(block);
    }

    /** Alle gemeißelten Blöcke aus diesem gewöhnlichen Beton. */
    public static List<Block> carved(Block plain) {
        load();
        return CARVED.getOrDefault(plain, List.of());
    }

    private static synchronized void load() {
        if (!PLAIN_OF.isEmpty()) {
            return;
        }
        Map<Block, Block> plainOf = new HashMap<>();
        for (DyeColor color : DyeColor.values()) {
            Block plain = null;
            List<Block> carved = new ArrayList<>();
            for (Carving pattern : values()) {
                if (pattern.id == null) {
                    continue;
                }
                Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(pattern.id.formatted(color.getName()))).orElse(null);
                if (block == null || block == Blocks.AIR) {
                    continue;
                }
                pattern.blocks[color.getId()] = block;
                if (pattern == PLAIN) {
                    plain = block;
                } else {
                    carved.add(block);
                }
                plainOf.put(block, plain);
            }
            CARVED.put(plain, List.copyOf(carved));
        }
        PLAIN_OF.putAll(plainOf);
    }

    public String key() {
        return "luftschloss.pattern." + name().toLowerCase(Locale.ROOT);
    }
}
