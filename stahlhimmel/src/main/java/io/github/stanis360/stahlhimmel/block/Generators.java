package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Die drei Stromwege. */
final class Generators {
    private Generators() {}

    /** Gemeinsam: macht Strom, solange der eigene Speicher Platz hat. */
    abstract static class Generator extends Machine {
        Generator(Kind kind, BlockPos pos, BlockState state) {
            super(kind, pos, state);
        }

        protected final Status give(int made) {
            int amount = chipped() ? made * CHIP : made;
            flow = amount;
            energy.stored = Math.min(energyCapacity(), energy.stored + amount);
            setChanged();
            return Status.RUNNING;
        }

        protected final boolean full() {
            return energy.stored >= energyCapacity();
        }
    }

    /** Verbrennt alles, was auch im Ofen brennt, und braucht dazu Wasser. */
    static final class SteamTurbine extends Generator {
        /** Strom aus einem Tick Brenndauer. */
        private static final int PER_BURN = 40;
        private static final int PER_WATER = 128;
        /** Strom, der noch im Kessel steckt. */
        private long heat;

        SteamTurbine(BlockPos pos, BlockState state) {
            super(Kind.STEAM_TURBINE, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.getBurnTime(null) > 0;
        }

        @Override
        protected boolean accepts(FluidStack fluid) {
            return fluid.is(Fluids.WATER);
        }

        @Override
        protected Status work() {
            if (full()) {
                return Status.IDLE;
            }
            int amount = kind.perTick(tier, 1);
            int water = Math.max(1, amount / PER_WATER);
            if (tanksIn.getFirst().fluid().getAmount() < water) {
                return needFluid(Fluids.WATER);
            }
            while (heat < amount) {
                ItemStack fuel = items.getStackInSlot(0);
                int burn = fuel.getBurnTime(null);
                if (burn <= 0) {
                    return Status.NEED;
                }
                ItemStack rest = fuel.getCraftingRemainingItem();
                // Bessere Turbinen holen je Stufe ein Viertel mehr heraus.
                heat += (long) burn * PER_BURN * (3 + tier) / 4;
                if (rest.isEmpty()) {
                    items.extractItem(0, 1, false);
                } else {
                    items.setStackInSlot(0, rest);
                }
            }
            heat -= amount;
            tanksIn.getFirst().take(water);
            return give(amount);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putLong("heat", heat);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            heat = tag.getLong("heat");
        }
    }

    /** Verbrennt Gas aus Säurebad und Elektrolyse. Pflanzen macht er selbst zu Gas. */
    static final class GasEngine extends Generator {
        private static final int PER_GAS = 200;

        GasEngine(BlockPos pos, BlockState state) {
            super(Kind.GAS_ENGINE, pos, state);
        }

        private static float compost(ItemStack stack) {
            return ComposterBlock.getValue(stack);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return compost(stack) > 0;
        }

        @Override
        protected boolean accepts(FluidStack fluid) {
            return fluid.is(ModContent.GAS.get());
        }

        @Override
        protected Status work() {
            var tank = tanksIn.getFirst();
            int amount = kind.perTick(tier, 1);
            int gas = Math.max(1, amount / PER_GAS);
            while (tank.fluid().getAmount() < gas * 20L && compost(items.getStackInSlot(0)) > 0) {
                tank.add(new FluidStack(ModContent.GAS.get(), Math.round(compost(items.getStackInSlot(0)) * 200)));
                items.extractItem(0, 1, false);
            }
            if (full()) {
                return Status.IDLE;
            }
            if (tank.fluid().getAmount() < gas) {
                return Status.NEED;
            }
            // Bei kleinen Mengen reicht ein Millibucket für mehrere Ticks.
            if (amount >= PER_GAS || level.getGameTime() % (PER_GAS / amount) == 0) {
                tank.take(gas);
            }
            return give(amount);
        }
    }

    /** Nach dem Ende: ein kleiner Stern, der von selbst brennt. */
    static final class StarCore extends Generator {
        StarCore(BlockPos pos, BlockState state) {
            super(Kind.STAR_CORE, pos, state);
        }

        @Override
        protected Status work() {
            return full() ? Status.IDLE : give(kind.perTick(tier, 1));
        }
    }

    /** Fängt die Hitze laufender Öfen im Umkreis von zwei Blöcken ein. */
    static final class HeatRecovery extends Generator {
        private static final int RANGE = 2;
        private static final Set<HeatRecovery> ALL = ConcurrentHashMap.newKeySet();
        private int heat;

        HeatRecovery(BlockPos pos, BlockState state) {
            super(Kind.HEAT_RECOVERY, pos, state);
        }

        @Override
        protected Status work() {
            ALL.add(this);
            if (level.getGameTime() % 20 == 0 || heat == 0 && level.getGameTime() % 5 == 0) {
                heat = 0;
                for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-RANGE, -RANGE, -RANGE), worldPosition.offset(RANGE, RANGE, RANGE))) {
                    int there = heat(pos);
                    if (there > 0 && mine(pos)) {
                        heat += there;
                    }
                }
            }
            if (heat == 0) {
                return Status.NO_HEAT;
            }
            return full() ? Status.IDLE : give(Math.min(heat, kind.perTick(tier, 1)));
        }

        private int heat(BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            if (level.getBlockEntity(pos) instanceof Machine machine) {
                boolean hot = machine.kind == Kind.FURNACE || machine.kind == Kind.ARC_FURNACE;
                return hot && machine.status() == Status.RUNNING ? machine.flow() * 5 / 2 : 0;
            }
            return state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT)
                    && state.getBlock() instanceof net.minecraft.world.level.block.AbstractFurnaceBlock ? 20 : 0;
        }

        /** Jeder Ofen zählt nur einmal, auch wenn mehrere Abwärmeanlagen um ihn stehen. */
        private boolean mine(BlockPos pos) {
            return ALL.stream().noneMatch(other -> other != this && other.level == level && !other.isRemoved() && other.worldPosition.compareTo(worldPosition) < 0
                    && Math.max(Math.abs(other.worldPosition.getX() - pos.getX()), Math.max(Math.abs(other.worldPosition.getY() - pos.getY()), Math.abs(other.worldPosition.getZ() - pos.getZ()))) <= RANGE);
        }

        @Override
        public void setRemoved() {
            super.setRemoved();
            ALL.remove(this);
        }

        @Override
        public void onChunkUnloaded() {
            super.onChunkUnloaded();
            ALL.remove(this);
        }

    }
}
