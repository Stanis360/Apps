package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.data.Recipes;
import io.github.stanis360.stahlhimmel.data.Tank;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Arbeitet Rezepte ab. Welche, ergibt sich aus dem, was drin liegt. */
public class Worker extends Machine {
    /** Alles, was in einer Erzreihe vorkommt: Zwischenstufen und fertige Sachen. */
    private static final TagKey<Item> PASSES = TagKey.create(Registries.ITEM, Stahlhimmel.id("passes"));
    private boolean lookAgain = true;
    private List<ProcessRecipe> ready = List.of();
    /** Warum nichts geht, solange ready leer ist. */
    private Status reason = Status.NEED;
    /** Welche Sorte als Nächstes zuerst darf, damit in Anlagen keine zu kurz kommt. */
    private int turn;
    /** Die Rezepte der Betriebsart und alles, was dafür hineindarf. */
    private List<RecipeHolder<ProcessRecipe>> source;
    private String sourceChoice;
    private List<RecipeHolder<ProcessRecipe>> usable = List.of();
    private Set<Item> usableItems = Set.of();

    Worker(Kind kind, BlockPos pos, BlockState state) {
        super(kind, pos, state);
    }

    /** Wie viele Arbeitsgänge gleichzeitig laufen. */
    protected int parallel() {
        return 1;
    }

    protected int perTick() {
        return kind.perTick(tier, 1);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return level == null || uses(stack);
    }

    /** Welche Rezepte gerade in Frage kommen. Der Industrieofen schränkt das ein. */
    protected boolean allows(ProcessRecipe recipe) {
        return true;
    }

    /** Ob mehrere Zutaten zusammengehören. Sonst ist jedes Fach für sich, und verschiedene Erze laufen nebeneinander. */
    protected boolean mixes() {
        return kind == Kind.WIRE_DRAWER || kind == Kind.ASSEMBLER;
    }

    protected final List<RecipeHolder<ProcessRecipe>> usable() {
        List<RecipeHolder<ProcessRecipe>> all = Recipes.of(level, kind);
        if (all != source || !choice.equals(sourceChoice)) {
            source = all;
            sourceChoice = choice;
            usable = all.stream().filter(r -> allows(r.value())).toList();
            Set<Item> items = new HashSet<>();
            usable.forEach(r -> r.value().items().forEach(i -> Stream.of(i.ingredient().getItems()).forEach(s -> items.add(s.getItem()))));
            usableItems = items;
        }
        return usable;
    }

    /** Ob diese Maschine damit gerade etwas anfangen kann. */
    public final boolean uses(ItemStack stack) {
        usable();
        return usableItems.contains(stack.getItem());
    }

    /** Ob ein Kabel das hier vorbeischicken darf: gehört zur Erzverarbeitung, aber diese Maschine hat damit nichts zu tun. */
    public boolean passes(ItemStack stack) {
        return kind.inOreLine() && stack.is(PASSES) && !uses(stack);
    }

