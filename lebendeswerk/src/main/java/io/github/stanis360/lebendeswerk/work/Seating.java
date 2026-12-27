package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Sucht den besten Platz für ein Organ. Dabei darf es andere umsetzen, solange danach noch alles geht, was vorher ging. */
public final class Seating {
    private final ItemStack[] organs;
    private final int stage;
    private final IntPredicate hosts;
    /** Welche Nachbarn ein Organ für seine Wege haben kann. */
    private final Map<Organ, Set<Set<Organ>>> uses = new EnumMap<>(Organ.class);
    private final Set<Set<Organ>> before;
    private ItemStack @Nullable [] best;
    private double most = Double.NEGATIVE_INFINITY;
    private double loss;

    private Seating(ItemStack[] organs, int stage, IntPredicate hosts, Ways ways) {
        this.organs = organs;
        this.stage = stage;
        this.hosts = hosts;
        for (Organ organ : Organ.values()) {
            Set<Set<Organ>> all = new HashSet<>();
            ways.programs(organ).forEach(program -> program.ways.stream().filter(way -> !way.near().isEmpty()).forEach(way -> all.add(way.near())));
            uses.put(organ, all);
        }
        before = pairs(organs);
    }

    /**
     * {@code fresh} ist ein neues Organ oder leer, wenn eines im Haus umziehen soll. {@code beside} ist das Organ, neben dem es sitzen muss, oder null.
     * Ist alles voll, fehlt danach eines, das es doppelt gab, siehe {@link #leftover}. Null, wenn es nicht geht.
     */
    public static ItemStack @Nullable [] seat(ItemStack[] organs, int stage, IntPredicate hosts, Ways ways, Organ organ, @Nullable Organ beside, ItemStack fresh) {
        Seating seating = new Seating(organs, stage, hosts, ways);
        if (fresh.isEmpty()) {
            seating.move(organ, beside);
        } else {
            seating.add(organ, beside, fresh);
        }
        return seating.best;
    }

    private boolean free(int c) {
        return WorkMath.open(stage, c) && hosts.test(c) && organs[c].isEmpty();
    }

    private boolean usable(int c) {
        return WorkMath.open(stage, c) && hosts.test(c);
    }

    private void add(Organ organ, @Nullable Organ beside, ItemStack fresh) {
        for (int c = 0; c < organs.length; c++) {
            if (free(c)) {
                ItemStack[] next = organs.clone();
                next[c] = fresh;
                rate(next, organ, beside);
            }
        }
        if (best != null) {
            return;
        }
        // Kein freier Raum an der richtigen Stelle: Jemand anders macht Platz.
        for (int c = 0; c < organs.length; c++) {
            for (int f = 0; f < organs.length && usable(c) && !organs[c].isEmpty(); f++) {
                if (free(f)) {
                    ItemStack[] next = organs.clone();
                    next[f] = organs[c];
                    next[c] = fresh;
                    rate(next, organ, beside);
                }
            }
        }
        if (best != null) {
            return;
        }
        // Alles voll: Ein Organ, das es doppelt gibt, kommt heraus. Sein Raum ist dann der freie.
        for (int out = 0; out < organs.length; out++) {
            Organ twin = OrganItem.organ(organs[out]);
            int same = 0;
            for (ItemStack other : organs) {
                same += OrganItem.organ(other) == twin ? 1 : 0;
            }
            if (!usable(out) || twin == null || same < 2) {
                continue;
            }
            // Lieber ein schwaches abgeben als ein verbessertes.
            loss = OrganItem.level(organs[out]) - 1;
            for (int c = 0; c < organs.length; c++) {
                if (usable(c) && !organs[c].isEmpty()) {
                    ItemStack[] next = organs.clone();
                    next[out] = organs[c];
                    next[c] = fresh;
                    rate(next, organ, beside);
                }
            }
        }
    }

    /** Das Organ, das bei der neuen Ordnung übrig bleibt, oder nichts. */
    public static ItemStack leftover(ItemStack[] before, ItemStack[] after) {
        for (ItemStack stack : before) {
            if (!stack.isEmpty() && Arrays.stream(after).noneMatch(other -> other == stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private void move(Organ organ, @Nullable Organ beside) {
        for (int a = 0; a < organs.length; a++) {
            Organ self = OrganItem.organ(organs[a]);
            if (!usable(a) || self != organ && self != beside || self == null) {
                continue;
            }
            for (int b = 0; b < organs.length; b++) {
                if (b != a && usable(b)) {
                    ItemStack[] next = organs.clone();
                    next[a] = organs[b];
                    next[b] = organs[a];
                    rate(next, organ, beside);
                }
            }
        }
    }

    private void rate(ItemStack[] next, Organ organ, @Nullable Organ beside) {
        boolean fits = beside == null;
        double sum = -loss;
        for (int c = 0; c < next.length; c++) {
            Organ self = WorkMath.open(stage, c) ? OrganItem.organ(next[c]) : null;
            if (self == null) {
                continue;
            }
            fits |= self == beside && Metabolism.neighbours(i -> next[i], stage, c).contains(organ);
            if (self.works) {
                sum += Metabolism.speed(i -> next[i], stage, c, self, OrganItem.level(next[c])) / WorkMath.speed(OrganItem.level(next[c]));
            }
        }
        if (fits && sum > most && pairs(next).containsAll(before)) {
            most = sum;
            best = next;
        }
    }

    /** Welche Nachbarschaften, auf die es bei einem Weg ankommt, gerade bestehen. */
    private Set<Set<Organ>> pairs(ItemStack[] all) {
        Set<Set<Organ>> out = new HashSet<>();
        for (int c = 0; c < all.length; c++) {
            Organ self = WorkMath.open(stage, c) ? OrganItem.organ(all[c]) : null;
            if (self == null) {
                continue;
            }
            Set<Organ> near = Metabolism.neighbours(i -> all[i], stage, c);
            for (Set<Organ> needed : uses.get(self)) {
                if (near.containsAll(needed)) {
                    Set<Organ> pair = new HashSet<>(needed);
                    pair.add(self);
                    out.add(pair);
                }
            }
        }
        return out;
    }
}
