package io.github.stanis360.lebendeswerk.block;

import io.github.stanis360.lebendeswerk.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Macht einen Hausblock für Mods sichtbar, die nur an Blöcke mit Block Entity anschließen, etwa Flux Networks. Speichert selbst nichts. In Häusern aus
 * älteren Fassungen legt Minecraft sie beim ersten Zugriff an.
 */
public final class Socket extends BlockEntity {
    public Socket(BlockPos pos, BlockState state) {
        super(Content.SOCKET.get(), pos, state);
    }

    /** Alle Hausblöcke außer dem Grundstein. */
    public interface Holder extends EntityBlock {
        @Override
        default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Socket(pos, state);
        }
    }

    /**
     * Steht für das Haus, solange der Grundstein noch nicht geladen ist. Flux Networks sieht nur beim Laden nach, ob nebenan Strom gebraucht wird, und
     * das kann früher sein.
     */
    public static final IEnergyStorage WAITING = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return 0;
        }

        @Override
        public int getMaxEnergyStored() {
            return 0;
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };
}
