package io.github.stanis360.stadtimglas.craft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

/**
 * Findet heraus, wie sich ein Gegenstand aus dem Lager bauen lässt, notfalls über mehrere Zwischenschritte.
 * Ein Plan ist entweder ganz machbar oder gar nicht. So bleibt nie halbfertiges Material liegen.
 */
public final class Planner {
    private static final int MAX_DEPTH = 4;
    private static final int MAX_STEPS = 800;

    private record Key(ItemStack stack) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Key key && ItemStack.isSameItemSameComponents(stack, key.stack);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(stack);
        }
    }

    public record Amount(ItemStack kind, int count) {}

    /** Was ein Durchgang verbraucht und ergibt. Der Bonus gilt je Stück rohem Erz, das dabei geschmolzen wird. */
    public record Plan(List<Amount> uses, List<Amount> makes, int output, int craftWork, int smeltWork, List<Amount> oreBonus) {}

    private static final class State {
        final Map<Key, Integer> have;
        final Map<Key, Integer> bonus;
        int crafts;
        int smelts;

        State(Map<Key, Integer> have, Map<Key, Integer> bonus) {
            this.have = have;
            this.bonus = bonus;
        }

        State copy() {
            State copy = new State(new HashMap<>(have), new HashMap<>(bonus));
            copy.crafts = crafts;
            copy.smelts = smelts;
            return copy;
        }

        void add(ItemStack stack, int count) {
            have.merge(new Key(stack.copyWithCount(1)), count, Integer::sum);
        }
    }

    private final Level level;
    private final RecipeIndex index;
    private final boolean smelter;
    private final Map<Key, Integer> stock = new HashMap<>();
    /** Gemerkte Antworten von {@link #reachable}, je Zahl der erlaubten Zwischenschritte. */
    private final List<Map<Item, Boolean>> reachable = new ArrayList<>();
    private final List<Map<Ingredient, Boolean>> reachableIngredients = new ArrayList<>();
    private int steps;

    /** Reserviert ist, was andere Aufträge behalten wollen. Das sieht der Planer gar nicht erst. */
    public Planner(Level level, boolean smelter, List<Stock> stocks, ToIntFunction<ItemStack> reserved) {
        this.level = level;
        this.smelter = smelter;
        index = RecipeIndex.get(level);
        for (Stock part : stocks) {
            for (int i = 0; i < Stock.SLOTS; i++) {
                if (part.count(i) > 0) {
                    stock.merge(new Key(part.kind(i)), part.count(i), Integer::sum);
                }
            }
        }
        for (int i = 0; i <= MAX_DEPTH; i++) {
            reachable.add(new HashMap<>());
            reachableIngredients.add(new IdentityHashMap<>());
        }
        stock.replaceAll((key, count) -> Math.max(0, count - reserved.applyAsInt(key.stack)));
    }

    /**
     * Grobe Vorprüfung ohne Mengen: Lässt sich das mit so vielen Zwischenschritten überhaupt aus dem Lager herleiten?
     * Ohne sie würde die Suche in großen Modpacks tausende aussichtslose Rezepte durchprobieren.
     */
    private boolean reachable(Item item, int depth) {
        Boolean known = reachable.get(depth).get(item);
        if (known == null) {
            // Erst einmal nein, damit Kreise wie Barren und Block enden.
            reachable.get(depth).put(item, false);
            known = index.of(item).stream().anyMatch(source -> reachable(source, depth));
            reachable.get(depth).put(item, known);
        }
        return known;
    }

    private boolean reachable(RecipeIndex.Source source, int depth) {
        return (smelter || !source.smelting()) && source.grid().stream().allMatch(in -> in.isEmpty() || reachable(in, depth));
    }

    private boolean reachable(Ingredient ingredient, int depth) {
        Boolean known = reachableIngredients.get(depth).get(ingredient);
        if (known == null) {
            known = stock.entrySet().stream().anyMatch(entry -> entry.getValue() > 0 && ingredient.test(entry.getKey().stack));
            for (ItemStack candidate : known || depth == 0 ? new ItemStack[0] : ingredient.getItems()) {
                if (reachable(candidate.getItem(), depth - 1)) {
                    known = true;
                    break;
                }
            }
            reachableIngredients.get(depth).put(ingredient, known);
        }
        return known;
    }

    /** Sucht erst ohne, dann mit immer mehr Zwischenschritten. Damit gewinnt der kürzeste Weg. */
    @Nullable
    public Plan plan(ItemStack target, @Nullable ResourceLocation chosen) {
        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            steps = 0;
            State start = new State(new HashMap<>(stock), new HashMap<>());
            Set<Item> path = new HashSet<>();
            path.add(target.getItem());
            for (RecipeIndex.Source source : index.of(target.getItem())) {
                if (chosen != null && !source.holder().id().equals(chosen)) {
                    continue;
                }
                State done = make(source, target, true, start, depth, path);
                if (done != null) {
                    Plan plan = toPlan(target, done);
                    if (plan.output > 0) {
                        return plan;
                    }
                }
            }
        }
        return null;
    }

    private Plan toPlan(ItemStack target, State done) {
        List<Amount> uses = new ArrayList<>();
        List<Amount> makes = new ArrayList<>();
        int output = 0;
        Set<Key> keys = new HashSet<>(stock.keySet());
        keys.addAll(done.have.keySet());
        for (Key key : keys) {
            int change = done.have.getOrDefault(key, 0) - stock.getOrDefault(key, 0);
            if (change < 0) {
                uses.add(new Amount(key.stack, -change));
            } else if (change > 0) {
                makes.add(new Amount(key.stack, change));
                if (ItemStack.isSameItemSameComponents(key.stack, target)) {
                    output = change;
                }
            }
        }
        List<Amount> bonus = done.bonus.entrySet().stream().map(e -> new Amount(e.getKey().stack, e.getValue())).toList();
        return new Plan(uses, makes, uses.isEmpty() ? 0 : output, done.crafts, done.smelts, bonus);
    }

    @Nullable
    private State make(RecipeIndex.Source source, ItemStack target, boolean exact, State before, int depth, Set<Item> path) {
        if (++steps > MAX_STEPS || !reachable(source, depth)) {
            return null;
        }
        State state = before.copy();
        List<ItemStack> inputs = new ArrayList<>();
        for (Ingredient ingredient : source.grid()) {
            if (ingredient.isEmpty()) {
                inputs.add(ItemStack.EMPTY);
                continue;
            }
            ItemStack taken = take(ingredient, state);
            if (taken == null && depth > 0) {
                State helped = help(ingredient, state, depth - 1, path);
                if (helped != null) {
                    state = helped;
                    taken = take(ingredient, state);
                }
            }
            if (taken == null) {
                return null;
            }
            inputs.add(taken);
        }
        ItemStack result = assemble(source, inputs, state);
        boolean right = exact ? ItemStack.isSameItemSameComponents(result, target) : result.is(target.getItem());
        return result.isEmpty() || !right ? null : state;
    }

    private ItemStack assemble(RecipeIndex.Source source, List<ItemStack> inputs, State state) {
        ItemStack result;
        if (source.holder().value() instanceof AbstractCookingRecipe cooking) {
            SingleRecipeInput input = new SingleRecipeInput(inputs.getFirst());
            if (!cooking.matches(input, level)) {
                return ItemStack.EMPTY;
            }
            result = cooking.assemble(input, level.registryAccess());
            state.smelts++;
            if (!result.isEmpty() && (inputs.getFirst().is(Tags.Items.RAW_MATERIALS) || inputs.getFirst().is(Tags.Items.ORES))) {
                state.bonus.merge(new Key(result.copyWithCount(1)), result.getCount(), Integer::sum);
            }
        } else {
            CraftingRecipe recipe = (CraftingRecipe) source.holder().value();
            CraftingInput input = CraftingInput.of(source.width(), source.height(), inputs);
            if (!recipe.matches(input, level)) {
                return ItemStack.EMPTY;
            }
            result = recipe.assemble(input, level.registryAccess());
            NonNullList<ItemStack> rest = recipe.getRemainingItems(input);
            for (ItemStack stack : rest) {
                if (!stack.isEmpty()) {
                    state.add(stack, stack.getCount());
                }
            }
            state.crafts++;
        }
        if (!result.isEmpty()) {
            state.add(result, result.getCount());
        }
        return result;
    }

    /** Nimmt das Passende, von dem am meisten da ist. */
    @Nullable
    private static ItemStack take(Ingredient ingredient, State state) {
        Key best = null;
        int most = 0;
        for (Map.Entry<Key, Integer> entry : state.have.entrySet()) {
            if (entry.getValue() > most && ingredient.test(entry.getKey().stack)) {
                best = entry.getKey();
                most = entry.getValue();
            }
        }
        if (best == null) {
            return null;
        }
        state.have.put(best, most - 1);
        return best.stack.copy();
    }

    @Nullable
    private State help(Ingredient ingredient, State state, int depth, Set<Item> path) {
        for (ItemStack candidate : ingredient.getItems()) {
            if (!path.add(candidate.getItem())) {
                continue;
            }
            try {
                for (RecipeIndex.Source source : index.of(candidate.getItem())) {
                    State made = make(source, candidate, false, state, depth, path);
                    if (made != null) {
                        return made;
                    }
                }
            } finally {
                path.remove(candidate.getItem());
            }
        }
        return null;
    }

    /** Die erste Zutat, die weder da ist noch gebaut werden kann, als Beispiel zum Anzeigen. */
    public ItemStack missing(ItemStack target, @Nullable ResourceLocation chosen) {
        for (RecipeIndex.Source source : index.of(target.getItem())) {
            if (chosen != null && !source.holder().id().equals(chosen) || source.smelting() && !smelter) {
                continue;
            }
            State state = new State(new HashMap<>(stock), new HashMap<>());
            Set<Item> path = new HashSet<>();
            path.add(target.getItem());
            for (Ingredient ingredient : source.grid()) {
                if (ingredient.isEmpty() || take(ingredient, state) != null) {
                    continue;
                }
                steps = 0;
                State helped = help(ingredient, state, 2, path);
                if (helped == null) {
                    ItemStack[] options = ingredient.getItems();
                    return options.length == 0 ? ItemStack.EMPTY : options[0].copyWithCount(1);
                }
                state = helped;
                take(ingredient, state);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Ob dieser Gegenstand nur aus dem Ofen kommt. */
    public boolean onlySmelted(ItemStack target) {
        List<RecipeIndex.Source> sources = index.of(target.getItem());
        return !sources.isEmpty() && sources.stream().allMatch(RecipeIndex.Source::smelting);
    }
}
