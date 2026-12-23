package io.github.stanis360.spiegelinsel.reverse;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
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
import net.minecraft.world.level.material.Fluids;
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
 * <li>Rohes Erz und Farbstoff kommen nie zurück, weil Maschinen sie vervielfachen.
 * <li>Entsteht ein Gegenstand auch im Ofen, in einer Maschine mit eigener Rezeptart oder durch Verdoppeln, bleibt er
 *     gesperrt. Was dieser zweite Weg wirklich kostet, lässt sich nicht sicher lesen.
 * <li>Werkzeug als Zutat und gefüllte Eimer kommen nie zurück, sie sind im Rezept nicht verbraucht oder in der Welt umsonst.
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
    /** Gegenstände, die es auch auf einem Weg gibt, dessen Kosten niemand sicher kennt. */
    private final Set<Item> locked = new HashSet<>();
    /** Was sich aus einem einzelnen Gegenstand mehrfach schneiden oder mahlen lässt. */
    private final Map<Item, Set<Item>> pieces = new HashMap<>();
    private final DynamicOps<JsonElement> json;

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
        this.json = registries.createSerializationContext(JsonOps.INSTANCE);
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
        sources.forEach((item, list) -> list.stream().filter(Source::splits)
                .forEach(source -> source.inputs.keySet().forEach(set -> set.forEach(whole -> pieces.computeIfAbsent(whole, i -> new HashSet<>()).add(item)))));
        sources.forEach((item, list) -> {
            List<Reversal.Part> parts = commonParts(item, list);
            // Gepresste Blöcke gehen an der Werkbank ohne Verlust wieder auf, im Spiegel wäre es nur Verschwendung.
            boolean unpacks = parts.size() == 1 && pieces.getOrDefault(item, Set.of()).contains(parts.getFirst().item().getItem());
            if (!parts.isEmpty() && !unpacks && !locked.contains(item) && !smelted.containsKey(item) && !forged.containsKey(item)) {
                apart.put(item, parts);
            }
        });
        dropDearChoices(sources);
        smelted.forEach((item, raw) -> {
            // Kommt derselbe Gegenstand auch anders zustande, könnte der andere Weg billiger sein.
            if (raw.size() == 1 && !raw.contains(Items.AIR) && !locked.contains(item) && !forged.containsKey(item) && !sources.containsKey(item)) {
                unburnt.put(item, raw.iterator().next());
            }
        });
        forged.keySet().removeIf(item -> locked.contains(item) || sources.containsKey(item) || smelted.containsKey(item));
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
        boolean machine = !BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()).getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE);
        if (machine && (result == null || result.isEmpty() || recipe.getIngredients().stream().allMatch(Ingredient::isEmpty))) {
            Recipe.CODEC.encodeStart(json, recipe).ifSuccess(this::lockResults);
            return;
        }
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
        // Verdoppeln, Reparieren und Umfüllen sagt nichts darüber, woraus etwas besteht. Passt neben dem Gegenstand selbst
        // auch anderes, etwa jeder Setzling, ist es dagegen ein richtiger zweiter Weg.
        if (inputs.isEmpty() || inputs.keySet().stream().anyMatch(set -> set.size() == 1 && set.contains(result.getItem()))) {
            if (result.getCount() > 1) {
                locked.add(result.getItem());
            }
            return;
        }
        if (recipe instanceof AbstractCookingRecipe) {
            Item raw = rawForm(inputs.keySet().iterator().next());
            smelted.computeIfAbsent(result.getItem(), i -> new HashSet<>()).add(raw);
            return;
        }
        boolean crafting = recipe.getType() == RecipeType.CRAFTING && result.isComponentsPatchEmpty();
        sources.computeIfAbsent(result.getItem(), i -> new ArrayList<>()).add(new Source(crafting, inputs, result.getCount()));
    }

    /** Mods mit eigener Rezeptart verraten ihr Ergebnis nur in der Rezeptdatei. */
    private void lockResults(JsonElement recipe) {
        recipe.getAsJsonObject().entrySet().forEach(entry -> {
            String key = entry.getKey().toLowerCase(Locale.ROOT);
            if (key.contains("result") || key.contains("output") || key.contains("drop")) {
                lockAll(entry.getValue());
            }
        });
    }

    private void lockAll(JsonElement element) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(this::lockAll);
        } else if (element instanceof JsonObject object) {
            object.entrySet().forEach(entry -> lockAll(entry.getValue()));
        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            ResourceLocation id = ResourceLocation.tryParse(element.getAsString());
            if (id != null) {
                BuiltInRegistries.ITEM.getOptional(id).ifPresent(locked::add);
            }
        }
    }

    private void readSmithing(SmithingTransformRecipe recipe, Item result) {
        Set<Item> bases = itemsOf(recipe.base);
        Item base = cheapest(bases);
        // Passen mehrere Grundlagen, käme sonst nach einer billigen eine teure zurück.
        if (bases.size() != 1 || base == result || forged.containsKey(result)) {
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
        return raw == null || !returnable(raw) ? Items.AIR : raw;
    }

    // ---------------------------------------------------------------- Zutaten bestimmen

    /** Von jeder Zutat die kleinste Menge, die alle bekannten Rezepte gemeinsam haben. */
    private List<Reversal.Part> commonParts(Item item, List<Source> all) {
        List<Source> list = all;
        if (filled(item) || list.stream().noneMatch(Source::crafting) || list.stream().anyMatch(Source::splits)) {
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
                Item part = smallest(set);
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

    /** Passen ein ganzer Kohlkopf und ein Blatt davon, kommt nur das Blatt zurück. */
    @Nullable
    private Item smallest(Set<Item> items) {
        Item best = cheapest(items);
        Set<Item> tried = new HashSet<>();
        while (best != null && tried.add(best)) {
            Set<Item> cut = new HashSet<>(pieces.getOrDefault(best, Set.of()));
            cut.retainAll(items);
            cut.removeAll(tried);
            if (cut.isEmpty()) {
                break;
            }
            best = cheapest(cut);
        }
        return best;
    }

    /** Stand eine Auswahl aus Mods zur Wahl und ist das Ausgewählte selbst zerlegbar, könnte es wertvoller sein als das Eingebaute. */
    private void dropDearChoices(Map<Item, List<Source>> sources) {
        Set<Item> crafted = Set.copyOf(apart.keySet());
        apart.replaceAll((item, parts) -> parts.stream().filter(part -> {
            Item back = part.item().getItem();
            boolean vanilla = BuiltInRegistries.ITEM.getKey(back).getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE);
            return vanilla || !crafted.contains(back)
                    || sources.get(item).stream().flatMap(source -> source.inputs.keySet().stream()).noneMatch(set -> set.size() > 1 && set.contains(back));
        }).toList());
        apart.values().removeIf(List::isEmpty);
    }

    private static boolean filled(Item item) {
        return item instanceof MilkBucketItem || item instanceof BucketItem bucket && bucket.content != Fluids.EMPTY;
    }

    private static boolean returnable(Item item) {
        ItemStack stack = new ItemStack(item);
        // Ein Milcheimer bleibt beim Backen als Eimer übrig. Käme er zurück, gäbe es Eimer umsonst.
        return !stack.is(ModContent.NEVER_RETURNED) && !stack.hasCraftingRemainingItem() && !stack.isDamageableItem();
    }

    /** Passen mehrere Gegenstände in ein Rezept, kommt immer derselbe gewöhnliche zurück, am liebsten einer aus Minecraft. */
    @Nullable
    private static Item cheapest(Set<Item> items) {
        Item best = null;
        int bestRank = Integer.MAX_VALUE;
        for (Item item : items) {
            int rank = BuiltInRegistries.ITEM.getId(item);
            if (new ItemStack(item).is(ModContent.ORDINARY)) {
                rank -= 1 << 28;
            }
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
            case COPY -> BuiltInRegistries.ITEM.getDataMap(ModContent.COPY_COST).keySet().stream().map(BuiltInRegistries.ITEM::get).collect(Collectors.toSet());
            default -> Set.of();
        };
    }
}
