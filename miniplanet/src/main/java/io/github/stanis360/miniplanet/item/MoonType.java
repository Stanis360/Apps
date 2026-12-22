package io.github.stanis360.miniplanet.item;

import io.github.stanis360.miniplanet.MiniPlanet;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

public enum MoonType {
    ICE(Blocks.PACKED_ICE, Blocks.BLUE_ICE),
    EMBER(Blocks.MAGMA_BLOCK, Blocks.NETHERRACK),
    MOSS(Blocks.MOSS_BLOCK, Blocks.OAK_LEAVES),
    CRYSTAL(Blocks.AMETHYST_BLOCK, Blocks.PURPUR_BLOCK);

    public final Block main;
    public final Block accent;

    MoonType(Block main, Block accent) {
        this.main = main;
        this.accent = accent;
    }

    public String id() {
        return "moon_" + name().toLowerCase(Locale.ROOT);
    }

    public ResourceKey<LootTable> lootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE, MiniPlanet.id("moon/" + name().toLowerCase(Locale.ROOT)));
    }

    /** Zusätzliche Beute, sobald der Planet mindestens eine Supernova hinter sich hat. */
    public ResourceKey<LootTable> novaLootTable() {
        return ResourceKey.create(Registries.LOOT_TABLE, MiniPlanet.id("moon/" + name().toLowerCase(Locale.ROOT) + "_nova"));
    }
}
