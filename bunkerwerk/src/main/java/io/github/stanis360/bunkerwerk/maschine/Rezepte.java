package io.github.stanis360.bunkerwerk.maschine;

import io.github.stanis360.bunkerwerk.Register;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Rezepte je Maschine, vorsortiert. Nach /reload und beim Weltwechsel wird neu gelesen. */
public final class Rezepte {
    private static final Map<Boolean, Stand> STAND = new HashMap<>();

    private record Stand(Object quelle, Map<String, List<RecipeHolder<Rezept>>> je, Map<ResourceLocation, RecipeHolder<Rezept>> nachId, Set<Fluid> hauptsachen) {}

    private Rezepte() {}

    private static synchronized Stand stand(Level l) {
        RecipeManager m = l.getRecipeManager();
        Stand s = STAND.get(l.isClientSide);
        // getAllRecipesFor kopiert jedes Mal die ganze Liste, das wäre je Maschine und Tick zu teuer
        if (s != null && s.quelle instanceof RecipeHolder<?> q && m.byKey(q.id()).orElse(null) == q) {
            return s;
        }
        var alle = m.getAllRecipesFor(Register.VERARBEITUNG_ART.get());
        // Der Manager baut bei jedem Laden neue Rezepte, das erste verrät also, ob etwas neu ist
        Object quelle = alle.isEmpty() ? m : alle.getFirst();
        if (s == null || s.quelle != quelle) {
            Map<String, List<RecipeHolder<Rezept>>> je = new HashMap<>();
            Map<ResourceLocation, RecipeHolder<Rezept>> nachId = new HashMap<>();
            Set<Fluid> hauptsachen = new HashSet<>();
            for (RecipeHolder<Rezept> h : alle) {
                if (h.value().netz() && h.value().aus().stream().noneMatch(Rezept.Ausgabe::sicher) && !h.value().fluidAus().isEmpty()) {
                    hauptsachen.add(h.value().fluidAus().getFirst().fluid());
                }
                je.computeIfAbsent(h.value().maschine(), k -> new ArrayList<>()).add(h);
                nachId.put(h.id(), h);
            }
            je.values().forEach(v -> v.sort(Comparator.<RecipeHolder<Rezept>>comparingInt(h -> -h.value().zutaten()).thenComparing(RecipeHolder::id)));
            s = new Stand(quelle, je, nachId, hauptsachen);
            STAND.put(l.isClientSide, s);
        }
        return s;
    }

    /** Alle Rezepte einer Maschine, die mit den meisten Zutaten zuerst. */
    public static List<RecipeHolder<Rezept>> von(Level l, String maschine) {
        return stand(l).je.getOrDefault(maschine, List.of());
    }

    @Nullable
    public static RecipeHolder<Rezept> finde(Level l, @Nullable ResourceLocation id) {
        return id == null ? null : stand(l).nachId.get(id);
    }

    /** Ob das ME-Netz irgendwo ein Rezept kennt, dessen Hauptsache diese Flüssigkeit ist. */
    public static boolean hauptsache(Level l, Fluid f) {
        return stand(l).hauptsachen.contains(f);
    }

    public static boolean braucht(Level l, String maschine, ItemStack s) {
        return von(l, maschine).stream().anyMatch(h -> h.value().ein().stream().anyMatch(z -> z.zutat().test(s)));
    }

    public static boolean braucht(Level l, String maschine, FluidStack f) {
        return von(l, maschine).stream().anyMatch(h -> h.value().fluidEin().stream().anyMatch(m -> m.fluid() == f.getFluid()));
    }
}
