package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.WorkConfig;
import io.github.stanis360.lebendeswerk.logic.Organ;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import org.jetbrains.annotations.Nullable;

/** Alles, was die Organe können, aus Datenpaketen, Tags und Ofenrezepten zusammengesucht. */
public final class Ways {
    public static final String ORE = "ore";
    public static final String POWDER = "powder";
    public static final String INGOTS = "ingots";
    public static final String SMELT = "smelt";
    public static final String WASH = "wash";
    public static final String CRYSTAL = "crystal";
    public static final String OXIDIZE = "oxidize";

    /** Ein Schalter im Menü mit allen Wegen dahinter, sortiert vom besten zum einfachsten. */
    public static final class Program {
        public final String id;
        public final boolean auto;
        public final List<Way> ways = new ArrayList<>();
        final Map<Item, List<Way>> byItem = new IdentityHashMap<>();
        final Map<String, List<Way>> byJuice = new HashMap<>();

        Program(String id, boolean auto) {
            this.id = id;
            this.auto = auto;
        }

        List<Way> of(Item item) {
            return byItem.getOrDefault(item, List.of());
        }

        List<Way> of(String juice) {
            return byJuice.getOrDefault(juice, List.of());
        }
    }

    private static final Map<RecipeManager, Ways> CACHE = new java.util.WeakHashMap<>();

    private final Map<Organ, Map<String, Program>> programs = new EnumMap<>(Organ.class);
    private final Map<String, Way> byId = new HashMap<>();

    private Ways(RecipeManager recipes, Level level) {
        List<Way> all = new ArrayList<>();
        Set<Item> ores = new HashSet<>();
        materials(all, ores);
        oxidize(all);
        for (RecipeHolder<OrganRecipe> holder : recipes.getAllRecipesFor(Content.ORGAN_RECIPE.get())) {
            Way way = holder.value().way(holder.id().toString());
            if (way != null) {
                all.add(way);
            }
        }
        for (RecipeHolder<SmeltingRecipe> holder : recipes.getAllRecipesFor(RecipeType.SMELTING)) {
            ItemStack result = holder.value().getResultItem(level.registryAccess());
            List<Item> inputs = new ArrayList<>();
            for (ItemStack stack : holder.value().getIngredients().getFirst().getItems()) {
                if (!ores.contains(stack.getItem()) && !stack.is(Items.BARRIER)) {
                    inputs.add(stack.getItem());
                }
            }
            if (!inputs.isEmpty() && !result.isEmpty()) {
                all.add(new Way("smelt/" + holder.id(), Organ.EMBER, SMELT, true, Set.of(), 0, List.of(need(inputs, 1)), Map.of(), List.of(result.copy()), Map.of(), 0.5));
            }
        }
        for (Organ organ : Organ.values()) {
            programs.put(organ, new LinkedHashMap<>());
        }
        all.sort(Comparator.comparingInt((Way w) -> -w.rank()));
        // Feste Reihenfolge im Menü: was von allein läuft, steht oben.
        List<Way> ordered = new ArrayList<>(all);
        ordered.sort(Comparator.comparing((Way w) -> !w.auto()).thenComparingDouble(Way::work).thenComparing(Way::program));
        for (Way way : ordered) {
            programs.get(way.organ()).computeIfAbsent(way.program(), id -> new Program(id, way.auto()));
        }
        for (Way way : all) {
            byId.put(way.id(), way);
            Program program = programs.get(way.organ()).get(way.program());
            program.ways.add(way);
            if (way.items().isEmpty()) {
                program.byJuice.computeIfAbsent(way.mainJuice(), k -> new ArrayList<>()).add(way);
            } else {
                for (ItemStack stack : way.items().getFirst().ingredient().getItems()) {
                    List<Way> list = program.byItem.computeIfAbsent(stack.getItem(), k -> new ArrayList<>());
                    if (!list.contains(way)) {
                        list.add(way);
                    }
                }
            }
        }
    }

    public static synchronized Ways of(Level level) {
        RecipeManager recipes = level.getRecipeManager();
        Ways ways = CACHE.get(recipes);
        if (ways == null) {
            ways = new Ways(recipes, level);
            CACHE.put(recipes, ways);
        }
        return ways;
    }

