package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Merkt sich, welche Zellen der Planet selbst gebildet hat und mit welchem Block. So lässt sich ein gewachsener
 * Block von einem unterscheiden, den ein Spieler später an dieselbe Stelle gebaut hat.
 */
final class OwnedCells {
    private final BitSet owned = new BitSet();
    private final List<Block> blocks = new ArrayList<>();

    void set(int index, Block block) {
        while (blocks.size() <= index) {
            blocks.add(null);
        }
        blocks.set(index, block);
        owned.set(index);
    }

    void clear(int index) {
        owned.clear(index);
    }

    boolean contains(int index) {
        return owned.get(index);
    }

    /** Oberste belegte Zelle bis einschließlich {@code from} oder -1. */
    int previous(int from) {
        return from < 0 ? -1 : owned.previousSetBit(from);
    }

    /** Eins über der höchsten belegten Zelle. */
    int length() {
        return owned.length();
    }

    int count(int limit) {
        return owned.get(0, limit).cardinality();
    }

    /** Gehört der Block, der jetzt an dieser Stelle steht, noch dem Planeten? */
    boolean matches(int index, BlockState state) {
        if (!owned.get(index) || state.isAir()) {
            return false;
        }
        Block expected = index < blocks.size() ? blocks.get(index) : null;
        if (expected == null) {
            // Aus Version 0.1.0 ist nur bekannt, dass hier etwas gewachsen ist.
            set(index, state.getBlock());
            return true;
        }
        // Gras wird unter anderen Blöcken zu Erde und bleibt trotzdem Teil des Planeten.
        return state.is(expected) || state.is(ModContent.FILLER) && expected.defaultBlockState().is(ModContent.FILLER);
    }

    void save(CompoundTag tag) {
        List<Block> palette = new ArrayList<>();
        ListTag names = new ListTag();
        int[] ids = new int[owned.length()];
        for (int i = owned.nextSetBit(0); i >= 0; i = owned.nextSetBit(i + 1)) {
            Block block = i < blocks.size() ? blocks.get(i) : null;
            if (block == null) {
                continue;
            }
            int id = palette.indexOf(block);
            if (id < 0) {
                id = palette.size();
                palette.add(block);
                names.add(StringTag.valueOf(BuiltInRegistries.BLOCK.getKey(block).toString()));
            }
            ids[i] = id + 1;
        }
        tag.putLongArray("grown", owned.toLongArray());
        tag.put("grown_palette", names);
        tag.putIntArray("grown_blocks", ids);
    }

    void load(CompoundTag tag) {
        owned.clear();
        blocks.clear();
        owned.or(BitSet.valueOf(tag.getLongArray("grown")));
        List<Block> palette = tag.getList("grown_palette", Tag.TAG_STRING).stream()
                .map(name -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse(name.getAsString()))).toList();
        for (int id : tag.getIntArray("grown_blocks")) {
            blocks.add(id > 0 && id <= palette.size() ? palette.get(id - 1) : null);
        }
    }
}
