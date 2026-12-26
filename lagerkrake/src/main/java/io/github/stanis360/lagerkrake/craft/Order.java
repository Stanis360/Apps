package io.github.stanis360.lagerkrake.craft;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/** Ein Auftrag: Welches Rezept wie oft noch dran ist, Zwischenschritte zuerst. */
public final class Order {
    public final int recipe;
    /** Von selbst angelegt, um einen Vorrat zu halten. */
    public final boolean automatic;
    public final Map<Integer, Integer> steps;
    public final int total;
    /** Seit wann nichts mehr ging, in Ticks. */
    public int stuck;

    public Order(int recipe, boolean automatic, Map<Integer, Integer> steps, int total) {
        this.recipe = recipe;
        this.automatic = automatic;
        this.steps = new LinkedHashMap<>(steps);
        this.total = total;
    }

    public int left() {
        return steps.values().stream().mapToInt(Integer::intValue).sum();
    }

    public void done(int recipe) {
        steps.computeIfPresent(recipe, (id, count) -> count > 1 ? count - 1 : null);
        stuck = 0;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("recipe", recipe);
        tag.putBoolean("automatic", automatic);
        tag.putInt("total", total);
        tag.putIntArray("steps", steps.entrySet().stream().flatMap(e -> java.util.stream.Stream.of(e.getKey(), e.getValue())).mapToInt(Integer::intValue).toArray());
        return tag;
    }

    public static Order load(CompoundTag tag) {
        Map<Integer, Integer> steps = new LinkedHashMap<>();
        int[] saved = tag.getIntArray("steps");
        for (int i = 0; i + 1 < saved.length; i += 2) {
            steps.put(saved[i], saved[i + 1]);
        }
        return new Order(tag.getInt("recipe"), tag.getBoolean("automatic"), steps, tag.getInt("total"));
    }
}
