package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Endlos Wasser, braucht keinen Strom. */
final class Well extends Machine {
    Well(BlockPos pos, BlockState state) {
        super(Kind.WELL, pos, state);
    }

    @Override
    protected Status work() {
        var tank = tanksOut.getFirst();
        tank.set(new FluidStack(Fluids.WATER, tank.size));
        for (Direction side : Direction.values()) {
            IFluidHandler target = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (target != null) {
                target.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
            }
        }
        return Status.RUNNING;
    }
}
