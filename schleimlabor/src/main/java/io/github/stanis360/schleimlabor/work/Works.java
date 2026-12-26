package io.github.stanis360.schleimlabor.work;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.LabConfig;
import io.github.stanis360.schleimlabor.Schleimlabor;
import io.github.stanis360.schleimlabor.logic.Species;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.Nullable;

/**
 * Alle Arbeiten je Schleimart. Ein Teil steht in Datenpaketen, der Rest entsteht aus dem, was Minecraft und andere Mods schon kennen:
 * Kompost, Farben, Platten, Bretter, Steinsäge und Tränke.
 */
public final class Works {
    /** Die Arbeiten einer Art, vorsortiert nach ihrer ersten Zutat. */
    public static final class Skills {
        public final List<Work> all = new ArrayList<>();
        private final Map<ResourceLocation, Work> byId = new LinkedHashMap<>();
        private final Map<Item, List<Work>> byItem = new IdentityHashMap<>();
        private final List<Work> fluidOnly = new ArrayList<>();
        private final Set<Item> wanted = new HashSet<>();

        private void add(Work work) {
            if (byId.putIfAbsent(work.id(), work) != null) {
                return;
            }
            all.add(work);
            for (SizedIngredient ingredient : work.items()) {
                for (ItemStack stack : ingredient.getItems()) {
                    wanted.add(stack.getItem());
                }
            }
            if (work.items().isEmpty()) {
                fluidOnly.add(work);
            } else {
                for (ItemStack stack : work.items().getFirst().getItems()) {
                    List<Work> list = byItem.computeIfAbsent(stack.getItem(), item -> new ArrayList<>());
                    if (list.isEmpty() || list.getLast() != work) {
                        list.add(work);
                    }
                }
            }
        }

        @Nullable
        public Work get(ResourceLocation id) {
            return byId.get(id);
        }

        public List<Work> startingWith(Item item) {
            return byItem.getOrDefault(item, List.of());
        }

        public List<Work> fluidOnly() {
            return fluidOnly;
        }

        public boolean wants(ItemStack stack) {
            return wanted.contains(stack.getItem());
        }

