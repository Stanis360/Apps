package io.github.stanis360.spiegelinsel.reverse;

import com.mojang.logging.LogUtils;
import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.logic.MirrorMath;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Liest alle Rezepte rückwärts.
 *
 * <p>Damit aus Umkehren und neu Herstellen nie mehr herauskommt als hineinging, gilt:
 * <ul>
 * <li>Zurück kommt immer weniger als ganz, siehe {@link MirrorMath#MAX_YIELD}.
 * <li>Hat ein Gegenstand mehrere Rezepte, egal aus welcher Mod, zählt von jeder Zutat nur die kleinste Menge.
 * <li>Was beim Bauen nur geteilt wird, lässt sich nicht umkehren. Maschinen teilen oft ergiebiger als die Werkbank,
 *     zum Beispiel Lohenruten in Lohenstaub.
 * <li>Rohes Erz kommt nie zurück, weil Maschinen es vervielfachen.
 * </ul>
 */
public final class ReverseIndex {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<RecipeManager, ReverseIndex> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    private final HolderLookup.Provider registries;
    private final Map<Item, List<Reversal.Part>> apart = new HashMap<>();
    private final Map<Item, Item> unburnt = new HashMap<>();
    private final Map<Item, Forging> forged = new HashMap<>();
    private final Map<Item, LifeRecipe> life = new HashMap<>();

    private record Forging(Item base, List<Reversal.Part> parts) {}

    /** Ein lesbares Rezept: was hineingeht und wie viel herauskommt. */
    private record Source(boolean crafting, Map<Set<Item>, Integer> inputs, int made) {
        int total() {
            return inputs.values().stream().mapToInt(Integer::intValue).sum();
        }

        boolean splits() {
            return inputs.size() == 1 && made > total();
        }

        boolean dyes() {
            return inputs.size() > 1 && inputs.keySet().stream().anyMatch(set -> set.stream().allMatch(i -> new ItemStack(i).is(Tags.Items.DYES)));
        }
    }

    public static ReverseIndex of(Level level) {
        return CACHE.computeIfAbsent(level.getRecipeManager(), manager -> new ReverseIndex(manager, level.registryAccess()));
    }

    /** Rezepte oder Tags haben sich geändert. */
    public static void forget() {
        CACHE.clear();
    }

    private ReverseIndex(RecipeManager manager, HolderLookup.Provider registries) {
        this.registries = registries;
        long start = System.nanoTime();
        Map<Item, List<Source>> sources = new HashMap<>();
        Map<Item, Set<Item>> smelted = new HashMap<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            try {
                read(holder.value(), sources, smelted);
            } catch (RuntimeException e) {
                LOG.debug("Rezept {} lässt sich nicht umkehren", holder.id(), e);
            }
        }
        sources.forEach((item, list) -> {
            List<Reversal.Part> parts = commonParts(item, list);
            if (!parts.isEmpty()) {
                apart.put(item, parts);
            }
        });
        smelted.forEach((item, raw) -> {
            // Kommt derselbe Gegenstand auch anders zustande, könnte der andere Weg billiger sein.
            if (raw.size() == 1 && !raw.contains(Items.AIR) && !sources.containsKey(item)) {
                unburnt.put(item, raw.iterator().next());
            }
        });
        LOG.info("Spiegelinsel: {} Gegenstände zerlegbar, {} entbrennbar, {} abschmiedbar, {} Tiere in {} ms", apart.size(), unburnt.size(),
                forged.size(), life.size(), (System.nanoTime() - start) / 1_000_000);
    }

    // ---------------------------------------------------------------- Rezepte lesen

    private void read(Recipe<?> recipe, Map<Item, List<Source>> sources, Map<Item, Set<Item>> smelted) {
        if (recipe instanceof LifeRecipe birth) {
            Arrays.stream(birth.ingredient().getItems()).forEach(stack -> life.putIfAbsent(stack.getItem(), birth));
            return;
        }
        ItemStack result = recipe.getResultItem(registries);
        if (result == null || result.isEmpty() || new ItemStack(result.getItem()).is(ModContent.NOT_REVERSIBLE)) {
            return;
        }
        if (recipe instanceof SmithingTransformRecipe smithing) {
            readSmithing(smithing, result.getItem());
            return;
        }
        Map<Set<Item>, Integer> inputs = new LinkedHashMap<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            Set<Item> items = new HashSet<>();
            for (ItemStack stack : ingredient.getItems()) {
                items.add(stack.getItem());
            }
            if (!items.isEmpty()) {
                inputs.merge(items, 1, Integer::sum);
            }
        }
        // Verdoppeln, Reparieren und Umfüllen sagt nichts darüber, woraus etwas besteht.
        if (inputs.isEmpty() || inputs.keySet().stream().anyMatch(set -> set.contains(result.getItem()))) {
            return;
        }
        if (recipe.getType() == RecipeType.SMELTING) {
            Item raw = rawForm(inputs.keySet().iterator().next());
            smelted.computeIfAbsent(result.getItem(), i -> new HashSet<>()).add(raw);
            return;
        }
        if (recipe.getType() == RecipeType.BLASTING || recipe.getType() == RecipeType.SMOKING || recipe.getType() == RecipeType.CAMPFIRE_COOKING) {
            return;
        }
        boolean crafting = recipe.getType() == RecipeType.CRAFTING && result.isComponentsPatchEmpty();
        sources.computeIfAbsent(result.getItem(), i -> new ArrayList<>()).add(new Source(crafting, inputs, result.getCount()));
    }

    private void readSmithing(SmithingTransformRecipe recipe, Item result) {
        Item base = cheapest(itemsOf(recipe.base));
        if (base == null || base == result || forged.containsKey(result)) {
            return;
        }
        List<Reversal.Part> parts = new ArrayList<>();
        for (Ingredient ingredient : List.of(recipe.addition, recipe.template)) {
            Item part = cheapest(itemsOf(ingredient));
            if (part != null && returnable(part)) {
                parts.add(new Reversal.Part(new ItemStack(part), 1));
            }
        }
        forged.put(result, new Forging(base, parts));
    }

    private static Set<Item> itemsOf(Ingredient ingredient) {
        Set<Item> items = new HashSet<>();
        for (ItemStack stack : ingredient.getItems()) {
            items.add(stack.getItem());
        }
        return items;
    }

    /** Rohform eines Ofenrezepts. Luft steht für „kommt nie zurück“ und macht den Weg mehrdeutig. */
    private static Item rawForm(Set<Item> inputs) {
        Item raw = cheapest(inputs);
        return raw == null || !returnable(raw) || new ItemStack(raw).isDamageableItem() ? Items.AIR : raw;
    }

    // ---------------------------------------------------------------- Zutaten bestimmen

    /** Von jeder Zutat die kleinste Menge, die alle bekannten Rezepte gemeinsam haben. */
    private static List<Reversal.Part> commonParts(Item item, List<Source> all) {
        List<Source> list = all;
        if (list.stream().noneMatch(Source::crafting) || list.stream().anyMatch(Source::splits)) {
            return List.of();
        }
        // Umfärben ist keine eigene Herstellung.
        if (!list.stream().allMatch(Source::dyes)) {
            list = list.stream().filter(source -> !source.dyes()).toList();
        }
        Map<Item, Double> common = null;
        for (Source source : list) {
            Map<Item, Double> amounts = new LinkedHashMap<>();
            source.inputs.forEach((set, count) -> {
                Item part = cheapest(set);
                if (part != null) {
                    amounts.merge(part, count / (double) source.made, Double::sum);
                }
            });
            if (common == null) {
                common = amounts;
            } else {
                common.replaceAll((part, amount) -> Math.min(amount, amounts.getOrDefault(part, 0.0)));
            }
        }
        List<Reversal.Part> parts = new ArrayList<>();
        if (common != null) {
            common.forEach((part, amount) -> {
                if (amount > 0 && part != item && returnable(part)) {
                    parts.add(new Reversal.Part(new ItemStack(part), amount));
                }
            });
        }
        return parts;
    }

    private static boolean returnable(Item item) {
        ItemStack stack = new ItemStack(item);
        // Ein Milcheimer bleibt beim Backen als Eimer übrig. Käme er zurück, gäbe es Eimer umsonst.
        return !stack.is(ModContent.NEVER_RETURNED) && !stack.hasCraftingRemainingItem();
    }

    /** Passen mehrere Gegenstände in ein Rezept, kommt immer derselbe gewöhnliche zurück, am liebsten einer aus Minecraft. */
    @Nullable
    private static Item cheapest(Set<Item> items) {
        Item best = null;
        int bestRank = Integer.MAX_VALUE;
        for (Item item : items) {
            int rank = BuiltInRegistries.ITEM.getId(item);
            if (new ItemStack(item).is(ModContent.PRECIOUS)) {
                rank += 1 << 28;
            }
            if (rank < bestRank) {
                best = item;
                bestRank = rank;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- Abfragen

    /** Was macht der Spiegel daraus? Null, wenn diese Umkehrung zu dem Gegenstand nicht passt. */
    @Nullable
    public Reversal find(ItemStack stack, Kind kind) {
        if (stack.isEmpty()) {
            return null;
        }
        return switch (kind) {
            case TAKE_APART -> takeApart(stack);
            case UNENCHANT -> unenchant(stack);
            case UNFORGE -> unforge(stack);
            case REPAIR -> repair(stack);
            case UNBURN -> unburn(stack);
            case BIRTH -> birth(stack);
            case COPY -> copy(stack);
            case CONDENSE -> null;
        };
    }

    @Nullable
    private Reversal takeApart(ItemStack stack) {
        List<Reversal.Part> parts = apart.get(stack.getItem());
        // Volle Rucksäcke, geladene Akkus und Ähnliches trägt Daten, die sonst verloren wären.
        if (parts == null || stack.is(ModContent.NOT_REVERSIBLE) || !plain(stack)) {
            return null;
        }
        double left = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (double) stack.getMaxDamage() : 1;
        return new Reversal(1, List.of(), left == 1 ? parts : parts.stream().map(p -> new Reversal.Part(p.item(), p.amount() * left)).toList(), 0);
    }

    /** Trägt der Gegenstand außer Abnutzung keine eigenen Daten? */
    private static boolean plain(ItemStack stack) {
        DataComponentPatch patch = stack.getComponentsPatch();
        return patch.entrySet().stream().allMatch(e -> e.getKey() == DataComponents.DAMAGE || e.getKey() == DataComponents.REPAIR_COST);
    }

    @Nullable
    private Reversal unenchant(ItemStack stack) {
        ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(stack);
        boolean book = stack.is(Items.ENCHANTED_BOOK);
        if (enchantments.isEmpty() || stack.getCount() != 1 || stack.is(ModContent.NOT_REVERSIBLE)) {
            return null;
        }
        List<ItemStack> kept = new ArrayList<>();
        if (!book) {
            ItemStack clean = stack.copy();
            EnchantmentHelper.setEnchantments(clean, ItemEnchantments.EMPTY);
            clean.remove(DataComponents.REPAIR_COST);
            kept.add(clean);
        }
        int levels = 0;
        boolean changed = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments.entrySet()) {
            EnchantmentInstance opposite = opposite(entry.getKey());
            changed |= opposite != null;
            kept.add(EnchantedBookItem.createForEnchantment(opposite != null ? opposite : new EnchantmentInstance(entry.getKey(), entry.getIntValue())));
            levels += entry.getIntValue();
        }
        // Ein Buch mit nur einer Verzauberung ist schon fertig.
        return book && enchantments.size() == 1 && !changed ? null : new Reversal(1, kept, List.of(), book ? 0 : levels);
    }

    /** Auch ein Fluch hat ein Gegenteil. */
    @Nullable
    private EnchantmentInstance opposite(Holder<Enchantment> curse) {
        var lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
        if (curse.is(Enchantments.VANISHING_CURSE)) {
            return new EnchantmentInstance(lookup.getOrThrow(Enchantments.MENDING), 1);
        }
        return curse.is(Enchantments.BINDING_CURSE) ? new EnchantmentInstance(lookup.getOrThrow(Enchantments.UNBREAKING), 3) : null;
    }

    @Nullable
    private Reversal unforge(ItemStack stack) {
        ArmorTrim trim = stack.get(DataComponents.TRIM);
        if (trim != null) {
            ItemStack bare = stack.copyWithCount(1);
            bare.remove(DataComponents.TRIM);
            List<Reversal.Part> parts = new ArrayList<>();
            for (Holder<Item> part : List.of(trim.material().value().ingredient(), trim.pattern().value().templateItem())) {
                if (returnable(part.value())) {
                    parts.add(new Reversal.Part(new ItemStack(part), 1));
                }
            }
            return new Reversal(1, List.of(bare), parts, 0);
        }
        Forging forging = forged.get(stack.getItem());
        return forging == null ? null : new Reversal(1, List.of(stack.transmuteCopy(forging.base, 1)), forging.parts, 0);
    }

    @Nullable
    private static Reversal repair(ItemStack stack) {
        if (!stack.isDamaged() || stack.is(ModContent.NOT_REPAIRABLE)) {
            return null;
        }
        ItemStack fresh = stack.copyWithCount(1);
        fresh.setDamageValue(0);
        return new Reversal(1, List.of(fresh), List.of(), -MirrorMath.repairCost(stack.getDamageValue()));
    }

    @Nullable
    private Reversal unburn(ItemStack stack) {
        Item raw = unburnt.get(stack.getItem());
        return raw == null || !stack.isComponentsPatchEmpty() ? null
                : new Reversal(1, List.of(), List.of(new Reversal.Part(new ItemStack(raw), 1)), 0);
    }

    @Nullable
    private Reversal birth(ItemStack stack) {
        LifeRecipe recipe = life.get(stack.getItem());
        return recipe == null || !stack.isComponentsPatchEmpty() ? null : new Reversal(recipe.count(), List.of(recipe.result()), List.of(), 0);
    }

    @Nullable
    private static Reversal copy(ItemStack stack) {
        long cost = 0;
        if (stack.is(Items.ENCHANTED_BOOK)) {
            for (Object2IntMap.Entry<Holder<Enchantment>> entry : EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) {
                cost += MirrorMath.copyCost(entry.getKey().value().getAnvilCost(), entry.getIntValue());
            }
        } else if (stack.isComponentsPatchEmpty()) {
            Integer listed = stack.getItemHolder().getData(ModContent.COPY_COST);
            cost = listed == null ? 0 : listed;
        }
        return cost <= 0 ? null : new Reversal(0, List.of(stack.copyWithCount(1)), List.of(), -cost);
    }

    /** Alles, was sich zerlegen lässt, für JEI und Prüfungen. */
    public Set<Item> known(Kind kind) {
        return switch (kind) {
            case TAKE_APART -> apart.keySet();
            case UNFORGE -> forged.keySet();
            case UNBURN -> unburnt.keySet();
            case BIRTH -> life.keySet();
            default -> Set.of();
        };
    }
}
