package io.github.stanis360.weltenbaum.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.weltenbaum.logic.Sort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Inhalt der Früchte. Jede Datei {@code data/<namespace>/weltenbaum/fruits/<sorte>.json} fügt Beute hinzu. */
public final class FruitLoot extends SimpleJsonResourceReloadListener {
    public static final FruitLoot INSTANCE = new FruitLoot();

    /** AllTheOres zuerst, weil das Modpack die Erze darauf vereinheitlicht. */
    private static final List<String> PREFERRED_NAMESPACES = List.of("minecraft", "alltheores", "allthemodium");
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * {@code items} nennt Kandidaten der Reihe nach, IDs oder Tags mit "#". Der erste vorhandene gewinnt. Fehlt alles,
     * fällt der Eintrag still weg, damit die Mod auch ohne andere Mods läuft.
     */
    public record Drop(List<String> items, double chance, int min, int max) {
        static final Codec<Drop> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.validate(Drop::validateId).listOf().fieldOf("items").forGetter(Drop::items),
                Codec.doubleRange(0, 1).optionalFieldOf("chance", 1.0).forGetter(Drop::chance),
                Codec.intRange(1, 64).optionalFieldOf("min", 1).forGetter(Drop::min),
                Codec.intRange(1, 64).optionalFieldOf("max", 1).forGetter(Drop::max)
        ).apply(i, Drop::new));
        static final Codec<List<Drop>> FILE_CODEC = CODEC.listOf().fieldOf("drops").codec();

        private static DataResult<String> validateId(String s) {
            return ResourceLocation.read(s.startsWith("#") ? s.substring(1) : s).map(id -> s);
        }
    }

    public record Resolved(Item item, double chance, int min, int max) {
        public double average() {
            return chance * (min + max) / 2;
        }
    }

    private Map<Sort, List<Drop>> entries = Map.of();
    @Nullable
    private volatile Map<Sort, List<Resolved>> resolved;

    private FruitLoot() {
        super(new Gson(), "weltenbaum/fruits");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Sort, List<Drop>> loaded = new EnumMap<>(Sort.class);
        for (Sort sort : Sort.values()) {
            List<Drop> drops = new ArrayList<>();
            files.forEach((id, json) -> {
                if (id.getPath().equals(sort.id())) {
                    Drop.FILE_CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(error -> LOGGER.error("Früchte {} sind fehlerhaft: {}", id, error))
                            .ifPresent(drops::addAll);
                }
            });
            loaded.put(sort, List.copyOf(drops));
        }
        entries = loaded;
        resolved = null;
    }

    /** Tags stehen erst nach dem Laden fest, darum wird beim ersten Zugriff aufgelöst. */
    public void invalidate() {
        resolved = null;
    }

    public List<Resolved> drops(Sort sort) {
        Map<Sort, List<Resolved>> current = resolved;
        if (current == null) {
            current = new EnumMap<>(Sort.class);
            for (Map.Entry<Sort, List<Drop>> entry : entries.entrySet()) {
                current.put(entry.getKey(), entry.getValue().stream().map(FruitLoot::resolve).filter(Objects::nonNull).toList());
            }
            resolved = current;
        }
        return current.getOrDefault(sort, List.of());
    }

    @Nullable
    private static Resolved resolve(Drop drop) {
        for (String candidate : drop.items()) {
            Item item = candidate.startsWith("#")
                    ? BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(candidate.substring(1)))).stream()
                            .flatMap(set -> set.stream().map(Holder::value))
                            .min(Comparator.comparingInt(FruitLoot::rank).thenComparing(i -> id(i).toString())).orElse(Items.AIR)
                    : BuiltInRegistries.ITEM.get(ResourceLocation.parse(candidate));
            if (item != Items.AIR) {
                return new Resolved(item, drop.chance(), drop.min(), Math.max(drop.min(), drop.max()));
            }
        }
        return null;
    }

    private static int rank(Item item) {
        int namespace = PREFERRED_NAMESPACES.indexOf(id(item).getNamespace());
        return namespace < 0 ? PREFERRED_NAMESPACES.size() : namespace;
    }

    private static ResourceLocation id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    /** Öffnet mehrere Früchte und fasst die Beute zu möglichst wenigen Stapeln zusammen. */
    public List<ItemStack> open(Sort sort, int fruits, RandomSource random) {
        Map<Item, Integer> totals = new LinkedHashMap<>();
        for (Resolved drop : drops(sort)) {
            int total = 0;
            for (int i = 0; i < fruits; i++) {
                if (random.nextDouble() < drop.chance()) {
                    total += drop.min() + random.nextInt(drop.max() - drop.min() + 1);
                }
            }
            if (total > 0) {
                totals.merge(drop.item(), total, Integer::sum);
            }
        }
        List<ItemStack> stacks = new ArrayList<>();
        totals.forEach((item, total) -> addStacks(stacks, new ItemStack(item), total));
        return stacks;
    }

    public static void addStacks(List<ItemStack> out, ItemStack template, int total) {
        for (int left = total; left > 0; ) {
            int count = Math.min(left, template.getMaxStackSize());
            out.add(template.copyWithCount(count));
            left -= count;
        }
    }
}
