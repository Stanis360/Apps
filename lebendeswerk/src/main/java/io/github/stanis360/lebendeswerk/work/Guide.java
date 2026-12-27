package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Findet zu jedem Ding und jedem Saft den Weg durch das Haus und sagt, was dafür noch fehlt. */
public final class Guide {
    private static final String JUICE = "juice/";
    private static final String ITEM = "item/";

    /** Was man haben will: ein Gegenstand oder ein Saft. */
    public record Goal(@Nullable Item item, @Nullable String juice) {
        public static Goal of(ItemStack stack) {
            return new Goal(stack.getItem(), null);
        }

        public static Goal of(String juice) {
            return new Goal(null, juice);
        }

        public String key() {
            return item != null ? ITEM + BuiltInRegistries.ITEM.getKey(item) : JUICE + juice;
        }

        @Nullable
        public static Goal parse(String key) {
            if (key.startsWith(JUICE)) {
                return of(key.substring(JUICE.length()));
            }
            ResourceLocation id = key.startsWith(ITEM) ? ResourceLocation.tryParse(key.substring(ITEM.length())) : null;
            return id == null ? null : BuiltInRegistries.ITEM.getOptional(id).map(item -> new Goal(item, null)).orElse(null);
        }

        public Component name() {
            return item != null ? item.getDescription() : Juices.name(juice);
        }
    }

    public enum State {
        ON(0), OFF(1), NEAR(100), NO_ORGAN(10_000);

        final int cost;

        State(int cost) {
            this.cost = cost;
        }
    }

    /** Ein Schritt. {@code chamber} ist der Raum, in dem er läuft oder am ehesten laufen könnte, oder -1. */
    public record Step(Way way, State state, int chamber) {}

    public record Plan(List<Step> steps) {
        int cost() {
            return steps.stream().mapToInt(step -> step.state.cost).sum();
        }

        public State worst() {
            return steps.stream().map(Step::state).max(Comparator.naturalOrder()).orElse(State.NO_ORGAN);
        }
    }

    private final Ways ways;
    private final Map<Goal, List<Way>> sources = new LinkedHashMap<>();
    public final List<Goal> goals;

    public Guide(Ways ways) {
        this.ways = ways;
        Map<Goal, Integer> order = new HashMap<>();
        for (Organ organ : Organ.values()) {
            for (Ways.Program program : ways.programs(organ)) {
                for (Way way : program.ways) {
                    way.makes().forEach(made -> source(Goal.of(made), way, order));
                    way.juices().keySet().forEach(juice -> source(Goal.of(juice), way, order));
                }
            }
        }
        List<Goal> all = new ArrayList<>(sources.keySet());
        all.sort(Comparator.comparingInt((Goal goal) -> order.get(goal)).thenComparing(goal -> goal.name().getString()));
        goals = Collections.unmodifiableList(all);
    }

    private void source(Goal goal, Way way, Map<Goal, Integer> order) {
        List<Way> list = sources.computeIfAbsent(goal, k -> new ArrayList<>());
        if (!list.contains(way)) {
            list.add(way);
        }
        // Lebende Metalle zuerst, dann der Anzug, Erz und Barren. Ofenrezepte und Säfte stehen hinten.
        int group = goal.juice != null ? 9 : switch (way.organ()) {
            case LIVER -> 0;
            case ARMS -> 1;
            case MARROW -> 3;
            case STOMACH -> way.program().equals(Ways.ORE) ? 3 : 4;
            case EMBER -> way.program().equals(Ways.INGOTS) ? 2 : 6;
            default -> 5;
        };
        order.merge(goal, group * 1000 + (group == 0 ? (int) (way.work() * 10) : 0), Math::min);
    }

    public boolean knows(Goal goal) {
        return sources.containsKey(goal);
    }

    /** Der Weg, der in diesem Haus am wenigsten braucht, oder null. */
    @Nullable
    public Plan plan(Goal goal, IntFunction<ItemStack> organs, int stage) {
        return plan(goal, organs, stage, new HashMap<>(), new HashSet<>());
    }

    @Nullable
    private Plan plan(Goal goal, IntFunction<ItemStack> organs, int stage, Map<Goal, Plan> known, Set<Goal> open) {
        if (known.containsKey(goal)) {
            return known.get(goal);
        }
        if (!open.add(goal)) {
            return null;
        }
        Plan best = null;
        for (Way way : sources.getOrDefault(goal, List.of())) {
            Step last = step(way, organs, stage);
            if (last == null) {
                continue;
            }
            List<Step> steps = new ArrayList<>();
            boolean whole = true;
            for (String drink : way.drinks().keySet()) {
                if (drink.equals(Juices.WATER)) {
                    continue;
                }
                Plan before = plan(Goal.of(drink), organs, stage, known, open);
                if (before == null) {
                    whole = false;
                    break;
                }
                before.steps.stream().filter(step -> !steps.contains(step)).forEach(steps::add);
            }
            if (whole) {
                steps.add(last);
                Plan plan = new Plan(List.copyOf(steps));
                if (best == null || better(plan, best)) {
                    best = plan;
                }
            }
        }
        open.remove(goal);
        // Mitten in einem Kreis ist das Ergebnis nur vorläufig.
        if (open.isEmpty() || best != null) {
            known.put(goal, best);
        }
        return best;
    }

    private static boolean better(Plan a, Plan b) {
        int cost = Integer.compare(a.cost(), b.cost());
        if (cost == 0) {
            cost = Integer.compare(a.steps.size(), b.steps.size());
        }
        Way x = a.steps.getLast().way;
        Way y = b.steps.getLast().way;
        if (cost == 0) {
            // Roherz kennt jeder, Erzblöcke braucht man selten.
            cost = Boolean.compare(!x.id().contains("/raw/"), !y.id().contains("/raw/"));
        }
        return cost == 0 ? x.rank() > y.rank() : cost < 0;
    }

    /** Wie es um einen Weg steht. Null, wenn ihn hier kein Organ geht, weil ein besserer möglich ist. */
    @Nullable
    private Step step(Way way, IntFunction<ItemStack> organs, int stage) {
        Ways.Program program = ways.program(way.organ(), way.program());
        Step best = null;
        boolean replaced = false;
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            ItemStack stack = WorkMath.open(stage, c) ? organs.apply(c) : ItemStack.EMPTY;
            if (OrganItem.organ(stack) != way.organ()) {
                continue;
            }
            Set<Organ> near = Metabolism.neighbours(organs, stage, c);
            if (!way.makes().isEmpty() && program.ways.stream().anyMatch(other -> other.makes().isEmpty() && other.rank() > way.rank() && other.allowed(near)
                    && Recipe.goal(other).equals(Recipe.goal(way)))) {
                replaced = true;
                continue;
            }
            State state = !way.allowed(near) ? State.NEAR : OrganItem.enabled(stack, program) ? State.ON : State.OFF;
            if (best == null || state.compareTo(best.state) < 0) {
                best = new Step(way, state, c);
            }
        }
        return best != null ? best : replaced ? null : new Step(way, State.NO_ORGAN, -1);
    }
}