    @Nullable
    private Guide guide;

    public synchronized Guide guide() {
        if (guide == null) {
            guide = new Guide(this);
        }
        return guide;
    }

    /** Nach dem Laden von Rezepten oder Tags. */
    public static synchronized void clear() {
        CACHE.clear();
    }

    @Nullable
    public Way byId(String id) {
        return byId.get(id);
    }

    public Collection<Program> programs(Organ organ) {
        return programs.get(organ).values();
    }

    @Nullable
    public Program program(Organ organ, String id) {
        return programs.get(organ).get(id);
    }

    // ---------------------------------------------------------------- Erze

    static TagKey<Item> tag(String folder, String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", folder + "/" + name));
    }

    /** Der Gegenstand aus einem Tag, dessen Mod in der Einstellung am weitesten vorn steht. */
    @Nullable
    static Item preferred(TagKey<Item> tag) {
        List<? extends String> mods = WorkConfig.SPEC.isLoaded() ? WorkConfig.PREFERRED.get() : WorkConfig.PREFERRED.getDefault();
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

    private static List<Item> items(String folder, String name) {
        List<Item> out = new ArrayList<>();
        BuiltInRegistries.ITEM.getTagOrEmpty(tag(folder, name)).forEach(h -> out.add(h.value()));
        return out;
    }

    private static Way.Need need(List<Item> items, int count) {
        return new Way.Need(Ingredient.of(items.stream().map(ItemStack::new)), count);
    }

    @Nullable
    private static Item product(String name) {
        if (name.equals("netherite_scrap")) {
            return Items.NETHERITE_SCRAP;
        }
        if (name.equals("coal")) {
            return Items.COAL;
        }
        // Was es ohne Mods gibt, geht vor: Applied Flux nennt seinen Redstone-Kristall sonst auch einen Edelstein aus Redstone.
        for (String folder : new String[] {"gems", "dusts"}) {
            for (Item item : items(folder, name)) {
                if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)) {
                    return item;
                }
            }
        }
        for (String folder : new String[] {"gems", "dusts", "ingots"}) {
            Item found = preferred(tag(folder, name));
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static void materials(List<Way> all, Set<Item> ores) {
        Set<String> names = new TreeSet<>();
        Set<String> dusts = new TreeSet<>();
        BuiltInRegistries.ITEM.getTagNames().filter(t -> t.location().getNamespace().equals("c")).forEach(t -> {
            String path = t.location().getPath();
            int at = path.indexOf('/');
            if (at > 0 && path.indexOf('/', at + 1) < 0) {
                String folder = path.substring(0, at);
                if (folder.equals("ores") || folder.equals("raw_materials")) {
                    names.add(path.substring(at + 1));
                } else if (folder.equals("dusts")) {
                    dusts.add(path.substring(at + 1));
                }
            }
        });
        for (String name : names) {
            Item product = product(name);
            List<Item> raw = items("raw_materials", name);
            List<Item> blocks = items("storage_blocks", "raw_" + name);
            List<Item> ore = items("ores", name);
            if (product == null || raw.isEmpty() && ore.isEmpty()) {
                continue;
            }
            ores.addAll(raw);
            ores.addAll(ore);
            ores.addAll(blocks);
            // Ein Erzblock zählt so viel wie anderthalb Stück Roherz, Redstone und Lapis wie drei. Mehr ergäbe
            // zusammen mit Maschinen, die Erz aus Staub zurückbauen, eine Endlosschleife.
            boolean rich = name.equals("redstone") || name.equals("lapis");
            digest(all, name, "raw", raw, 2, 3, 2, 300, 1, product);
            digest(all, name, "ore", ore, 1, rich ? 5 : 2, rich ? 6 : 3, rich ? 900 : 450, 1.5, product);
            digest(all, name, "raw_block", blocks, 1, 13, 18, 2700, 9, product);
            all.add(new Way("wash/" + name, Organ.KIDNEY, WASH, true, Set.of(), 0, List.of(), map(Juices.PULP + name, 100, Juices.WATER, 100), List.of(),
                    Map.of(Juices.ESSENCE + name, 100), 1 / 3.0));
            // Neben der Lunge löst Chlor auch den Rest: ein Viertel mehr.
            Map<String, Integer> chlorinated = map(Juices.PULP + name, 100, Juices.WATER, 100);
            chlorinated.put(Juices.CHLORINE, 20);
            all.add(new Way("wash/" + name + "/chlorine", Organ.KIDNEY, WASH, true, Set.of(Organ.LUNG), 1, List.of(), chlorinated, List.of(),
                    Map.of(Juices.ESSENCE + name, 125), 1 / 3.0));
            all.add(new Way("crystal/" + name, Organ.MARROW, CRYSTAL, true, Set.of(), 0, List.of(), Map.of(Juices.ESSENCE + name, 100), List.of(new ItemStack(product)), Map.of(), 1 / 3.0));
        }
        for (String name : dusts) {
            Item ingot = preferred(tag("ingots", name));
            List<Item> dust = items("dusts", name);
            if (ingot != null && !dust.isEmpty()) {
                ores.addAll(dust);
                all.add(new Way("ingot/" + name, Organ.EMBER, INGOTS, true, Set.of(), 0, List.of(need(dust, 1)), Map.of(), List.of(new ItemStack(ingot)), Map.of(), 1 / 3.0));
            }
            Item powder = preferred(tag("dusts", name));
            for (String folder : new String[] {"ingots", "gems"}) {
                List<Item> solid = items(folder, name);
                solid.removeAll(dust);
                if (powder != null && !solid.isEmpty()) {
                    all.add(new Way("powder/" + folder + "/" + name, Organ.STOMACH, POWDER, false, Set.of(), 0, List.of(need(solid, 1)), Map.of(), List.of(new ItemStack(powder)), Map.of(), 0.5));
                }
            }
        }
    }

    /** Die Wege vom Erz: Magen allein, mit Nieren, Gallenblase oder Säuredrüse daneben. */
    private static void digest(List<Way> all, String name, String kind, List<Item> from, int count, int alone, int washed, int pulp, double work, Item product) {
        if (from.isEmpty()) {
            return;
        }
        String id = "ore/" + name + "/" + kind + "/";
        all.add(new Way(id + "alone", Organ.STOMACH, ORE, true, Set.of(), 0, List.of(need(from, count)), Map.of(), List.of(new ItemStack(product, alone)), Map.of(), work * count));
        all.add(new Way(id + "washed", Organ.STOMACH, ORE, true, Set.of(Organ.KIDNEY), 1, List.of(need(from, 1)), Map.of(Juices.WATER, (int) (100 * work)),
                List.of(new ItemStack(product, washed)), Map.of(), work));
        all.add(new Way(id + "pulp", Organ.STOMACH, ORE, true, Set.of(Organ.GALL), 2, List.of(need(from, 1)), Map.of(Juices.BILE, (int) (50 * work)), List.of(),
                Map.of(Juices.PULP + name, pulp), work));
        all.add(new Way(id + "acid", Organ.STOMACH, ORE, true, Set.of(Organ.ACID), 3, List.of(need(from, 1)), Map.of(Juices.ACID, (int) (50 * work)), List.of(),
                Map.of(Juices.PULP + name, pulp / 3 * 4), work));
    }

    /** Kupferblöcke rosten in Sauerstoff sofort ganz durch. */
    private static void oxidize(List<Way> all) {
        Map<Block, List<Item>> from = new LinkedHashMap<>();
        Map<Block, Block> next = WeatheringCopper.NEXT_BY_BLOCK.get();
        for (Block block : next.keySet()) {
            Block last = block;
            while (next.containsKey(last)) {
                last = next.get(last);
            }
            from.computeIfAbsent(last, k -> new ArrayList<>()).add(block.asItem());
        }
        from.forEach((last, items) -> all.add(new Way("oxidize/" + BuiltInRegistries.BLOCK.getKey(last).getPath(), Organ.LUNG, OXIDIZE, false, Set.of(), 0,
                List.of(need(items, 1)), Map.of(Juices.OXYGEN, 20), List.of(new ItemStack(last)), Map.of(), 0.5)));
    }

    private static Map<String, Integer> map(String a, int x, String b, int y) {
        Map<String, Integer> out = new LinkedHashMap<>();
        out.put(a, x);
        out.put(b, y);
        return out;
    }
}
