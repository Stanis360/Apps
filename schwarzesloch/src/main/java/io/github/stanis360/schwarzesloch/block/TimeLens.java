package io.github.stanis360.schwarzesloch.block;

import io.github.stanis360.schwarzesloch.HoleConfig;
import io.github.stanis360.schwarzesloch.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Nahe am Loch vergeht die Zeit schneller: Maschinen im Umkreis bekommen zusätzliche Ticks. */
final class TimeLens {
    static final int ENERGY_PER_TICK = 25;
    private static final int SEARCH_INTERVAL = 40;

    private final List<BlockPos> machines = new ArrayList<>();
    private long nextSearch;

    static int radius(int stage) {
        return 3 + stage;
    }

    int count() {
        return machines.size();
    }

    void clear() {
        machines.clear();
        nextSearch = 0;
    }

    /** Gibt zurück, wie viel Strom die Ticks gekostet haben. */
    long run(ServerLevel level, BlockPos center, int stage, int lenses, long energy) {
        if (level.getGameTime() >= nextSearch) {
            nextSearch = level.getGameTime() + SEARCH_INTERVAL;
            search(level, center, radius(stage));
        }
        long used = 0;
        for (BlockPos pos : machines) {
            for (int i = 0; i < lenses * stage; i++) {
                if (used + ENERGY_PER_TICK > energy || !tick(level, pos)) {
                    break;
                }
                used += ENERGY_PER_TICK;
            }
        }
        return used;
    }

    private static boolean tick(ServerLevel level, BlockPos pos) {
        BlockEntity machine = level.shouldTickBlocksAt(pos) ? level.getBlockEntity(pos) : null;
        return machine != null && !machine.isRemoved() && tick(level, pos, machine, machine.getBlockState());
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> boolean tick(ServerLevel level, BlockPos pos, T machine, BlockState state) {
        BlockEntityTicker<T> ticker = state.getTicker(level, (BlockEntityType<T>) machine.getType());
        if (ticker == null) {
            return false;
        }
        ticker.tick(level, pos, state, machine);
        return true;
    }

    private void search(ServerLevel level, BlockPos center, int radius) {
        machines.clear();
        int limit = HoleConfig.TIME_LENS_MACHINES.get();
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity machine : chunk.getBlockEntities().values()) {
                    if (machines.size() < limit && machine.getBlockPos().closerThan(center, radius + 0.5) && allowed(level, machine)) {
                        machines.add(machine.getBlockPos());
                    }
                }
            }
        }
    }

    private static boolean allowed(ServerLevel level, BlockEntity machine) {
        BlockState state = machine.getBlockState();
        return !state.is(ModContent.NO_LENS)
                && !HoleConfig.TIME_LENS_EXCLUDED.get().contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace())
                && state.getTicker(level, machine.getType()) != null && !isGenerator(level, machine, state);
    }

    /** Kraftwerke bleiben außen vor, sonst käme aus der Linse mehr Strom heraus, als sie kostet. */
    private static boolean isGenerator(ServerLevel level, BlockEntity machine, BlockState state) {
        for (Direction side : Direction.values()) {
            IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, machine.getBlockPos(), state, machine, side);
            // Manche Mods melden immer "nimmt Strom an", deshalb zählt auch, ob wirklich etwas hinein oder heraus geht.
            if (energy != null && energy.canExtract() && (!energy.canReceive()
                    || energy.extractEnergy(1000, true) > 0 && energy.receiveEnergy(1000, true) == 0)) {
                return true;
            }
        }
        return false;
    }
}
