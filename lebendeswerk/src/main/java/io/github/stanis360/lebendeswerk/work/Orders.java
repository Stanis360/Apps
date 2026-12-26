package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * Aufträge von außen. Ihre Zutaten liegen nicht im Vorrat, sonst nähme sie ein anderes Organ. Auch der Saft zwischen zwei Schritten gehört nur dem
 * Auftrag. Beides steckt in den Zählern: Was ein Schritt fertig hat, darf der nächste verbrauchen.
 */
public final class Orders {
    /** Welche Aufträge das Haus annimmt. */
    public enum Mode {
        OFF, MAIN, ALL;

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    static final class Order {
        final String id;
        /** Fehlt, wenn es das Rezept nicht mehr gibt. Der Auftrag wartet dann. */
        @Nullable
        Recipe recipe;
        long portions;
        long[] done;

        Order(String id, @Nullable Recipe recipe) {
            this.id = id;
            this.recipe = recipe;
            done = new long[id.split(">").length];
        }

        long ready(int step) {
            long all = step == 0 ? portions * recipe.times()[0] : done[step - 1] * recipe.times()[step] / recipe.times()[step - 1];
            return all - done[step];
        }

        boolean finished() {
            int last = done.length - 1;
            return done[last] >= portions * recipe.times()[last];
        }
    }

    private static final int MOST = 4096;
    final List<Order> list = new ArrayList<>();
    /** Was fertig ist und zurück ins Netz soll. */
    public final Stock out = new Stock();

    public boolean isEmpty() {
        return list.isEmpty() && out.entries.isEmpty();
    }

    /** Nimmt gerade nichts mehr an, weil zu viel wartet oder das Fertige nicht abfließt. */
    public boolean busy() {
        return out.entries.size() >= WorkMath.KINDS || pending() >= MOST;
    }

    /** Portionen, die noch nicht fertig sind. */
    public long pending() {
        long n = 0;
        for (Order order : list) {
            int last = order.done.length - 1;
            n += order.recipe == null ? order.portions : order.portions - order.done[last] / order.recipe.times()[last];
        }
        return n;
    }

    void add(Recipe recipe) {
        for (Order order : list) {
            if (order.id.equals(recipe.id())) {
                order.portions++;
                return;
            }
        }
        Order order = new Order(recipe.id(), recipe);
        order.portions = 1;
        list.add(order);
    }

    /** Nach dem Laden der Welt oder neuer Rezepte. */
    void resolve(Ways ways) {
        for (Order order : list) {
            order.recipe = Recipe.find(ways, order.id);
        }
    }

    public ListTag save() {
        ListTag tag = new ListTag();
        for (Order order : list) {
            CompoundTag one = new CompoundTag();
            one.putString("id", order.id);
            one.putLong("portions", order.portions);
            one.putLongArray("done", order.done);
            tag.add(one);
        }
        return tag;
    }

    public void load(ListTag tag) {
        list.clear();
        for (Tag entry : tag) {
            CompoundTag one = (CompoundTag) entry;
            Order order = new Order(one.getString("id"), null);
            order.portions = one.getLong("portions");
            long[] done = one.getLongArray("done");
            if (done.length == order.done.length) {
                order.done = done;
            }
            list.add(order);
        }
    }
}
