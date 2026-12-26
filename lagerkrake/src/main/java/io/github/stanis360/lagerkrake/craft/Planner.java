package io.github.stanis360.lagerkrake.craft;

import io.github.stanis360.lagerkrake.store.ItemKey;
import io.github.stanis360.lagerkrake.store.Stock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/** Rechnet aus, welche gelernten Rezepte für einen Auftrag nötig sind und was dafür fehlt. */
public final class Planner {
    private static final int MAX_DEPTH = 10;
    /** Bricht bei verschachtelten Rezepten ab, die sonst den Server aufhielten. */
    private static final int MAX_WORK = 40_000;

    public record Plan(Map<Integer, Integer> steps, Map<ItemKey, Long> missing) {
        public boolean possible() {
            return missing.isEmpty();
        }
    }

    private final Level level;
    private final Collection<Known> recipes;
    private final Stock stock;
    /** Schritte in der Reihenfolge, in der sie gebraucht werden. */
    private final Map<Integer, Integer> steps = new LinkedHashMap<>();
    private final Map<ItemKey, Long> missing = new LinkedHashMap<>();
    /** Was sich einmal nicht beschaffen ließ, geht auch später nicht, denn das Lager wird nur leerer. */
    private final Map<ItemKey, Map<ItemKey, Long>> hopeless = new HashMap<>();
    private final Deque<Known> path = new ArrayDeque<>();
    private final List<Runnable> undo = new ArrayList<>();
    private int work;

    private Planner(Level level, Collection<Known> recipes, Stock stock) {
        this.level = level;
        this.recipes = recipes;
        this.stock = stock;
    }

    /** {@code stock} wird dabei verändert. */
    public static Plan plan(Level level, Collection<Known> recipes, Stock stock, Known wanted, int times) {
        Planner planner = new Planner(level, recipes, stock);
        for (int i = 0; i < times; i++) {
            planner.run(wanted);
            planner.undo.clear();
            if (planner.work > MAX_WORK) {
                planner.missing.putIfAbsent(ItemKey.of(wanted.result), (long) times - i);
                break;
            }
        }
        return new Plan(planner.steps, planner.missing);
    }

    private void run(Known recipe) {
        Blueprint blueprint = recipe.blueprint(level);
        if (blueprint == null) {
            missing.merge(ItemKey.of(recipe.result), 1L, Long::sum);
            return;
        }
        path.push(recipe);
        for (int i = 0; i < 9; i++) {
            if (!recipe.pattern[i].isEmpty()) {
                need(recipe.pattern[i], blueprint.fields().get(i));
            }
        }
        path.pop();
        change(recipe.result, recipe.result.getCount());
        for (ItemStack rest : blueprint.remains(recipe.pattern)) {
            if (!rest.isEmpty()) {
                change(rest, rest.getCount());
            }
        }
        steps.merge(recipe.id, 1, Integer::sum);
        undo.add(() -> steps.computeIfPresent(recipe.id, (id, count) -> count > 1 ? count - 1 : null));
    }

    private void need(ItemStack exact, Ingredient field) {
        work++;
        ItemStack found = Choice.pick(stock, exact, field);
        // Was herauskommen soll, wird nicht erst zerlegt, sonst dreht sie sich im Kreis: Block, Barren, Block.
        boolean circle = path.size() > 1 && ItemStack.isSameItemSameComponents(found, path.getLast().result);
        if (!found.isEmpty() && !circle) {
            change(found, -1);
            return;
        }
        ItemKey key = ItemKey.of(exact);
        Map<ItemKey, Long> known = hopeless.get(key);
        if (known != null || work > MAX_WORK) {
            fail(known == null ? Map.of(key, 1L) : known);
            return;
        }
        Map<ItemKey, Long> before = new LinkedHashMap<>(missing);
        Map<ItemKey, Long> reason = null;
        if (path.size() < MAX_DEPTH) {
            for (Known candidate : candidates(exact, field)) {
                missing.clear();
                int mark = undo.size();
                run(candidate);
                if (missing.isEmpty()) {
                    missing.putAll(before);
                    change(candidate.result, -1);
                    return;
                }
                if (reason == null) {
                    reason = new LinkedHashMap<>(missing);
                }
                rollBack(mark);
            }
        }
        missing.clear();
        missing.putAll(before);
        if (reason == null) {
            reason = Map.of(key, 1L);
        }
        if (path.size() == 1) {
            hopeless.put(key, reason);
        }
        fail(reason);
    }

    private List<Known> candidates(ItemStack exact, Ingredient field) {
        List<Known> same = new ArrayList<>();
        List<Known> other = new ArrayList<>();
        for (Known recipe : recipes) {
            if (!path.contains(recipe)) {
                if (ItemStack.isSameItemSameComponents(recipe.result, exact)) {
                    same.add(recipe);
                } else if (recipe.result.isComponentsPatchEmpty() && field.test(recipe.result)) {
                    other.add(recipe);
                }
            }
        }
        same.addAll(other);
        return same;
    }

    private void fail(Map<ItemKey, Long> reason) {
        reason.forEach((key, count) -> missing.merge(key, count, Long::sum));
    }

    private void change(ItemStack stack, long amount) {
        stock.add(stack, amount);
        undo.add(() -> stock.add(stack, -amount));
    }

    private void rollBack(int mark) {
        while (undo.size() > mark) {
            undo.removeLast().run();
        }
    }
}
