package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * Was die Weltmaschine für einen Gegenstand verlangt. Der Preis folgt dem Weg, auf dem man ihn sonst bekäme: Funde der Anlagen nach Seltenheit, dazu der Strom
 * aller Schritte. Was es auf keinem Weg gibt, kostet nach seiner Seltenheitsfarbe.
 */
public final class Preise {
    private static final TagKey<Item> GESPERRT = TagKey.create(Registries.ITEM, io.github.stanis360.bunkerwerk.Bunkerwerk.id("weltmaschine_gesperrt"));
    /** Diese Angaben am Gegenstand sind harmlos. Alles andere könnte Inhalt sein und würde sich vervielfachen. */
    private static final List<DataComponentType<?>> ERLAUBT = List.of(DataComponents.POTION_CONTENTS, DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS, DataComponents.DYED_COLOR,
            DataComponents.BANNER_PATTERNS, DataComponents.TRIM, DataComponents.REPAIR_COST, DataComponents.INSTRUMENT, DataComponents.OMINOUS_BOTTLE_AMPLIFIER);
    /** Bequemlichkeit kostet: so viel mal mehr Strom als der gewöhnliche Weg. */
    private static final double AUFSCHLAG = 20;
    private static Object stand;
    private static Map<Item, Double> wert = Map.of();

    private Preise() {}

    public static boolean erlaubt(ItemStack s) {
        if (s.isEmpty() || s.is(GESPERRT) || s.getItem() instanceof GameMasterBlockItem || s.is(Items.BEDROCK) || s.is(Items.BARRIER) || s.is(Items.LIGHT) || s.is(Items.STRUCTURE_VOID)
                || s.is(Items.DEBUG_STICK) || s.is(Items.KNOWLEDGE_BOOK) || s.is(Items.SPAWNER) || s.is(Items.TRIAL_SPAWNER) || s.is(Items.VAULT) || s.is(Items.END_PORTAL_FRAME)) {
            return false;
        }
        String p = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (p.contains("creative") || p.startsWith("debug_") || p.equals("weltmaschine") || p.equals("grosses_tor") || p.equals("hallentuer") || p.equals("bauplanpult")) {
            return false;
        }
        return s.getComponentsPatch().entrySet().stream().allMatch(e -> ERLAUBT.contains(e.getKey()));
    }

    /** FE für ein Stück. */
    public static long von(Level l, ItemStack s) {
        Double w = werte(l).get(s.getItem());
        double fe = w != null ? w * AUFSCHLAG : switch (s.getRarity()) {
            case COMMON -> 500_000;
            case UNCOMMON -> 5_000_000;
            case RARE -> 50_000_000;
            case EPIC -> 500_000_000;
        } * (s.getMaxStackSize() == 1 ? 4.0 : 1);
        if (s.isEnchanted() || s.has(DataComponents.STORED_ENCHANTMENTS)) {
            fe = fe * 2 + 5_000_000;
        }
        return (long) Math.clamp(fe, 10_000, 1e12);
    }

    private static synchronized Map<Item, Double> werte(Level l) {
        var alle = l.getRecipeManager().getAllRecipesFor(Register.VERARBEITUNG_ART.get());
        Object jetzt = alle.isEmpty() ? l.getRecipeManager() : alle.getFirst();
        if (stand == jetzt) {
            return wert;
        }
        Map<Item, Double> w = new HashMap<>();
        // Rohstoffe: ein Fund kostet den Strom der Anlage, seltene entsprechend mehr
        Inhalt.BOHRER.forEach(b -> funde(w, b.funde(), 2_000));
        funde(w, Inhalt.SCHROTT, 2_000);
        for (Item i : List.of(Items.COBBLESTONE, Items.STONE, Items.DIRT, Items.OAK_LOG, Items.OAK_SAPLING, Items.WHEAT, Items.WHEAT_SEEDS, Items.CARROT, Items.POTATO, Items.SUGAR_CANE)) {
            w.put(i, 500.0);
        }
        Map<Fluid, Double> f = new HashMap<>();
        Inhalt.BRUNNEN.forEach(b -> f.put(BuiltInRegistries.FLUID.get(ResourceLocation.parse(b.fluid())), 1200.0 * (1 + b.ab()) / b.menge()));
        for (int runde = 0; runde < 40; runde++) {
            boolean neu = false;
            for (RecipeHolder<Rezept> h : alle) {
                neu |= maschine(w, f, h.value());
            }
            for (RecipeHolder<?> h : l.getRecipeManager().getRecipes()) {
                if (!(h.value() instanceof Rezept)) {
                    neu |= werkbank(l, w, h);
                }
            }
            if (!neu) {
                break;
            }
        }
        stand = jetzt;
        wert = w;
        return w;
    }

    private static void funde(Map<Item, Double> w, List<Inhalt.Fund> liste, double fe) {
        double summe = liste.stream().mapToDouble(Inhalt.Fund::gewicht).sum();
        liste.forEach(f -> w.merge(FoerderBE.item(f), fe * Math.max(1, 0.2 * summe / f.gewicht()), Math::min));
    }

    private static double guenstig(Map<Item, Double> w, Ingredient z) {
        double b = Double.POSITIVE_INFINITY;
        for (ItemStack s : z.getItems()) {
            b = Math.min(b, w.getOrDefault(s.getItem(), Double.POSITIVE_INFINITY));
        }
        return b;
    }

    private static boolean maschine(Map<Item, Double> w, Map<Fluid, Double> f, Rezept r) {
        double summe = (double) r.fe() * r.zeit();
        for (Rezept.Zutat z : r.ein()) {
            summe += guenstig(w, z.zutat()) * z.anzahl();
        }
        for (Rezept.Menge m : r.fluidEin()) {
            summe += f.getOrDefault(m.fluid(), Double.POSITIVE_INFINITY) * m.menge();
        }
        if (Double.isInfinite(summe)) {
            return false;
        }
        boolean neu = false;
        // Jede Ausgabe trägt den ganzen Preis, Nebenprodukte sind so nie zu billig
        for (Rezept.Ausgabe a : r.aus()) {
            neu |= besser(w, a.item(), summe / (a.anzahl() * a.chance()));
        }
        for (Rezept.Menge m : r.fluidAus()) {
            neu |= besser(f, m.fluid(), summe / m.menge());
        }
        return neu;
    }

    private static boolean werkbank(Level l, Map<Item, Double> w, RecipeHolder<?> h) {
        ItemStack aus = h.value().getResultItem(l.registryAccess());
        List<Ingredient> ein = new ArrayList<>(h.value().getIngredients());
        ein.removeIf(Ingredient::isEmpty);
        if (aus.isEmpty() || ein.isEmpty() || !aus.getComponentsPatch().isEmpty()) {
            return false;
        }
        double summe = 200;
        for (Ingredient z : ein) {
            // Der Bauplan bleibt liegen und kostet deshalb nichts
            summe += z.getItems().length > 0 && z.getItems()[0].getItem() instanceof io.github.stanis360.bunkerwerk.item.BauplanItem ? 0 : guenstig(w, z);
        }
        return !Double.isInfinite(summe) && besser(w, aus.getItem(), summe / aus.getCount());
    }

    private static <T> boolean besser(Map<T, Double> w, T was, double n) {
        Double alt = w.get(was);
        if (alt == null || n < alt * 0.999) {
            w.put(was, n);
            return true;
        }
        return false;
    }
}
