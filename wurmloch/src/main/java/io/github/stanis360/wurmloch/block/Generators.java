package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.data.Temperature;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/** Die Wege zu Strom. */
final class Generators {
    private Generators() {}

    private abstract static class Generator extends Machine {
        Generator(Kind kind, BlockPos pos, BlockState state) {
            super(kind, pos, state);
        }

        final boolean full() {
            return energy.stored >= energyCapacity();
        }
    }

    /** Je größer der Unterschied zwischen heißer und kalter Seite, desto mehr Strom. */
    static final class GradientTurbine extends Generator {
        private final int[] left = new int[2];
        private final int[] strength = new int[2];

        GradientTurbine(BlockPos pos, BlockState state) {
            super(Kind.GRADIENT_TURBINE, pos, state);
        }

        private static Temperature of(int side, ItemStack stack) {
            return side == 0 ? Temperature.hot(stack) : Temperature.cold(stack);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return of(slot, stack) != null;
        }

        @Override
        protected Status work() {
            if (full()) {
                return Status.DONE;
            }
            for (int side = 0; side < 2; side++) {
                if (left[side] > 0) {
                    continue;
                }
                ItemStack stack = items.getStackInSlot(side);
                Temperature temperature = of(side, stack);
                if (temperature == null) {
                    return Status.NEED;
                }
                boolean bucket = stack.is(Items.LAVA_BUCKET) || stack.is(Items.WATER_BUCKET);
                items.extractItem(side, 1, false);
                if (bucket) {
                    produce(List.of(new ItemStack(Items.BUCKET)));
                }
                left[side] = Math.max(20, temperature.ticks() * 2 / (tier + 1));
                strength[side] = temperature.strength();
            }
            left[0]--;
            left[1]--;
            flow = (int) Math.min(Integer.MAX_VALUE, kind.perTick(tier) * (0.4 + 0.2 * (strength[0] + strength[1])));
            energy.add(flow, false);
            return Status.RUNNING;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putIntArray("left", left.clone());
            tag.putIntArray("strength", strength.clone());
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            int[] l = tag.getIntArray("left");
            int[] s = tag.getIntArray("strength");
            for (int i = 0; i < 2 && l.length == 2 && s.length == 2; i++) {
                left[i] = l[i];
                strength[i] = s[i];
            }
        }
    }

    /** Läuft ohne Brennstoff, muss aber warm werden und will Spiegel um sich haben. */
    static final class SunWindow extends Generator {
        private static final int WARMUP = 6000;
        private int heat;
        private int mirrors;

        SunWindow(BlockPos pos, BlockState state) {
            super(Kind.SUN_WINDOW, pos, state);
        }

        private int wanted() {
            return tier * 2;
        }

        @Override
        protected Status work() {
            if (level.getGameTime() % 40 == 0 || heat == 0) {
                int found = 0;
                for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-6, -1, -6), worldPosition.offset(6, 1, 6))) {
                    if (level.getBlockState(p).is(ModContent.MIRROR.get())) {
                        found++;
                    }
                }
                mirrors = Math.min(found, wanted());
            }
            heat = Math.min(WARMUP, heat + 1);
            setChanged();
            double warm = 0.2 + 0.8 * heat / WARMUP;
            flow = (int) (kind.perTick(tier) * warm * (0.4 + 0.6 * mirrors / wanted()));
            energy.add(flow, false);
            return full() ? Status.DONE : Status.RUNNING;
        }

        @Override
        public Component detail() {
            return Component.translatable("detail.wurmloch.sun", heat * 100 / WARMUP, mirrors, wanted());
        }

        @Override
        public long extra() {
            return heat * 100L + mirrors;
        }

        @Override
        public void setExtra(long value) {
            heat = (int) (value / 100);
            mirrors = (int) (value % 100);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("heat", heat);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            heat = tag.getInt("heat");
        }
    }

    /** Blöcke füttern ein kleines Loch, dann bricht es zusammen und gibt alles auf einen Schlag ab. */
    static final class CollapseGenerator extends Generator {
        private static final int[] MASS = {4, 10, 24};
        private static final int[] TICKS = {100, 200, 400};
        private static final double[] FACTOR = {0.7, 1.1, 1.6};
        private boolean loaded;

        CollapseGenerator(BlockPos pos, BlockState state) {
            super(Kind.COLLAPSE_GENERATOR, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.getItem() instanceof BlockItem && stack.getMaxStackSize() > 1;
        }

        @Override
        protected Status work() {
            if (choiceLocked()) {
                return Status.NEED_TIER;
            }
            if (full()) {
                return Status.DONE;
            }
            if (!loaded) {
                int mass = MASS[choice] * tier;
                int there = 0;
                for (int slot = 0; slot < kind.inputs; slot++) {
                    there += items.getStackInSlot(slot).getCount();
                }
                if (there < mass) {
                    return Status.NEED;
                }
                for (int slot = 0; slot < kind.inputs && mass > 0; slot++) {
                    mass -= items.extractItem(slot, mass, false).getCount();
                }
                loaded = true;
            }
            int perTick = (int) Math.min(Integer.MAX_VALUE, kind.perTick(tier) * FACTOR[choice]);
            if (advance(TICKS[choice], 0)) {
                loaded = false;
                energy.add((long) perTick * TICKS[choice], false);
                level.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 0.6f, 0.5f);
            }
            flow = perTick;
            return Status.RUNNING;
        }

        @Override
        public void choose(int index) {
            if (index != choice) {
                // Ein halb gefüttertes Loch verpufft, sonst ließe sich klein füttern und groß abrechnen.
                loaded = false;
            }
            super.choose(index);
        }

        @Override
        public List<Option> options() {
            ItemStack[] icons = {new ItemStack(Items.COBBLESTONE_SLAB), new ItemStack(Items.COBBLESTONE_STAIRS), new ItemStack(Items.COBBLESTONE)};
            return java.util.stream.IntStream.range(0, 3).mapToObj(i -> new Option(icons[i], Component.translatable("option.wurmloch.collapse." + i),
                    Component.translatable("option.wurmloch.collapse.detail", MASS[i] * tier, TICKS[i] / 20, (int) Math.round(FACTOR[i] * 100)), i + 1)).toList();
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putBoolean("loaded", loaded);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            loaded = tag.getBoolean("loaded");
        }
    }
}
