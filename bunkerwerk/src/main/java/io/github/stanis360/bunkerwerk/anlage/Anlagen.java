package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Register;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Die elf großen Anlagen. */
public final class Anlagen {
    private Anlagen() {}

    /** Das Gerät an dieser Stelle. Bei großen Anlagen führt jeder der 27 Blöcke zum Kern. */
    @Nullable
    public static BlockEntity kern(BlockGetter l, BlockPos p) {
        BlockPos k = kernPos(l.getBlockState(p), p);
        // Der Kern kann im Nachbarchunk liegen, der soll dafür nicht geladen werden
        return k != p && l instanceof Level w && !w.isLoaded(k) ? null : l.getBlockEntity(k);
    }

    /** Wo der Kern sitzt. Für alles außer Füllblöcken die Stelle selbst. */
    public static BlockPos kernPos(BlockState s, BlockPos p) {
        return s.getBlock() instanceof AnlagenteilBlock ? p.subtract(AnlagenteilBlock.versatz(s)) : p;
    }

    /** Stellt eine Anlage fertig hin und ersetzt, was dort war. {@code vorn} ist die Seite, zu der sie schaut. */
    public static BlockEntity aufstellen(ServerLevel l, String id, BlockPos kern, Direction vorn) {
        Block b = Register.BLOCK.get(id).get();
        l.setBlock(kern, b.defaultBlockState().setValue(AnlagenBlock.SEITE, vorn), Block.UPDATE_ALL);
        if (((AnlagenBlock) b).gross) {
            teileSetzen(l, kern);
        }
        return l.getBlockEntity(kern);
    }

    static void teileSetzen(Level l, BlockPos kern) {
        for (BlockPos p : BlockPos.betweenClosed(kern.offset(-1, -1, -1), kern.offset(1, 1, 1))) {
            if (!p.equals(kern)) {
                l.setBlock(p, AnlagenteilBlock.zustand(p.subtract(kern)), Block.UPDATE_ALL);
            }
        }
    }
}
