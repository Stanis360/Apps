package io.github.stanis360.leerenwerk.maschine;

import io.github.stanis360.leerenwerk.Register;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/** Alle Rezepte einer Maschine, die mit den meisten Zutaten zuerst, damit das genauere Rezept gewinnt. */
public final class Rezepte {
    private record Stand(Object quelle, int anzahl, Map<String, List<RecipeHolder<Rezept>>> jeMaschine, Map<ResourceLocation, RecipeHolder<Rezept>> jeId, long[] geprueft) {}

    private static final Map<RecipeManager, Stand> MERKER = new WeakHashMap<>();

    private Rezepte() {}

    private static synchronized Stand stand(Level level) {
        RecipeManager rezepte = level.getRecipeManager();
        Stand stand = MERKER.get(rezepte);
        long jetzt = level.getGameTime() / 20;
        // Jede Maschine fragt in jedem Tick, darum höchstens einmal je Sekunde nachsehen, ob neu geladen wurde.
        if (stand != null && stand.geprueft[0] == jetzt) {
            return stand;
        }
        // Nach /reload liefert der RecipeManager andere Halter, daran erkennt man den neuen Stand.
        List<RecipeHolder<Rezept>> alle = rezepte.getAllRecipesFor(Register.REZEPTTYP.get());
        Object quelle = alle.isEmpty() ? null : alle.getFirst();
        if (stand == null || stand.quelle != quelle || stand.anzahl != alle.size()) {
            Map<String, List<RecipeHolder<Rezept>>> neu = new HashMap<>();
            Map<ResourceLocation, RecipeHolder<Rezept>> jeId = new HashMap<>();
            for (RecipeHolder<Rezept> r : alle) {
                neu.computeIfAbsent(r.value().maschine(), k -> new ArrayList<>()).add(r);
                jeId.put(r.id(), r);
            }
            neu.values().forEach(l -> l.sort(Comparator.<RecipeHolder<Rezept>>comparingInt(r -> -r.value().zutaten()).thenComparing(r -> r.id().toString())));
            stand = new Stand(quelle, alle.size(), neu, jeId, new long[1]);
            MERKER.put(rezepte, stand);
        }
        stand.geprueft[0] = jetzt;
        return stand;
    }

    public static List<RecipeHolder<Rezept>> von(Level level, String maschine) {
        return stand(level).jeMaschine.getOrDefault(maschine, List.of());
    }

    @Nullable
    public static RecipeHolder<Rezept> finde(Level level, String maschine, @Nullable ResourceLocation id) {
        RecipeHolder<Rezept> r = id == null ? null : stand(level).jeId.get(id);
        return r != null && r.value().maschine().equals(maschine) ? r : null;
    }

    public static boolean nimmt(Level level, String maschine, ItemStack stapel) {
        for (RecipeHolder<Rezept> r : von(level, maschine)) {
            for (Rezept.Zutat z : r.value().eingaben()) {
                if (z.zutat().test(stapel)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean probe(Level level, String maschine, ItemStack stapel) {
        return von(level, maschine).stream().anyMatch(r -> r.value().proben().stream().anyMatch(p -> p.test(stapel)));
    }

    public static boolean nimmt(Level level, String maschine, Fluid fluid) {
        return von(level, maschine).stream().anyMatch(r -> r.value().fluessigEin().stream().anyMatch(m -> m.fluid() == fluid));
    }
}