        public boolean wants(FluidStack fluid) {
            for (Work work : all) {
                for (SizedFluidIngredient ingredient : work.fluids()) {
                    if (ingredient.ingredient().test(fluid)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    @Nullable
    private static volatile Map<Species, Skills> server;
    @Nullable
    private static volatile Map<Species, Skills> client;

    private Works() {}

    public static void clear() {
        server = null;
        client = null;
    }

    public static Skills of(Level level, Species species) {
        Map<Species, Skills> known = level.isClientSide ? client : server;
        if (known == null) {
            known = new Builder(level).build();
            if (level.isClientSide) {
                client = known;
            } else {
                server = known;
            }
        }
        return known.get(species);
    }

    private static final class Builder {
        private final Level level;
        private final Map<Species, Skills> skills = new EnumMap<>(Species.class);

        Builder(Level level) {
            this.level = level;
            for (Species species : Species.values()) {
                skills.put(species, new Skills());
            }
        }

        Map<Species, Skills> build() {
            level.getRecipeManager().getAllRecipesFor(Content.WORK.get()).stream()
                    .sorted((a, b) -> a.id().compareNamespaced(b.id()))
                    .forEach(holder -> {
                        WorkRecipe r = holder.value();
                        add(new Work(holder.id(), r.slime(), r.items(), r.fluids(), r.flags().keepFluids(), r.result(), r.resultFluid(), r.time(),
                                r.flags().bonus(), r.flags().manual(), true));
                    });
            compost();
            metals("ingots");
            metals("gems");
            crafting();
            strip();
            cut();
            brew();
            return skills;
        }

        private void add(Work work) {
            skills.get(work.species()).add(work);
            if (work.species() != Species.KING) {
                // Der König kann alles, tut aber nichts ohne Auftrag.
                skills.get(Species.KING).add(new Work(work.id(), Species.KING, work.items(), work.fluids(), work.keepFluids(), work.result(), work.resultFluid(),
                        work.time(), work.bonus(), true, false));
            }
        }

        private void simple(String id, Species species, SizedIngredient input, ItemStack result, int time, boolean bonus, boolean manual, boolean listed) {
            add(new Work(Schleimlabor.id(id), species, List.of(input), List.of(), false, result, FluidStack.EMPTY, time, bonus, manual, listed));
        }

        private static String path(ResourceLocation id) {
            return id.getNamespace() + "/" + id.getPath();
        }

        private static String path(Item item) {
            return path(BuiltInRegistries.ITEM.getKey(item));
        }

        /** Alles, was der Komposter nimmt, zusammengefasst nach Chance. */
        private void compost() {
            Map<Integer, List<ItemStack>> byChance = new TreeMap<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = new ItemStack(item);
                int percent = Math.round(ComposterBlock.getValue(stack) * 100);
                if (percent > 0) {
                    byChance.computeIfAbsent(Math.min(100, percent), k -> new ArrayList<>()).add(stack);
                }
            }
            byChance.forEach((percent, stacks) -> simple("compost/" + percent, Species.MEADOW,
                    new SizedIngredient(Ingredient.of(stacks.stream()), (int) Math.ceil(100.0 / percent)), new ItemStack(Content.FERTILIZER.get()), 80, true, false, true));
        }

        private static TagKey<Item> common(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
        }

        /** Platten, Zahnräder und Stäbe, soweit irgendeine Mod sie kennt. */
        private void metals(String folder) {
            List<String> names = BuiltInRegistries.ITEM.getTagNames().map(TagKey::location)
                    .filter(id -> id.getNamespace().equals("c") && id.getPath().startsWith(folder + "/"))
                    .map(id -> id.getPath().substring(folder.length() + 1)).sorted().toList();
            for (String name : names) {
                TagKey<Item> source = common(folder + "/" + name);
                if (BuiltInRegistries.ITEM.getTag(source).map(set -> set.size() == 0).orElse(true)) {
                    continue;
                }
                press(source, name, "plates", 1, 1, false);
                press(source, name, "gears", 4, 1, true);
                press(source, name, "rods", 1, 2, true);
            }
        }

        private void press(TagKey<Item> source, String name, String shape, int cost, int count, boolean manual) {
            Item result = preferred(common(shape + "/" + name));
            if (result != null) {
                simple("press/" + shape + "/" + name, Species.PRESS, SizedIngredient.of(source, cost), new ItemStack(result, count), 60, false, manual, true);
            }
        }

        @Nullable
        private static Item preferred(TagKey<Item> tag) {
            List<? extends String> mods = LabConfig.SPEC.isLoaded() ? LabConfig.PREFERRED.get() : LabConfig.PREFERRED.getDefault();
            Item best = null;
            int rank = Integer.MAX_VALUE;
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                int at = mods.indexOf(BuiltInRegistries.ITEM.getKey(holder.value()).getNamespace());
                at = at < 0 ? mods.size() : at;
                if (at < rank) {
                    best = holder.value();
                    rank = at;
                }
            }
            return best;
        }

        /** Farben aus Blumen und Bretter aus Stämmen, abgeschaut von der Werkbank. */
        private void crafting() {
            for (RecipeHolder<?> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
                if (holder.value().isSpecial()) {
                    continue;
                }
                List<Ingredient> inputs = holder.value().getIngredients().stream().filter(i -> !i.isEmpty()).toList();
                if (inputs.size() != 1 || inputs.getFirst().hasNoItems()) {
                    continue;
                }
                ItemStack result = holder.value().getResultItem(level.registryAccess());
                SizedIngredient input = new SizedIngredient(inputs.getFirst(), 1);
                if (result.is(ItemTags.PLANKS) && inputs.getFirst().getItems()[0].is(ItemTags.LOGS)) {
                    simple("planks/" + path(holder.id()), Species.SAW, input, result.copyWithCount(Math.min(64, result.getCount() * 3 / 2)), 40, false, false, true);
                } else if (result.is(Tags.Items.DYES) && !inputs.getFirst().getItems()[0].is(Tags.Items.DYES)) {
                    simple("dye/" + path(holder.id()), Species.DYE, input, result.copyWithCount(Math.min(64, result.getCount() * 3)), 60, true, false, true);
                }
            }
        }

        private void strip() {
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS)) {
                if (holder.value() instanceof BlockItem item) {
                    BlockState stripped = AxeItem.getAxeStrippingState(item.getBlock().defaultBlockState());
                    if (stripped != null && stripped.getBlock().asItem() != Items.AIR) {
                        simple("strip/" + path(item), Species.SAW, SizedIngredient.of(item, 1), new ItemStack(stripped.getBlock()), 20, false, true, false);
                    }
                }
            }
        }

        private void cut() {
            for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.STONECUTTING)) {
                Ingredient input = holder.value().getIngredients().getFirst();
                ItemStack result = holder.value().getResultItem(level.registryAccess());
                if (!input.hasNoItems() && !result.isEmpty()) {
                    simple("cut/" + path(holder.id()), Species.SAW, new SizedIngredient(input, 1), result, 20, false, true, false);
                }
            }
        }

        private void brew() {
            PotionBrewing brewing = level.potionBrewing();
            List<ItemStack> reagents = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = new ItemStack(item);
                if (item.isEnabled(level.enabledFeatures()) && brewing.isIngredient(stack)) {
                    reagents.add(stack);
                }
            }
            List<Holder.Reference<Potion>> potions = BuiltInRegistries.POTION.holders().toList();
            for (Item bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
                for (Holder.Reference<Potion> potion : potions) {
                    ItemStack base = PotionContents.createItemStack(bottle, potion);
                    for (ItemStack reagent : reagents) {
                        if (!brewing.hasMix(base, reagent)) {
                            continue;
                        }
                        ItemStack result = brewing.mix(reagent, base);
                        if (result.isEmpty() || ItemStack.isSameItemSameComponents(result, base)) {
                            continue;
                        }
                        Ingredient drink = DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, new PotionContents(potion), bottle);
                        add(new Work(Schleimlabor.id("brew/" + path(bottle) + "/" + path(potion.key().location()) + "/" + path(reagent.getItem())), Species.BREW,
                                List.of(SizedIngredient.of(reagent.getItem(), 1), new SizedIngredient(drink, 3)), List.of(), false, result.copyWithCount(3), FluidStack.EMPTY,
                                200, false, false, false));
                    }
                }
            }
            add(new Work(Schleimlabor.id("brew/water"), Species.BREW, List.of(SizedIngredient.of(Items.GLASS_BOTTLE, 3)), List.of(SizedFluidIngredient.of(Fluids.WATER, 750)), false,
                    PotionContents.createItemStack(Items.POTION, Potions.WATER).copyWithCount(3), FluidStack.EMPTY, 40, false, false, true));
        }
    }
}
