package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.data.Worlds;
import io.github.stanis360.wurmloch.item.LensItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/** Die zwei Riesen für die Zeit nach dem Ende. Beide brauchen Ewigkeitssplitter. */
final class Giants {
    private Giants() {}

    /** Greift durch jede eingelegte Linse gleichzeitig, immer in der größten Tiefe. */
    static final class WorldExcavator extends Machine {
        private static final int COUNT = 1024;
        private static final int TICKS = 10;

        WorldExcavator(BlockPos pos, BlockState state) {
            super(Kind.WORLD_EXCAVATOR, pos, state);
        }

        /** Jede Linse hat ihr eigenes Fach. */
        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.getItem() instanceof LensItem lens && lens.lens.ordinal() == slot;
        }

        @Override
        protected void inputChanged() {
            changed();
        }

        private int lenses() {
            return (int) inputs().stream().filter(s -> !s.isEmpty()).count();
        }

        @Override
        protected Status work() {
            if (lenses() == 0) {
                return Status.NEED;
            }
            int power = kind.perTick(tier);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(TICKS, power)) {
                List<ItemStack> out = new ArrayList<>();
                for (ItemStack stack : inputs()) {
                    if (stack.getItem() instanceof LensItem lens) {
                        out.addAll(lens.lens.roll(Worlds.DEPTHS - 1, scaled(COUNT), level.random));
                    }
                }
                produce(out);
            }
            return Status.RUNNING;
        }

        @Override
        public Component detail() {
            return Component.translatable("detail.wurmloch.lenses", lenses(), kind.inputs);
        }
    }

    /** Ein Stern zwischen zwei Löchern. Ein Netherstern hält ihn zehn Minuten am Brennen. */
    static final class StarHeart extends Machine {
        private static final int BURN = 12_000;
        private int left;

        StarHeart(BlockPos pos, BlockState state) {
            super(Kind.STAR_HEART, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.is(Items.NETHER_STAR);
        }

        @Override
        protected Status work() {
            if (energy.stored >= energyCapacity()) {
                return Status.DONE;
            }
            if (left == 0) {
                if (items.extractItem(0, 1, false).isEmpty()) {
                    return Status.NEED;
                }
                left = BURN;
            }
            left--;
            progress = left;
            duration = BURN;
            flow = kind.perTick(tier);
            energy.add(flow, false);
            return Status.RUNNING;
        }

        @Override
        public Component detail() {
            return left == 0 ? Component.empty() : Component.translatable("detail.wurmloch.star", String.format("%d:%02d", left / 1200, left / 20 % 60));
        }

        @Override
        public long extra() {
            return left;
        }

        @Override
        public void setExtra(long value) {
            left = (int) value;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("left", left);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            left = tag.getInt("left");
        }
    }
}