    /** Legt etwas gleich in die Ausgabe. Jede Sorte bekommt ein Fach, und eines bleibt für die eigene Arbeit frei. Zurück kommt der Rest. */
    public ItemStack pass(ItemStack stack, boolean simulate) {
        int empty = -1;
        int free = 0;
        for (int slot = kind.inputs; slot < items.getSlots(); slot++) {
            ItemStack there = items.getStackInSlot(slot);
            if (there.isEmpty()) {
                free++;
                empty = empty < 0 ? slot : empty;
            } else if (ItemStack.isSameItemSameComponents(there, stack)) {
                int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                if (!simulate && moved > 0) {
                    items.setStackInSlot(slot, there.copyWithCount(there.getCount() + moved));
                }
                return stack.copyWithCount(stack.getCount() - moved);
            }
        }
        if (free < 2) {
            return stack;
        }
        if (!simulate) {
            items.setStackInSlot(empty, stack.copy());
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected boolean acceptsFromOutside(int slot, ItemStack stack) {
        // Jede Zutat bekommt nur ein Fach, sonst verstopft die häufigste alle anderen.
        for (int other = 0; other < kind.inputs; other++) {
            if (other != slot && ItemStack.isSameItemSameComponents(items.getStackInSlot(other), stack)) {
                return false;
            }
        }
        if (level != null && !uses(stack)) {
            return false;
        }
        if (!mixes() || level == null) {
            return true;
        }
        // Kleine Maschinen nehmen nur an, was zusammen mit dem, was schon drin liegt, etwas ergibt.
        List<ItemStack> together = new ArrayList<>();
        for (int other = 0; other < kind.inputs; other++) {
            if (other != slot && !items.getStackInSlot(other).isEmpty()) {
                together.add(items.getStackInSlot(other));
            }
        }
        together.add(stack);
        return usable().stream().anyMatch(r -> together.stream().allMatch(s -> r.value().items().stream().anyMatch(i -> i.ingredient().test(s))));
    }

    @Override
    protected void inputChanged() {
        lookAgain = true;
    }

    private int mask(ProcessRecipe recipe, List<ItemStack> stacks, List<FluidStack> fluids) {
        int mask = recipe.slots(stacks);
        for (int i = 0; i < fluids.size(); i++) {
            FluidStack fluid = fluids.get(i);
            if (!fluid.isEmpty() && recipe.fluids().stream().anyMatch(f -> f.ingredient().test(fluid))) {
                mask |= 1 << 16 + i;
            }
        }
        return mask;
    }

    /** Was gerade geht. Liegt schon etwas für ein größeres Rezept bereit, das dasselbe und mehr braucht, wartet das kleinere. */
    private void look() {
        List<ItemStack> stacks = inputs();
        List<FluidStack> fluids = tankContents();
        List<ProcessRecipe> begun = new ArrayList<>();
        List<Integer> masks = new ArrayList<>();
        int locked = Integer.MAX_VALUE;
        for (var holder : usable()) {
            ProcessRecipe recipe = holder.value();
            int mask = mask(recipe, stacks, fluids);
            boolean wanted = recipe.items().isEmpty() ? mask != 0 : (mask & 0xFFFF) != 0;
            if (!wanted) {
                continue;
            }
            if (recipe.tier() > tier) {
                locked = Math.min(locked, recipe.tier());
            } else {
                begun.add(recipe);
                masks.add(mask);
            }
        }
        ready = new ArrayList<>();
        ProcessRecipe closest = null;
        int fewest = Integer.MAX_VALUE;
        for (int i = 0; i < begun.size(); i++) {
            int mine = masks.get(i);
            ProcessRecipe recipe = begun.get(i);
            if (masks.stream().anyMatch(more -> more != mine && (more & mine) == mine)) {
                continue;
            }
            if (recipe.times(stacks, fluids) > 0) {
                ready.add(recipe);
            } else {
                int open = recipe.items().size() + recipe.fluids().size() - Integer.bitCount(mine);
                if (open < fewest) {
                    fewest = open;
                    closest = recipe;
                }
            }
        }
        if (ready.isEmpty()) {
            reason = closest != null ? lacking(closest, stacks, fluids) : locked < Integer.MAX_VALUE ? needTier(locked) : nothing();
        }
    }

    /** Es liegt nichts drin, womit sich etwas anfangen lässt. */
    protected Status nothing() {
        return Status.NEED;
    }

    protected final Status lacking(ProcessRecipe recipe, List<ItemStack> stacks, List<FluidStack> fluids) {
        for (SizedFluidIngredient need : recipe.fluids()) {
            if (fluids.stream().filter(need.ingredient()::test).mapToLong(FluidStack::getAmount).sum() < need.amount()) {
                return needFluid(need.getFluids()[0].getFluid());
            }
        }
        for (SizedIngredient need : recipe.items()) {
            if (stacks.stream().filter(need.ingredient()::test).mapToLong(ItemStack::getCount).sum() < need.count()) {
                ItemStack[] choices = need.getItems();
                needed = need.count();
                return needItem(choices.length == 0 ? Items.AIR : choices[0].getItem());
            }
        }
        return Status.NEED;
    }

    @Override
    protected Status work() {
        if (lookAgain) {
            lookAgain = false;
            look();
        }
        if (ready.isEmpty()) {
            progress = 0;
            return reason;
        }
        ProcessRecipe first = ready.get(turn % ready.size());
        if (!room(first)) {
            return Status.FULL;
        }
        int power = perTick();
        if (!powered(power)) {
            return noPower();
        }
        if (advance((int) Math.max(1, Kind.time(first.time(), first.tier(), tier)), power)) {
            finish();
        }
        return Status.RUNNING;
    }

    /** Flüssige Nebensachen laufen über, wenn der Tank voll ist. Ist die Flüssigkeit die Hauptsache, wartet die Maschine. */
    private boolean room(ProcessRecipe recipe) {
        return !recipe.results().isEmpty() || recipe.fluidResults().stream().allMatch(f -> tankFor(f) != null);
    }

    private Tank tankFor(FluidStack fluid) {
        Tank empty = null;
        for (Tank tank : tanksOut) {
            if (!tank.fluid().isEmpty() && FluidStack.isSameFluidSameComponents(tank.fluid(), fluid)) {
                return tank.room(fluid) >= fluid.getAmount() ? tank : null;
            }
            if (empty == null && tank.fluid().isEmpty()) {
                empty = tank;
            }
        }
        return empty;
    }

    private void finish() {
        List<ProcessRecipe> now = ready;
        int[] made = new int[now.size()];
        int room = parallel();
        int portion = Math.max(1, room / 16);
        for (boolean any = true; any && room > 0;) {
            any = false;
            for (int n = 0; n < made.length && room > 0; n++) {
                int i = (n + turn) % made.length;
                ProcessRecipe recipe = now.get(i);
                int times = Math.min(Math.min(portion, room), recipe.times(inputs(), tankContents()));
                if (times > 0 && recipe.results().isEmpty()) {
                    for (FluidStack out : recipe.fluidResults()) {
                        Tank tank = tankFor(out);
                        times = tank == null ? 0 : Math.min(times, tank.room(out) / out.getAmount());
                    }
                }
                if (times > 0) {
                    recipe.consume(items, kind.inputs, tanksIn, times);
                    for (FluidStack out : recipe.fluidResults()) {
                        for (Tank tank : tanksOut) {
                            if (FluidStack.isSameFluidSameComponents(tank.fluid(), out)) {
                                tank.add(out.copyWithAmount(out.getAmount() * times));
                                break;
                            }
                            if (tank.fluid().isEmpty() && tanksOut.stream().noneMatch(t -> FluidStack.isSameFluidSameComponents(t.fluid(), out))) {
                                tank.add(out.copyWithAmount(out.getAmount() * times));
                                break;
                            }
                        }
                    }
                    made[i] += times;
                    room -= times;
                    any = true;
                }
            }
        }
        turn = (turn + 1) % 1000;
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < made.length; i++) {
            for (ItemStack result : now.get(i).results()) {
                if (made[i] > 0) {
                    out.add(result.copyWithCount(result.getCount() * made[i]));
                }
            }
        }
        lookAgain = true;
        produce(out);
    }
}
