package io.github.stanis360.ameisenstaat.compat;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.block.Nests;
import io.github.stanis360.ameisenstaat.block.Store;
import io.github.stanis360.ameisenstaat.craft.Job;
import io.github.stanis360.ameisenstaat.craft.Ovens;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/** Musterverteiler dürfen an jedem Glasblock hängen, und eine ME-Schnittstelle am Glas öffnet das ganze Netz als Kiste. */
public final class Ae2Compat {
    private Ae2Compat() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, ModContent.NEST_ENTITY.get(), (nest, side) -> machine(nest, nest.getBlockPos(), side));
        event.registerBlock(AECapabilities.CRAFTING_MACHINE, (level, pos, state, be, side) -> machine(Nests.at(level, pos), pos, side), ModContent.GLASS.get());
    }

    @Nullable
    private static ICraftingMachine machine(@Nullable NestBlockEntity nest, BlockPos pos, @Nullable Direction side) {
        return nest == null || side == null ? null : new AntMachine(nest, pos.relative(side), side.getOpposite());
    }

    /** Das Netz hinter einer Schnittstelle, sonst {@code null}. */
    @Nullable
    public static Store store(Level level, BlockPos pos, Direction side) {
        MEStorage storage = level.getCapability(AECapabilities.ME_STORAGE, pos, side);
        return storage == null ? null : new Network(storage);
    }

    private record Network(MEStorage storage) implements Store {
        @Override
        public void visit(Predicate<ItemStack> visitor) {
            for (Object2LongMap.Entry<AEKey> entry : storage.getAvailableStacks()) {
                if (entry.getKey() instanceof AEItemKey item && entry.getLongValue() > 0
                        && !visitor.test(item.toStack((int) Math.min(entry.getLongValue(), Integer.MAX_VALUE / 4)))) {
                    return;
                }
            }
        }

        @Override
        public int extract(ItemStack like, int amount, boolean simulate) {
            AEItemKey key = AEItemKey.of(like);
            return key == null || amount <= 0 ? 0
                    : (int) storage.extract(key, amount, simulate ? Actionable.SIMULATE : Actionable.MODULATE, IActionSource.empty());
        }

        @Override
        public ItemStack insert(ItemStack stack, boolean simulate) {
            AEItemKey key = AEItemKey.of(stack);
            if (key == null) {
                return stack;
            }
            int in = (int) storage.insert(key, stack.getCount(), simulate ? Actionable.SIMULATE : Actionable.MODULATE, IActionSource.empty());
            return in == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - in);
        }
    }

    private record AntMachine(NestBlockEntity nest, BlockPos provider, Direction providerSide) implements ICraftingMachine {
        @Override
        public PatternContainerGroup getCraftingMachineInfo() {
            return new PatternContainerGroup(AEItemKey.of(ModContent.NEST.get()), nest.getDisplayName(), List.of(Component.translatable("gui.ameisenstaat.level", nest.level())));
        }

        @Override
        public boolean acceptsPlans() {
            return !nest.isRemoved() && (nest.canTakeJob(true) || nest.canTakeJob(false));
        }

        @Override
        public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs, Direction side) {
            Level level = nest.getLevel();
            if (level == null || !acceptsPlans()) {
                return false;
            }
            Job job = pattern instanceof IMolecularAssemblerSupportedPattern table ? craft(level, table, inputs) : smelt(level, pattern, inputs);
            return job != null && nest.takeJob(job);
        }

        @Nullable
        private Job craft(Level level, IMolecularAssemblerSupportedPattern pattern, KeyCounter[] inputs) {
            // Das Muster leert die Zähler beim Auslegen. Lehnt das Nest danach ab, braucht AE2 sie aber noch voll.
            KeyCounter[] copies = new KeyCounter[inputs.length];
            for (int i = 0; i < inputs.length; i++) {
                copies[i] = new KeyCounter();
                copies[i].addAll(inputs[i]);
            }
            NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
            pattern.fillCraftingGrid(copies, grid::set);
            CraftingInput input = CraftingInput.of(3, 3, grid);
            ItemStack result = pattern.assemble(input, level);
            if (result.isEmpty()) {
                return null;
            }
            List<ItemStack> outputs = new ArrayList<>(List.of(result));
            pattern.getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).forEach(outputs::add);
            return new Job(outputs, false, 1, provider, providerSide);
        }

        /** Verarbeitungsmuster gehen nur, wenn eine einzige Sorte genau nach einem Ofenrezept geschmolzen wird. */
        @Nullable
        private Job smelt(Level level, IPatternDetails pattern, KeyCounter[] inputs) {
            List<GenericStack> outputs = pattern.getOutputs();
            if (outputs.size() != 1 || !(outputs.getFirst().what() instanceof AEItemKey wanted)) {
                return null;
            }
            AEItemKey raw = null;
            long amount = 0;
            for (KeyCounter counter : inputs) {
                for (Object2LongMap.Entry<AEKey> entry : counter) {
                    if (entry.getLongValue() <= 0) {
                        continue;
                    }
                    if (!(entry.getKey() instanceof AEItemKey item) || raw != null && !raw.equals(item)) {
                        return null;
                    }
                    raw = item;
                    amount += entry.getLongValue();
                }
            }
            if (raw == null || amount > 1_000_000) {
                return null;
            }
            Ovens.Melt melt = Ovens.of(level, raw.toStack());
            if (melt == null || !wanted.matches(melt.result()) || outputs.getFirst().amount() != amount * melt.result().getCount()) {
                return null;
            }
            return new Job(List.of(melt.result().copyWithCount((int) (amount * melt.result().getCount()))), true, amount * melt.effort(), provider, providerSide);
        }
    }
}
