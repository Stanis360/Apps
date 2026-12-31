package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.data.Recipes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Der Industrieofen schmilzt jedes Erz für sich. Legierungen mischt er erst, wenn man sie im Menü auswählt. */
final class Furnace extends Worker {
    private static final String SMELT = "smelt";
    /** Wie bis 0.2.2: mischt, sobald alles beisammen ist. */
    private static final String AUTO = "auto";
    /** Aus einer alten Welt geladen, die Betriebsart ist noch zu erraten. */
    private boolean old;

    Furnace(BlockPos pos, BlockState state) {
        super(Kind.FURNACE, pos, state);
    }

    private boolean smelts() {
        return choice.isEmpty() || choice.equals(SMELT);
    }

    private static String made(ProcessRecipe recipe) {
        return recipe.results().isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(recipe.results().getFirst().getItem()).toString();
    }

    @Override
    protected boolean allows(ProcessRecipe recipe) {
        boolean single = recipe.items().size() < 2;
        return choice.equals(AUTO) || (smelts() ? single : !single && made(recipe).equals(choice));
    }

    @Override
    protected boolean mixes() {
        return !smelts();
    }

    @Override
    public boolean passes(ItemStack stack) {
        return smelts() && super.passes(stack);
    }

    /** Je Legierung ein Rezept fürs Anzeigen. Gibt es sie aus Staub und aus Barren, zeigt der Knopf die Barren. */
    private Map<String, ProcessRecipe> alloys() {
        Map<String, ProcessRecipe> found = new LinkedHashMap<>();
        if (level != null) {
            Recipes.of(level, kind).stream().map(r -> r.value()).filter(r -> r.items().size() > 1 && !r.results().isEmpty()).forEach(r -> found.put(made(r), r));
        }
        return found;
    }

    @Override
    public List<Option> options() {
        List<Option> list = new ArrayList<>();
        list.add(new Option(SMELT, new ItemStack(Items.FURNACE), Component.translatable("option.stahlhimmel.smelt"), Component.translatable("option.stahlhimmel.smelt.detail"), 1));
        list.add(new Option(AUTO, new ItemStack(Items.HOPPER), Component.translatable("option.stahlhimmel.auto"), Component.translatable("option.stahlhimmel.auto.detail"), 1));
        alloys().forEach((id, recipe) -> {
            ItemStack icon = recipe.results().getFirst();
            MutableComponent parts = Component.empty();
            for (SizedIngredient need : recipe.items()) {
                ItemStack[] stacks = need.getItems();
                if (stacks.length > 0) {
                    parts.append(parts.getSiblings().isEmpty() ? "" : " + ").append(need.count() + " ").append(stacks[0].getHoverName());
                }
            }
            list.add(new Option(id, icon, icon.getHoverName(), parts, recipe.tier()));
        });
        return list;
    }

    @Override
    public Component detail() {
        Option chosen = options().get(choice());
        return smelts() || choice.equals(AUTO) ? chosen.name() : chosen.name().copy().append(": ").append(chosen.detail());
    }

    @Override
    protected Status nothing() {
        ProcessRecipe alloy = alloys().get(choice);
        if (alloy == null) {
            return Status.NEED;
        }
        return alloy.tier() > tier ? needTier(alloy.tier()) : lacking(alloy, inputs(), tankContents());
    }

    // --- Alte Welten ---

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("inputs")) {
            choice = AUTO;
            old = true;
        }
    }

    /** Ein Ofen aus einer alten Welt macht weiter, was er gemacht hat. Ist das nicht zu erkennen, bleibt er bei der alten Art. */
    @Override
    protected void beforeWork() {
        if (!old) {
            return;
        }
        old = false;
        Map<String, ProcessRecipe> alloys = alloys();
        for (int slot = kind.inputs; slot < items.getSlots(); slot++) {
            ItemStack out = items.getStackInSlot(slot);
            if (!out.isEmpty()) {
                String id = BuiltInRegistries.ITEM.getKey(out.getItem()).toString();
                choice = alloys.containsKey(id) ? id : SMELT;
            }
        }
        List<ItemStack> in = inputs();
        for (var holder : Recipes.of(level, kind)) {
            if (holder.value().items().size() > 1 && holder.value().times(in, List.of()) > 0) {
                choice = made(holder.value());
            }
        }
        inputChanged();
        changed();
    }
}
