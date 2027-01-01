package io.github.stanis360.bunkerwerk.me;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.maschine.Rezept;
import io.github.stanis360.bunkerwerk.maschine.Rezepte;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Übersetzt Rezepte in Muster, die das ME-Netz bestellen kann. */
public record Angebot(IPatternDetails muster, RecipeHolder<Rezept> rezept) {
    /** Steht ein ganzer Tag im Rezept, soll das Netz das Gewöhnliche bestellen und nicht die erstbeste Holzart. */
    private static final Set<Item> GEWOEHNLICH = Set.of(Items.OAK_LOG, Items.OAK_PLANKS, Items.OAK_LEAVES, Items.OAK_SAPLING, Items.WHITE_WOOL, Items.WHEAT, Items.WHEAT_SEEDS, Items.DIRT, Items.STONE,
            Items.COBBLESTONE, Items.SAND, Items.GRAVEL, Items.COAL, Items.OBSIDIAN, Items.GLASS, Items.TERRACOTTA, Items.WHITE_CONCRETE_POWDER);

    /** Alle Muster einer Maschine. {@code ja} sagt, ob ein Rezept angeboten wird. */
    public static List<Angebot> von(Level l, String maschine, java.util.function.Predicate<RecipeHolder<Rezept>> ja) {
        List<Angebot> liste = new ArrayList<>();
        Set<AEKey> haupt = new HashSet<>();
        List<RecipeHolder<Rezept>> rezepte = Rezepte.von(l, maschine).stream().filter(ja).toList();
        for (RecipeHolder<Rezept> r : rezepte) {
            Angebot a = bauen(l, r, null);
            if (a != null) {
                liste.add(a);
                haupt.add(a.muster.getPrimaryOutput().what());
            }
        }
        // Wer etwas trennt, soll auch wegen der zweiten Ausgabe bestellt werden können. Flüssigkeiten wie die Natronlauge gibt es sogar nur so.
        // Das Rezept mit den wenigsten Zutaten geht vor: Naphtha kommt aus Rohöl und nicht aus Diesel.
        for (RecipeHolder<Rezept> r : rezepte.reversed()) {
            for (GenericStack g : ausgaben(r.value())) {
                if ((r.value().zutaten() == 1 || g.what() instanceof AEFluidKey f && !Rezepte.hauptsache(l, f.getFluid())) && haupt.add(g.what())) {
                    Angebot a = bauen(l, r, g.what());
                    if (a != null) {
                        liste.add(a);
                    }
                }
            }
        }
        return liste;
    }

    private static List<GenericStack> ausgaben(Rezept r) {
        List<GenericStack> aus = new ArrayList<>();
        r.aus().stream().filter(Rezept.Ausgabe::sicher).forEach(a -> aus.add(new GenericStack(AEItemKey.of(a.item()), a.anzahl())));
        r.fluidAus().forEach(m -> aus.add(new GenericStack(AEFluidKey.of(m.fluid()), m.menge())));
        return aus;
    }

    @Nullable
    private static Angebot bauen(Level l, RecipeHolder<Rezept> h, @Nullable AEKey zuerst) {
        List<GenericStack> ein = new ArrayList<>();
        for (Rezept.Zutat z : h.value().ein()) {
            ItemStack s = vertreter(z.zutat());
            if (s.isEmpty()) {
                return null;
            }
            ein.add(new GenericStack(AEItemKey.of(s), z.anzahl()));
        }
        h.value().fluidEin().forEach(m -> ein.add(new GenericStack(AEFluidKey.of(m.fluid()), m.menge())));
        List<GenericStack> aus = ausgaben(h.value());
        if (ein.isEmpty() || aus.isEmpty()) {
            return null;
        }
        if (zuerst != null) {
            aus.sort(java.util.Comparator.comparing(g -> !g.what().equals(zuerst)));
        }
        // Kommt ein Rest zurück, der selbst Zutat ist, würde das Netz ihn verplanen, bevor es ihn gibt. Also verspricht das Muster nur die Hauptsache.
        if (ein.size() > 1) {
            aus = aus.subList(0, 1);
        }
        IPatternDetails d = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(ein, aus), l);
        return d == null ? null : new Angebot(d, h);
    }

    public static ItemStack vertreter(Ingredient z) {
        ItemStack bester = ItemStack.EMPTY;
        int rang = 9;
        for (ItemStack s : z.getItems()) {
            int hier = switch (BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace()) {
                case "minecraft" -> GEWOEHNLICH.contains(s.getItem()) ? 0 : 1;
                case Bunkerwerk.ID -> 2;
                case "ae2" -> 3;
                default -> 4;
            };
            if (hier < rang) {
                rang = hier;
                bester = s;
            }
        }
        return bester;
    }
}
