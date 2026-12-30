package io.github.stanis360.stadtimglas.compat;

import appeng.api.AECapabilities;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.implementations.blockentities.PatternContainerGroup;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.crafting.IMolecularAssemblerSupportedPattern;
import io.github.stanis360.stadtimglas.ModContent;
import io.github.stanis360.stadtimglas.block.Cities;
import io.github.stanis360.stadtimglas.block.CityBlockEntity;
import io.github.stanis360.stadtimglas.block.CityNetwork;
import io.github.stanis360.stadtimglas.craft.Job;
import io.github.stanis360.stadtimglas.logic.CityMath;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Musterverteiler von AE2 oder Extended AE darf an jeder Stelle der Kuppel hängen. Die Stadt arbeitet dann wie eine
 * Montagekammer, nur dass sie auch schmelzen kann und ihre eigenen Rezepte kennt.
 */
public final class Ae2Compat {
    private Ae2Compat() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE, ModContent.CITY_ENTITY.get(),
                (city, side) -> machine(city, city.getBlockPos(), side));
        event.registerBlock(AECapabilities.CRAFTING_MACHINE,
                (level, pos, state, be, side) -> machine(Cities.at(level, pos), pos, side), ModContent.PART.get());
        CityNetwork.Source.create = MeNetwork::new;
        event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ModContent.CITY_ENTITY.get(), (city, nothing) -> socket(city, city.getBlockPos()));
        event.registerBlock(AECapabilities.IN_WORLD_GRID_NODE_HOST,
                (level, pos, state, be, nothing) -> socket(Cities.at(level, pos), pos), ModContent.PART.get());
    }

    @Nullable
    private static ICraftingMachine machine(@Nullable CityBlockEntity city, BlockPos pos, @Nullable Direction side) {
        return city == null || side == null ? null : new CityMachine(city, pos.relative(side), side.getOpposite());
    }

    /** Die Stelle, an der das Kabel hängt. Alle anderen Teile der Kuppel leiten nichts weiter, sonst flössen zwei Netze ineinander. */
    @Nullable
    private static IInWorldGridNodeHost socket(@Nullable CityBlockEntity city, BlockPos pos) {
        return city != null && city.network() instanceof MeNetwork network && network.isAt(pos) ? network : null;
    }

    record CityMachine(CityBlockEntity city, BlockPos provider, Direction providerSide) implements ICraftingMachine {
        @Override
        public PatternContainerGroup getCraftingMachineInfo() {
            return new PatternContainerGroup(AEItemKey.of(ModContent.CITY.get()), ModContent.CITY.get().getDescription(),
                    List.of(Component.translatable("gui.stadtimglas.tier." + city.tier())));
        }

        @Override
        public boolean acceptsPlans() {
            return !city.isRemoved() && city.canTakeJob();
        }

        @Override
        public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs, Direction side) {
            Level level = city.getLevel();
            if (level == null || !acceptsPlans()) {
                return false;
            }
            Job job = pattern instanceof IMolecularAssemblerSupportedPattern table ? craft(level, table, inputs) : process(level, pattern, inputs);
            return job != null && city.takeJob(job);
        }

        @Nullable
        private Job craft(Level level, IMolecularAssemblerSupportedPattern pattern, KeyCounter[] inputs) {
            // Das Muster leert die Zähler beim Auslegen. Lehnt die Stadt danach ab, braucht AE2 sie aber noch voll.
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
            return new Job(outputs, CityMath.CRAFT_WORK, 0, provider, providerSide);
        }

        @Nullable
        private Job process(Level level, IPatternDetails pattern, KeyCounter[] inputs) {
            List<GenericStack> outputs = pattern.getOutputs();
            if (outputs.size() != 1 || !(outputs.getFirst().what() instanceof AEItemKey wanted) || outputs.getFirst().amount() > Integer.MAX_VALUE) {
                return null;
            }
            List<ItemStack> items = new ArrayList<>();
            for (KeyCounter counter : inputs) {
                for (Object2LongMap.Entry<AEKey> entry : counter) {
                    if (!(entry.getKey() instanceof AEItemKey item) || entry.getLongValue() > Integer.MAX_VALUE) {
                        return null;
                    }
                    if (entry.getLongValue() > 0) {
                        items.add(item.toStack((int) entry.getLongValue()));
                    }
                }
            }
            return Job.of(level, city.tier(), items, wanted.toStack((int) outputs.getFirst().amount()), provider, providerSide);
        }
    }
}
