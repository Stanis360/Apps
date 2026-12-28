package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

/** Der Einkaufszettel für ein Ziel: was man bringen muss, was im Haus noch fehlt und welche Vorgänge das Haus dafür selbst erledigt. */
public final class Shopping {
    /** Etwas, das man selbst bringt. {@code need} ist alles zusammen, auch was schon da ist. */
    public static final class Line {
        public final Ingredient ingredient;
        public int need;

        Line(Ingredient ingredient, int need) {
            this.ingredient = ingredient;
            this.need = need;
        }

        /** Das Ding für das Bild: am liebsten eines, das man hat, sonst eines, das man auch ohne Mods kennt. */
        public ItemStack picture(Predicate<ItemStack> owned) {
            ItemStack[] items = ingredient.getItems();
            ItemStack known = null;
            for (ItemStack stack : items) {
                if (owned.test(stack)) {
                    return stack;
                }
                if (known == null && BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("minecraft")) {
                    known = stack;
                }
            }
            return known == null ? items[0] : known;
        }
    }

    /** Ein Organ, das fehlt. {@code beside} ist das Organ, neben das es gehört, oder null. {@code way} ist der Weg, der es braucht. */
    public record Fix(Organ organ, @Nullable Organ beside, @Nullable Way way) {}

    /** Wie viel vom Ziel schon da ist, höchstens so viel wie gewünscht. */
    public int ready;
    /** Falsch, wenn es zu einem Teil keinen Weg gibt. */
    public boolean possible = true;
    /** Ob Wasser gebraucht wird und nicht genug da ist. */
    public boolean dry;
    public final List<Line> lines = new ArrayList<>();
    /** Alle Schritte, die noch laufen müssen, der letzte zuerst. */
    public final List<Guide.Step> steps = new ArrayList<>();
    /** Wie oft jeder Weg noch laufen muss. */
    public final Map<String, Integer> times = new LinkedHashMap<>();
    /** Was dafür im Haus bleiben muss, das Ziel selbst eingeschlossen. */
    public final Map<Item, Integer> keep = new HashMap<>();
    public final Map<String, Integer> keepJuices = new HashMap<>();

    /** Der Reihe nach, was man umbauen muss. */
    public List<Fix> fixes(IntFunction<ItemStack> organs, int stage) {
        Set<Organ> here = EnumSet.noneOf(Organ.class);
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            Organ organ = WorkMath.open(stage, c) ? OrganItem.organ(organs.apply(c)) : null;
            if (organ != null) {
                here.add(organ);
            }
        }
        List<Fix> out = new ArrayList<>();
        Set<Organ> asked = EnumSet.noneOf(Organ.class);
        if (!here.contains(Organ.HEART)) {
            out.add(new Fix(Organ.HEART, null, null));
        }
        for (Guide.Step step : steps) {
            Way way = step.way();
            if (step.state() == Guide.State.NO_ORGAN && here.contains(way.organ()) || step.state().compareTo(Guide.State.NEAR) < 0) {
                continue;
            }
            Set<Organ> near = step.chamber() < 0 ? Set.of() : Metabolism.neighbours(organs, stage, step.chamber());
            if (step.state() == Guide.State.NO_ORGAN && asked.add(way.organ())) {
                out.add(new Fix(way.organ(), null, way));
            }
            for (Organ organ : way.near()) {
                if (!near.contains(organ) && out.stream().noneMatch(fix -> fix.organ == organ && fix.beside == way.organ())) {
                    asked.add(organ);
                    out.add(new Fix(organ, way.organ(), way));
                }
            }
        }
        // Wer neben jemandem sitzen soll, muss nicht noch einmal einzeln auf dem Zettel stehen.
        out.removeIf(fix -> fix.beside == null && out.stream().anyMatch(other -> other.beside != null && other.organ == fix.organ));
        return out;
    }
}
