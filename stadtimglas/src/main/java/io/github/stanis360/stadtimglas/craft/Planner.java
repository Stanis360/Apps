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

    /** Was ein Durchgang verbraucht und ergibt, dazu die nötigen Arbeitspunkte. Der Bonus gilt je Stück rohem Erz, das dabei geschmolzen wird. */
    public record Plan(List<Amount> uses, List<Amount> makes, int output, int craftWork, int smeltWork, List<Amount> oreBonus) {}

    /**
     * Der Zwischenstand der Suche. Statt ihn für jeden Versuch zu kopieren, merkt er sich jede Änderung und nimmt sie
     * bei einem Fehlschlag zurück. Bei vollem Lager ist das um ein Vielfaches schneller.
     */
    private static final class State {
        private record Change(Map<Key, Integer> map, Key key, @Nullable Integer before) {}

        /** Nur was sich geändert hat. Der Rest steht in {@link #base}. */
        final Map<Key, Integer> have = new HashMap<>();
        private final ToIntFunction<Key> base;
        final Map<Key, Integer> bonus = new HashMap<>();
        private final List<Change> changes = new ArrayList<>();
        int craftWork;
        int smeltWork;

        State(ToIntFunction<Key> base) {
            this.base = base;
        }

        int count(Key key) {
            Integer changed = have.get(key);
            return changed != null ? changed : base.applyAsInt(key);
        }

        void add(Key key, int count) {
            changes.add(new Change(have, key, have.get(key)));
            have.put(key, count(key) + count);
        }

        void add(Map<Key, Integer> map, Key key, int count) {
            changes.add(new Change(map, key, map.get(key)));
            map.merge(key, count, Integer::sum);
        }

        int mark() {
            return changes.size();
        }

        void undo(int mark, int craftBefore, int smeltBefore) {
            while (changes.size() > mark) {
                Change change = changes.removeLast();
                if (change.before == null) {
                    change.map.remove(change.key);
                } else {
                    change.map.put(change.key, change.before);
                }
            }
            craftWork = craftBefore;
            smeltWork = smeltBefore;
        }
    }

    /** Welche der bekannten Gegenstände zu einer Zutat passen. Jeder wird je Zutat nur einmal geprüft. */
    private static final class Matches {
        final List<Key> keys = new ArrayList<>();
        /** Fehlt bei Zutaten, die mehr als den Gegenstand selbst prüfen. */
        @Nullable
        final Set<Item> items;
        int checked;

        Matches(Ingredient ingredient) {
            if (ingredient.isSimple()) {
                items = new HashSet<>();
                for (ItemStack option : ingredient.getItems()) {
                    items.add(option.getItem());
                }
            } else {
                items = null;
            }
        }
    }

    private final Level level;
    private final RecipeIndex index;
    private final boolean smelter;
    private final int tier;
    private final Map<Key, Integer> stock = new HashMap<>();
    /** Gemerkte Antworten von {@link #reachable}, je Zahl der erlaubten Zwischenschritte. */
    private final List<Map<Item, Boolean>> reachable = new ArrayList<>();
    private final List<Map<Ingredient, Boolean>> reachableIngredients = new ArrayList<>();
    private final Map<Ingredient, Matches> matches = new IdentityHashMap<>();
    /** Was im ME-Netz liegt. Das sind oft tausende Sorten, darum wird nur nachgeschlagen, was ein Rezept wirklich braucht. */
    private final Map<Item, Long> network;
    private final ToIntFunction<ItemStack> reserved;
    /** Alles, was im Lager liegt oder bei der Suche entstanden ist. Wird nur länger. */
    private final List<Key> known = new ArrayList<>();
    private final Set<Key> knownSet = new HashSet<>();
    private int steps;

    public Planner(Level level, int tier, boolean smelter, List<Stock> stocks, ToIntFunction<ItemStack> reserved) {
        this(level, tier, smelter, stocks, Map.of(), reserved);
    }

    /** Reserviert ist, was andere Aufträge behalten wollen. Das sieht der Planer gar nicht erst. */
    public Planner(Level level, int tier, boolean smelter, List<Stock> stocks, Map<Item, Long> network, ToIntFunction<ItemStack> reserved) {
        this.level = level;
        this.tier = tier;
        this.smelter = smelter;
        this.network = network;
        this.reserved = reserved;
        index = RecipeIndex.get(level);
        for (Stock part : stocks) {
            for (int i = 0; i < Stock.SLOTS; i++) {
                if (part.count(i) > 0) {
                    stock.merge(new Key(part.kind(i)), part.count(i), Integer::sum);
                }
            }
        }
        stock.replaceAll((key, count) -> count + inNetwork(key));
        for (int i = 0; i <= MAX_DEPTH; i++) {
            reachable.add(new HashMap<>());
            reachableIngredients.add(new IdentityHashMap<>());
        }
        stock.replaceAll((key, count) -> Math.max(0, count - reserved.applyAsInt(key.stack)));
        stock.values().removeIf(count -> count == 0);
        stock.keySet().forEach(this::learn);
    }

    private void learn(Key key) {
        if (knownSet.add(key)) {
            known.add(key);
        }
    }

    private int inNetwork(Key key) {
        return key.stack.isComponentsPatchEmpty() ? (int) Math.min(network.getOrDefault(key.stack.getItem(), 0L), Integer.MAX_VALUE / 4) : 0;
    }

    /** Wie viel vor dem Planen da ist, ohne was andere Aufträge behalten wollen. */
    private int base(Key key) {
        Integer here = stock.get(key);
        if (here == null) {
            int there = network.isEmpty() ? 0 : inNetwork(key);
            here = there == 0 ? 0 : Math.max(0, there - reserved.applyAsInt(key.stack));
            if (there > 0) {
                stock.put(key, here);
            }
        }
        return here;
    }

    private List<Key> matching(Ingredient ingredient) {
        Matches found = matches.get(ingredient);
        if (found == null) {
            found = new Matches(ingredient);
            matches.put(ingredient, found);
            if (!network.isEmpty()) {
                for (ItemStack option : ingredient.getItems()) {
                    if (network.containsKey(option.getItem())) {
                        learn(new Key(new ItemStack(option.getItem())));
                    }
                }
            }
        }
        for (; found.checked < known.size(); found.checked++) {
            Key key = known.get(found.checked);
            if (found.items != null ? found.items.contains(key.stack.getItem()) : ingredient.test(key.stack)) {
                found.keys.add(key);
            }
        }
        return found.keys;
    }

    /**
     * Grobe Vorprüfung ohne Mengen: Lässt sich das mit so vielen Zwischenschritten überhaupt aus dem Lager herleiten?
     * Ohne sie würde die Suche in großen Modpacks tausende aussichtslose Rezepte durchprobieren.
     */
    private boolean reachable(Item item, int depth) {
        Boolean answer = reachable.get(depth).get(item);
        if (answer == null) {
            answer = false;
            for (RecipeIndex.Source source : index.of(item)) {
                if (reachable(source, depth)) {
                    answer = true;
                    break;
                }
            }
            reachable.get(depth).put(item, answer);
        }
        return answer;
    }

    private boolean usable(RecipeIndex.Source source) {
        return source.tier() <= tier && (smelter || !source.smelting());
    }

    private boolean reachable(RecipeIndex.Source source, int depth) {
        if (!usable(source)) {
            return false;
        }
        for (Ingredient ingredient : source.grid()) {
            if (!ingredient.isEmpty() && !reachable(ingredient, depth)) {
                return false;
            }
        }
        return true;
    }

    private boolean reachable(Ingredient ingredient, int depth) {
        Boolean answer = reachableIngredients.get(depth).get(ingredient);
        if (answer == null) {
            answer = !matching(ingredient).isEmpty();
            if (!answer && depth > 0) {
                for (ItemStack candidate : ingredient.getItems()) {
                    if (reachable(candidate.getItem(), depth - 1)) {
                        answer = true;
                        break;
                    }
                }
            }
            reachableIngredients.get(depth).put(ingredient, answer);
        }
        return answer;
    }

    /** Sucht erst ohne, dann mit immer mehr Zwischenschritten. Damit gewinnt der kürzeste Weg. */
    @Nullable
    public Plan plan(ItemStack target, @Nullable ResourceLocation chosen) {
        List<RecipeIndex.Source> sources = index.of(target.getItem()).stream()
                .filter(source -> chosen == null || source.holder().id().equals(chosen)).toList();
        if (!network.isEmpty()) {
            // In einem vollen ME-Lager liegt für fast jedes ausgefallene Rezept etwas. Darum gewinnt dort das naheliegende
            // Rezept, auch wenn es Zwischenschritte braucht. Sonst zerlegte die Stadt klebrige Kolben, um Kolben zu bauen.
            for (RecipeIndex.Source source : sources) {
                for (int depth = 0; depth <= MAX_DEPTH; depth++) {
                    Plan plan = plan(target, List.of(source), depth);
                    if (plan != null) {
                        return plan;
                    }
                }
            }
            return null;
        }
        for (int depth = 0; depth <= MAX_DEPTH; depth++) {
            Plan plan = plan(target, sources, depth);
            if (plan != null) {
                return plan;
            }
        }
        return null;
    }

    @Nullable
    private Plan plan(ItemStack target, List<RecipeIndex.Source> sources, int depth) {
        steps = 0;
        State state = new State(this::base);
        Set<Item> path = new HashSet<>();
        path.add(target.getItem());
        for (RecipeIndex.Source source : sources) {
            if (make(source, target, true, state, depth, path)) {
                Plan plan = toPlan(target, state);
                if (plan.output > 0) {
                    return plan;
                }
                state.undo(0, 0, 0);
            }
        }
        return null;
    }

    private Plan toPlan(ItemStack target, State done) {
        List<Amount> uses = new ArrayList<>();
        List<Amount> makes = new ArrayList<>();
        int output = 0;
        for (Key key : done.have.keySet()) {
            int change = done.count(key) - base(key);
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
        return new Plan(uses, makes, uses.isEmpty() ? 0 : output, done.craftWork, done.smeltWork, bonus);
    }

    /** Baut einmal nach diesem Rezept. Klappt es nicht, ist der Zwischenstand danach wieder der alte. */
    private boolean make(RecipeIndex.Source source, ItemStack target, boolean exact, State state, int depth, Set<Item> path) {
        if (steps > MAX_STEPS || !reachable(source, depth)) {
            return false;
        }
        steps++;
        int mark = state.mark();
        int craftWork = state.craftWork;
        int smeltWork = state.smeltWork;
        List<ItemStack> inputs = new ArrayList<>(source.grid().size());
        for (Ingredient ingredient : source.grid()) {
            if (ingredient.isEmpty()) {
                inputs.add(ItemStack.EMPTY);
                continue;
            }
            ItemStack taken = take(ingredient, state);
            if (taken == null && depth > 0 && help(ingredient, state, depth - 1, path)) {
                taken = take(ingredient, state);
            }
            if (taken == null) {
                state.undo(mark, craftWork, smeltWork);
                return false;
            }
            inputs.add(taken);
        }
        ItemStack result;
        try {
            result = assemble(source, inputs, state);
        } catch (RuntimeException e) {
            // Ein fremdes Rezept, das nur an seiner eigenen Werkbank funktioniert, darf die Stadt nicht mitreißen.
            result = ItemStack.EMPTY;
        }
        if (result.isEmpty() || !(exact ? ItemStack.isSameItemSameComponents(result, target) : result.is(target.getItem()))) {
            state.undo(mark, craftWork, smeltWork);
            return false;
        }
        return true;
    }

    private void put(State state, ItemStack stack) {
        Key key = new Key(stack.copyWithCount(1));
        learn(key);
        state.add(key, stack.getCount());
    }

    private ItemStack assemble(RecipeIndex.Source source, List<ItemStack> inputs, State state) {
        ItemStack result;
        if (source.holder().value() instanceof AbstractCookingRecipe cooking) {
            SingleRecipeInput input = new SingleRecipeInput(inputs.getFirst());
            if (!cooking.matches(input, level)) {
                return ItemStack.EMPTY;
            }
            result = cooking.assemble(input, level.registryAccess());
            state.smeltWork += source.work();
            if (!result.isEmpty() && (inputs.getFirst().is(Tags.Items.RAW_MATERIALS) || inputs.getFirst().is(Tags.Items.ORES))) {
                state.add(state.bonus, new Key(result.copyWithCount(1)), result.getCount());
            }
        } else if (source.cityOnly()) {
            result = source.result().copy();
            state.craftWork += source.work();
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
                    put(state, stack);
                }
            }
            state.craftWork += source.work();
        }
        if (!result.isEmpty()) {
            put(state, result);
        }
        return result;
    }

    /** Nimmt das Passende, von dem am meisten da ist. */
    @Nullable
    private ItemStack take(Ingredient ingredient, State state) {
        Key best = null;
        int most = 0;
        for (Key key : matching(ingredient)) {
            int count = state.count(key);
            if (count > most) {
                best = key;
                most = count;
            }
        }
        if (best == null) {
            return null;
        }
        state.add(best, -1);
        return best.stack.copy();
    }

    private boolean help(Ingredient ingredient, State state, int depth, Set<Item> path) {
        for (ItemStack candidate : ingredient.getItems()) {
            if (!reachable(candidate.getItem(), depth) || !path.add(candidate.getItem())) {
                continue;
            }
            try {
                for (RecipeIndex.Source source : index.of(candidate.getItem())) {
                    if (make(source, candidate, false, state, depth, path)) {
                        return true;
                    }
                }
            } finally {
                path.remove(candidate.getItem());
            }
        }
        return false;
    }

    /**
     * Was für das Rezept fehlt, dem am wenigsten fehlt, als Beispiel zum Anzeigen. Es gibt in großen Modpacks oft
     * viele Rezepte, und das naheliegende soll gewinnen.
     */
    public ItemStack missing(ItemStack target, @Nullable ResourceLocation chosen) {
        ItemStack best = ItemStack.EMPTY;
        double fewest = Double.MAX_VALUE;
        steps = 0;
        for (RecipeIndex.Source source : index.of(target.getItem())) {
            if (chosen != null && !source.holder().id().equals(chosen) || !usable(source)) {
                continue;
            }
            State state = new State(this::base);
            Set<Item> path = new HashSet<>();
            path.add(target.getItem());
            ItemStack first = ItemStack.EMPTY;
            int needed = 0;
            int lacking = 0;
            for (Ingredient ingredient : source.grid()) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                needed++;
                if (take(ingredient, state) != null || help(ingredient, state, 2, path) && take(ingredient, state) != null) {
                    continue;
                }
                lacking++;
                ItemStack[] options = ingredient.getItems();
                if (first.isEmpty() && options.length > 0) {
                    first = options[0].copyWithCount(1);
                }
            }
            if (!first.isEmpty() && (double) lacking / needed < fewest) {
                fewest = (double) lacking / needed;
                best = first;
            }
        }
        return best;
    }

    /** Ob das Material für diesen Gegenstand wohl da ist, höchstens über einen Zwischenschritt wie Bretter. Zählt keine Mengen. */
    public boolean seemsPossible(Item item) {
        return reachable(item, 1);
    }

    /** Die kleinste Stufe, ab der eine Stadt das kann. Null heißt, dass es kein Rezept gibt. */
    public static int tierFor(Level level, Item item, @Nullable ResourceLocation chosen) {
        return RecipeIndex.get(level).of(item).stream().filter(source -> chosen == null || source.holder().id().equals(chosen))
                .mapToInt(RecipeIndex.Source::tier).min().orElse(0);
    }

    /** Ob dieser Gegenstand normalerweise aus dem Ofen kommt. */
    public boolean usuallySmelted(ItemStack target, @Nullable ResourceLocation chosen) {
        for (RecipeIndex.Source source : index.of(target.getItem())) {
            if (chosen == null || source.holder().id().equals(chosen)) {
                return source.smelting();
            }
        }
        return false;
    }
}
