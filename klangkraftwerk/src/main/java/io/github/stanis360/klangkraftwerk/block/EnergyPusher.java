package io.github.stanis360.klangkraftwerk.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Drückt Strom aus dem Klangherz in alle angrenzenden Kabel, Speicher und Maschinen. */
final class EnergyPusher {
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IEnergyStorage, Direction>[] caches = new BlockCapabilityCache[6];

    void push(ServerLevel level, BlockPos from, HeartBlockEntity source) {
        for (Direction side : Direction.values()) {
            if (source.energy() <= 0) {
                return;
            }
            BlockCapabilityCache<IEnergyStorage, Direction> cache = caches[side.ordinal()];
            if (cache == null) {
                cache = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level, from.relative(side), side.getOpposite());
                caches[side.ordinal()] = cache;
            }
            IEnergyStorage target = cache.getCapability();
            if (target != null && target.canReceive()) {
                source.takeEnergy(target.receiveEnergy(source.energy(), false));
            }
        }
    }
}
