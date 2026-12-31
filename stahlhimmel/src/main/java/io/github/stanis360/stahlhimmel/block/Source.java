package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.data.Recipes;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Bohrturm, Schrottplatz und Solebecken. Was herauskommt, sucht man im Menü aus. */
final class Source extends Machine {
    /** So viele Rohstoffe lassen sich gleichzeitig auswählen. */
    private static final int MAX_CHOICES = 4;
    /** Ob beim Schrottplatz gerade etwas Überzähliges mitläuft. */
    private boolean fed;
    /** Woran gerade gearbeitet wird und wer als Nächstes dran ist. */
    @Nullable
    private RecipeHolder<ProcessRecipe> current;
    private int turn;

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

    // --- Bis zu vier auf einmal ---

    /** Was ausgewählt ist, in der Reihenfolge der Knöpfe. Ohne Auswahl zählt der erste. */
    private List<RecipeHolder<ProcessRecipe>> selected(List<RecipeHolder<ProcessRecipe>> all) {
        List<String> ids = List.of(choice.split(","));
        List<RecipeHolder<ProcessRecipe>> found = all.stream().filter(r -> ids.contains(r.id().toString())).toList();
        return found.isEmpty() && !all.isEmpty() ? List.of(all.getFirst()) : found;
    }

    @Override
    public long selection() {
        List<RecipeHolder<ProcessRecipe>> all = level == null ? List.of() : Recipes.of(level, kind);
        long bits = 0;
        for (RecipeHolder<ProcessRecipe> one : selected(all)) {
            int i = all.indexOf(one);
            bits |= i < Long.SIZE ? 1L << i : 0;
        }
        return bits;
    }

    /** Ein Klick nimmt etwas dazu, der nächste nimmt es wieder weg. Eines bleibt immer gewählt. Der erste Klick überhaupt ersetzt die Vorgabe. */
    @Override
    public void choose(int index, Player player) {
        List<RecipeHolder<ProcessRecipe>> all = Recipes.of(level, kind);
        if (index < 0 || index >= all.size()) {
            return;
        }
        List<RecipeHolder<ProcessRecipe>> now = choice.isEmpty() ? new ArrayList<>() : new ArrayList<>(selected(all));
        if (now.contains(all.get(index)) ? now.size() == 1 : now.size() >= MAX_CHOICES) {
            return;
        }
        if (!now.remove(all.get(index))) {
            now.add(all.get(index));
        }
        choice = now.stream().map(r -> r.id().toString()).collect(Collectors.joining(","));
        changed();
    }

    @Override
    public Component obstacle(int index) {
        Component tierText = super.obstacle(index);
        ProcessRecipe recipe = Recipes.of(level, kind).get(index).value();
        if (!tierText.getString().isEmpty() || recipe.tool().isEmpty() || recipe.tool().test(items.getStackInSlot(0))) {
            return tierText;
        }
        return Component.translatable("gui.stahlhimmel.needs_head", recipe.tool().getItems()[0].getHoverName());
    }

    /** Was diesem Rohstoff gerade im Weg steht, null heißt: es kann losgehen. */
    @Nullable
    private Status blocked(ProcessRecipe recipe, boolean several) {
        if (recipe.tier() > tier) {
            return needTier(recipe.tier());
        }
        if (!recipe.tool().isEmpty() && !recipe.tool().test(items.getStackInSlot(0))) {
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
        return room(recipe, several) ? null : Status.FULL;
    }

    /** Ob das Ergebnis noch hineinpasst. Sind mehrere gewählt, bekommt jede Sorte nur ein Fach, damit eine volle die anderen nicht aufhält. */
    private boolean room(ProcessRecipe recipe, boolean several) {
        List<ItemStack> out = new ArrayList<>(IntStream.range(kind.inputs, items.getSlots()).mapToObj(i -> items.getStackInSlot(i).copy()).toList());
        for (ItemStack result : recipe.results()) {
            int left = result.getCount();
            boolean there = false;
            for (ItemStack stack : out) {
                if (left > 0 && ItemStack.isSameItemSameComponents(stack, result)) {
                    there = true;
                    int moved = Math.min(left, stack.getMaxStackSize() - stack.getCount());
                    stack.grow(moved);
                    left -= moved;
                }
            }
            if (left > 0) {
                int empty = IntStream.range(0, out.size()).filter(i -> out.get(i).isEmpty()).findFirst().orElse(-1);
                if (empty < 0 || there && several) {
                    return false;
                }
                out.set(empty, result.copyWithCount(left));
            }
        }
        return true;
    }

    @Override
    protected Status work() {
        List<RecipeHolder<ProcessRecipe>> chosen = selected(Recipes.of(level, kind));
        if (chosen.isEmpty()) {
            return Status.NEED;
        }
        boolean several = chosen.size() > 1;
        if (progress == 0 || current == null || !chosen.contains(current) || blocked(current.value(), several) != null) {
            RecipeHolder<ProcessRecipe> next = null;
            for (int n = 0; n < chosen.size() && next == null; n++) {
                RecipeHolder<ProcessRecipe> one = chosen.get((turn + n) % chosen.size());
                next = blocked(one.value(), several) == null ? one : null;
            }
            if (next == null) {
                progress = 0;
                return blocked(chosen.get(turn % chosen.size()).value(), several);
            }
            if (current != null && next != current) {
                progress = 0;
            }
            current = next;
        }
        ProcessRecipe recipe = current.value();
        int power = kind.perTick(tier, 1);
        if (!powered(power)) {
            return noPower();
        }
        if (kind == Kind.SCRAPYARD && progress == 0) {
            fed = feed();
        }
        double time = Kind.time(recipe.time(), recipe.tier(), tier) / Config.get(Config.SPEED) / (fed ? 2 : 1);
        if (advance((int) Math.max(1, time), power)) {
            recipe.consume(items, kind.inputs, tanksIn, 1);
            produce(recipe.results());
            turn = (chosen.indexOf(current) + 1) % chosen.size();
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
        if (level == null) {
            return Component.empty();
        }
        List<Option> chosen = selected(Recipes.of(level, kind)).stream().map(Source::option).toList();
        if (chosen.size() < 2) {
            return chosen.isEmpty() ? Component.empty() : chosen.getFirst().detail();
        }
        MutableComponent text = Component.empty();
        chosen.forEach(o -> text.append(text.getSiblings().isEmpty() ? "" : ", ").append(o.icon().getHoverName()));
        return text;
    }
}
