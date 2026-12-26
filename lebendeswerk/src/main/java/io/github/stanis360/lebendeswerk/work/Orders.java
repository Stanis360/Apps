package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * Aufträge von außen. Ihre Zutaten liegen nicht im Vorrat, sonst nähme sie ein anderes Organ. Auch der Saft zwischen zwei Schritten gehört nur dem
 * Auftrag und bleibt in seinem Topf.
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
        /** Portionen, die noch niemand angefangen hat. */
        long left;
        final Map<String, Integer> pot = new LinkedHashMap<>();

        Order(String id, @Nullable Recipe recipe, long left) {
            this.id = id;
            this.recipe = recipe;
            this.left = left;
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
            n += order.left + (order.pot.isEmpty() ? 0 : 1);
        }
        return n;
    }

    void add(Recipe recipe) {
        for (Order order : list) {
            if (order.id.equals(recipe.id())) {
                order.left++;
                return;
            }
        }
        list.add(new Order(recipe.id(), recipe, 1));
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
            one.putLong("left", order.left);
            CompoundTag pot = new CompoundTag();
            order.pot.forEach(pot::putInt);
            one.put("pot", pot);
            tag.add(one);
        }
        return tag;
    }

    public void load(ListTag tag) {
        list.clear();
        for (Tag entry : tag) {
            CompoundTag one = (CompoundTag) entry;
            if (one.contains("portions")) {
                list.add(old(one));
                continue;
            }
            Order order = new Order(one.getString("id"), null, one.getLong("left"));
            CompoundTag pot = one.getCompound("pot");
            pot.getAllKeys().forEach(juice -> order.pot.put(juice, pot.getInt(juice)));
            list.add(order);
        }
    }

    /** Aufträge aus 0.7.0 hatten eine feste Kette von Wegen. Halb fertige fangen von vorn an, damit nichts fehlt. */
    private static Order old(CompoundTag one) {
        String[] chain = one.getString("id").split(">");
        long[] done = one.getLongArray("done");
        long left = one.getLong("portions") - (chain.length == 1 && done.length == 1 ? done[0] : 0);
        return new Order(chain[0].replaceFirst("/(pulp|acid)$", "/alone"), null, left);
    }
}
