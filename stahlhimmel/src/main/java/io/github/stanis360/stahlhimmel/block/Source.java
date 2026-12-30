package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.data.Recipes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Bohrturm, Schrottplatz und Solebecken. Was herauskommt, sucht man im Menü aus. */
final class Source extends Machine {
    /** Ob beim Schrottplatz gerade etwas Überzähliges mitläuft. */
    private boolean fed;

    Source(Kind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        if (level == null || kind == Kind.SCRAPYARD) {
            return true;
        }
        return kind == Kind.DRILL && slot == 0 ? Recipes.isTool(level, kind, stack) : Recipes.uses(level, kind, stack);
    }

    @Override
    public List<Option> options() {
        return level == null ? List.of() : Recipes.of(level, kind).stream().map(Source::option).toList();
    }

    private static Option option(RecipeHolder<ProcessRecipe> holder) {
        ProcessRecipe recipe = holder.value();
        MutableComponent detail = Component.empty();
        for (ItemStack out : recipe.results()) {
            detail.append(detail.getSiblings().isEmpty() ? "" : ", ").append(out.getCount() + " ").append(out.getHoverName());
        }
        ItemStack[] tools = recipe.tool().getItems();
        ItemStack icon = recipe.results().getFirst();
        return new Option(holder.id().toString(), icon, tools.length == 0 ? icon.getHoverName() : icon.getHoverName().copy().append(" (").append(tools[0].getHoverName()).append(")"),
                detail, recipe.tier());
    }

    @Override
    protected Status work() {
        List<RecipeHolder<ProcessRecipe>> all = Recipes.of(level, kind);
        if (all.isEmpty()) {
            return Status.NEED;
        }
        ProcessRecipe recipe = all.get(choice()).value();
        if (recipe.tier() > tier) {
            progress = 0;
            return needTier(recipe.tier());
        }
        if (!recipe.tool().isEmpty() && !recipe.tool().test(items.getStackInSlot(0))) {
            progress = 0;
            missingItem = recipe.tool().getItems()[0].getItem();
            return Status.NEED_HEAD;
        }
        List<ItemStack> stacks = inputs();
        for (SizedIngredient need : recipe.items()) {
            if (stacks.stream().filter(need.ingredient()::test).mapToLong(ItemStack::getCount).sum() < need.count()) {
                needed = need.count();
                return needItem(need.getItems().length == 0 ? Items.AIR : need.getItems()[0].getItem());
            }
        }
        for (SizedFluidIngredient need : recipe.fluids()) {
            if (tankContents().stream().filter(need.ingredient()::test).mapToLong(FluidStack::getAmount).sum() < need.amount()) {
                return needFluid(need.getFluids()[0].getFluid());
            }
        }
        int power = kind.perTick(tier, 1);
        if (!powered(power)) {
            return noPower();
        }
        if (kind == Kind.SCRAPYARD && progress == 0) {
            fed = feed();
        }
        double time = recipe.time() / Config.get(Config.SPEED) / (1 << tier - recipe.tier()) / (fed ? 2 : 1);
        if (advance((int) Math.max(1, time), power)) {
            recipe.consume(items, kind.inputs, tanksIn, 1);
            produce(recipe.results());
        }
        return Status.RUNNING;
    }

    /** Überzähliges wandert mit in den Schrott, dann geht es doppelt so schnell. */
    private boolean feed() {
        for (int slot = 0; slot < kind.inputs; slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                items.extractItem(slot, 1, false);
                return true;
            }
        }
        return false;
    }

    @Override
    public Component detail() {
        List<Option> options = options();
        return options.isEmpty() ? Component.empty() : options.get(choice()).detail();
    }
}
