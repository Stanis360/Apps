package io.github.stanis360.inselfang.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.inselfang.island.IslandKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;

/** Was angedockte Inseln liefern. Jede Datei {@code data/<namespace>/inselfang/islands/<art>.json} fügt etwas hinzu. */
public final class IslandYields extends SimpleJsonResourceReloadListener {
    public static final IslandYields INSTANCE = new IslandYields();
    /** AllTheOres zuerst, weil Modpacks die Erze darauf vereinheitlichen. */
    private static final List<String> PREFERRED_NAMESPACES = List.of("minecraft", "alltheores", "allthemodium");
    private static final Logger LOGGER = LogUtils.getLogger();

    /** {@code items} nennt Kandidaten der Reihe nach, IDs oder Tags mit "#". Der erste vorhandene gewinnt, fehlt alles, fällt der Eintrag weg. */
    private record Entry(List<String> items, double weight, int level) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.validate(Entry::validateId).listOf().fieldOf("items").forGetter(Entry::items),
                Codec.doubleRange(0, 1000).optionalFieldOf("weight", 1.0).forGetter(Entry::weight),
                Codec.intRange(1, 100).optionalFieldOf("level", 1).forGetter(Entry::level)
        ).apply(i, Entry::new));

        private static DataResult<String> validateId(String s) {
            return ResourceLocation.read(s.startsWith("#") ? s.substring(1) : s).map(id -> s);
        }
    }

    private record Content(List<Entry> yields, Optional<ResourceLocation> fluid) {
        static final Codec<Content> CODEC = RecordCodecBuilder.create(i -> i.group(
                Entry.CODEC.listOf().optionalFieldOf("yields", List.of()).forGetter(Content::yields),
                ResourceLocation.CODEC.optionalFieldOf("fluid").forGetter(Content::fluid)
        ).apply(i, Content::new));
    }

    /** {@code level} ist die Inselstufe, ab der es das gibt. */
    public record Yield(Item item, float weight, int level) {}

    public record Yields(List<Yield> items, Fluid fluid) {
        public static final Yields NONE = new Yields(List.of(), Fluids.EMPTY);

        public double totalWeight(int level) {
            double total = 0;
            for (Yield yield : items) {
                total += yield.level <= level ? yield.weight : 0;
            }
            return total;
        }

        public boolean gives(Item item) {
            return items.stream().anyMatch(y -> y.item == item);
        }
    }

    private Map<IslandKind, List<Content>> entries = Map.of();
    private volatile Map<IslandKind, Yields> resolved;
    /** Spielerseite: vom Server geschickt. */
    private static volatile List<Yields> received = List.of();

    private IslandYields() {
        super(new Gson(), "inselfang/islands");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<IslandKind, List<Content>> loaded = new EnumMap<>(IslandKind.class);
        for (IslandKind kind : IslandKind.values()) {
            List<Content> contents = new ArrayList<>();
            files.forEach((id, json) -> {
                if (id.getPath().equals(kind.id())) {
                    Content.CODEC.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(error -> LOGGER.error("Inselertrag {} ist fehlerhaft: {}", id, error)).ifPresent(contents::add);
                }
            });
            loaded.put(kind, contents);
        }
        entries = loaded;
        resolved = null;
    }

    /** Tags stehen erst nach dem Laden fest, darum wird beim ersten Zugriff aufgelöst. */
    public void invalidate() {
        resolved = null;
    }

    public Yields of(IslandKind kind) {
        Map<IslandKind, Yields> current = resolved;
        if (current == null) {
            current = new EnumMap<>(IslandKind.class);
            for (Map.Entry<IslandKind, List<Content>> entry : entries.entrySet()) {
                List<Yield> yields = entry.getValue().stream().flatMap(c -> c.yields.stream()).map(IslandYields::resolve).filter(Objects::nonNull).toList();
                Fluid fluid = entry.getValue().stream().flatMap(c -> c.fluid.stream()).map(BuiltInRegistries.FLUID::get)
                        .filter(f -> f != Fluids.EMPTY).findFirst().orElse(Fluids.EMPTY);
                current.put(entry.getKey(), new Yields(yields, fluid));
            }
            resolved = current;
        }
        return current.getOrDefault(kind, Yields.NONE);
    }

    private static Yield resolve(Entry entry) {
        for (String candidate : entry.items()) {
            Item item = candidate.startsWith("#")
                    ? BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.parse(candidate.substring(1)))).stream()
                            .flatMap(set -> set.stream().map(Holder::value))
                            .min(Comparator.comparingInt(IslandYields::rank).thenComparing(i -> BuiltInRegistries.ITEM.getKey(i).toString())).orElse(Items.AIR)
                    : BuiltInRegistries.ITEM.get(ResourceLocation.parse(candidate));
            if (item != Items.AIR) {
                return new Yield(item, (float) entry.weight(), entry.level());
            }
        }
        return null;
    }

    private static int rank(Item item) {
        int namespace = PREFERRED_NAMESPACES.indexOf(BuiltInRegistries.ITEM.getKey(item).getNamespace());
        return namespace < 0 ? PREFERRED_NAMESPACES.size() : namespace;
    }

    public static void receive(List<Yields> yields) {
        received = yields;
    }

    /** Für Menüs auf der Spielerseite. */
    public static Yields client(IslandKind kind) {
        return kind.ordinal() < received.size() ? received.get(kind.ordinal()) : Yields.NONE;
    }
}
