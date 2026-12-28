package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Kleine Helfer: aufsaugen, abbauen, setzen und Flüssigkeit holen. */
final class Helpers {
    private Helpers() {}

    static final class SuctionHole extends Machine {
        SuctionHole(BlockPos pos, BlockState state) {
            super(Kind.SUCTION_HOLE, pos, state);
        }

        @Override
        protected Status work() {
            int power = kind.perTick(tier);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(10, power)) {
                AABB area = new AABB(worldPosition).inflate(4 + tier * 2);
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area, e -> e.isAlive() && !e.hasPickUpDelay())) {
                    produce(List.of(item.getItem()));
                    item.discard();
                }
            }
            return Status.RUNNING;
        }

        @Override
        public Component detail() {
            return Component.translatable("detail.wurmloch.range", 4 + tier * 2);
        }
    }

    private abstract static class Hand extends Machine {
        private static final int[] TICKS = {40, 20, 10, 5, 2, 1, 1};

        Hand(Kind kind, BlockPos pos, BlockState state) {
            super(kind, pos, state);
        }

        abstract Status act(ServerLevel server, BlockPos target);

        @Override
        protected Status work() {
            int power = kind.perTick(tier);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            BlockPos target = worldPosition.relative(facing());
            if (!level.isLoaded(target)) {
                return Status.NEED;
            }
            if (progress + 1 < TICKS[tier - 1]) {
                advance(TICKS[tier - 1], power);
                return status == Status.NEED ? Status.NEED : Status.RUNNING;
            }
            Status result = act((ServerLevel) level, target);
            if (result == Status.RUNNING) {
                advance(TICKS[tier - 1], power);
            }
            progress = 0;
            return result;
        }
    }

    static final class BreakHole extends Hand {
        BreakHole(BlockPos pos, BlockState state) {
            super(Kind.BREAK_HOLE, pos, state);
        }

        @Override
        Status act(ServerLevel server, BlockPos target) {
            BlockState state = server.getBlockState(target);
            if (state.isAir() || state.getDestroySpeed(server, target) < 0 || !state.getFluidState().isEmpty()) {
                return Status.NEED;
            }
            FakePlayer player = FakePlayerFactory.getMinecraft(server);
            if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(server, target, state, player)).isCanceled()) {
                return Status.NEED;
            }
            List<ItemStack> drops = Block.getDrops(state, server, target, server.getBlockEntity(target), player, new ItemStack(Items.NETHERITE_PICKAXE));
            server.destroyBlock(target, false);
            produce(drops);
            return Status.RUNNING;
        }
    }

    static final class PlaceHole extends Hand {
        PlaceHole(BlockPos pos, BlockState state) {
            super(Kind.PLACE_HOLE, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.getItem() instanceof BlockItem;
        }

        @Override
        Status act(ServerLevel server, BlockPos target) {
            if (!server.getBlockState(target).canBeReplaced()) {
                return Status.NEED;
            }
            for (int slot = 0; slot < kind.inputs; slot++) {
                ItemStack stack = items.getStackInSlot(slot);
                if (stack.getItem() instanceof BlockItem block) {
                    FakePlayer player = FakePlayerFactory.getMinecraft(server);
                    ItemStack one = stack.copyWithCount(1);
                    player.setItemInHand(InteractionHand.MAIN_HAND, one);
                    Direction side = facing();
                    BlockPlaceContext context = new BlockPlaceContext(server, player, InteractionHand.MAIN_HAND, one,
                            new BlockHitResult(Vec3.atCenterOf(target), side, target, false));
                    boolean placed = block.place(context).consumesAction();
                    player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    if (placed) {
                        items.extractItem(slot, 1, false);
                        return Status.RUNNING;
                    }
                }
            }
            return Status.NEED;
        }
    }

    /** Holt Wasser oder Lava aus der anderen Welt und reicht sie an die Nachbarn weiter. */
    static final class SpringHole extends Machine {
        private static final int[][] RATE = {{50, 2}, {200, 10}, {1_000, 50}, {5_000, 250}, {20_000, 1_000}, {80_000, 4_000}, {320_000, 16_000}};
        private final FluidTank tank = new FluidTank(16_000) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return 0;
            }
        };

        SpringHole(BlockPos pos, BlockState state) {
            super(Kind.SPRING_HOLE, pos, state);
        }

        private Fluid wanted() {
            return choice == 0 ? Fluids.WATER : Fluids.LAVA;
        }

        @Override
        protected Status work() {
            if (!tank.getFluid().isEmpty() && !tank.getFluid().is(wanted())) {
                tank.setFluid(FluidStack.EMPTY);
            }
            int power = kind.perTick(tier);
            boolean dry = tank.getFluidAmount() < tank.getCapacity();
            Status result = !dry ? Status.DONE : powered(power) ? Status.RUNNING : Status.NO_POWER;
            if (result == Status.RUNNING) {
                advance(1, power);
                tank.setFluid(new FluidStack(wanted(), Math.min(tank.getCapacity(), tank.getFluidAmount() + RATE[tier - 1][choice])));
            }
            for (Direction side : Direction.values()) {
                IFluidHandler target = tank.isEmpty() ? null
                        : level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(side), side.getOpposite());
                if (target != null) {
                    int moved = target.fill(tank.getFluid().copy(), IFluidHandler.FluidAction.EXECUTE);
                    tank.drain(moved, IFluidHandler.FluidAction.EXECUTE);
                }
            }
            return result;
        }

        @Override
        public IFluidHandler fluids() {
            return tank;
        }

        @Override
        public List<Option> options() {
            return List.of(new Option(new ItemStack(Items.WATER_BUCKET), Component.translatable("block.minecraft.water"),
                            Component.translatable("option.wurmloch.rate", RATE[tier - 1][0]), 1),
                    new Option(new ItemStack(Items.LAVA_BUCKET), Component.translatable("block.minecraft.lava"),
                            Component.translatable("option.wurmloch.rate", RATE[tier - 1][1]), 1));
        }

        @Override
        public Component detail() {
            return Component.translatable("detail.wurmloch.tank", tank.getFluidAmount(), tank.getCapacity());
        }

        @Override
        public long extra() {
            return tank.getFluidAmount();
        }

        @Override
        public void setExtra(long value) {
            tank.setFluid(value == 0 ? FluidStack.EMPTY : new FluidStack(wanted(), (int) value));
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            tank.readFromNBT(registries, tag.getCompound("tank"));
        }
    }
}
