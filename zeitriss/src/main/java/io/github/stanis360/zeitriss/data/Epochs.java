package io.github.stanis360.zeitriss.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import io.github.stanis360.zeitriss.logic.RiftMath;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Lädt alle Dateien unter {@code data/<namespace>/zeitriss/epochs/} und sucht die passenden Blöcke im Modpack. */
public final class Epochs extends SimpleJsonResourceReloadListener {
    public static final Epochs INSTANCE = new Epochs();
    /** AllTheOres zuerst, weil viele Modpacks ihre Erze darauf vereinheitlichen. */
    private static final List<String> PREFERRED_NAMESPACES = List.of("minecraft", "alltheores", "allthemodium");
    private static final List<String> VARIANT_MARKERS = List.of("deepslate", "nether", "end_", "_end", "other", "ancient", "slate", "raw_");
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Entweder {@code block} zum Abbauen oder {@code item} direkt. */
    public record Source(EpochEntry entry, @Nullable Block block, Item item) {
        /** Was man im Menü und im Riss sieht. */
        public ItemStack icon() {
            return new ItemStack(block != null && block.asItem() != Items.AIR ? block.asItem() : item);
        }
    }

    public record Resolved(ResourceLocation id, Epoch epoch, List<Source> sources) {
        /** Verfügbar mit diesem Rahmen, nach einer Zeitenwende auch das ganz Seltene. */
        private static boolean open(EpochEntry entry, int tier, int turns) {
            return entry.minTier() <= (turns > 0 && tier >= RiftMath.MAX_TIER ? RiftMath.MAX_TIER + 1 : tier);
        }

        private double weight(Source source, boolean filler, int tier, int turns, double depth) {
            EpochEntry e = source.entry;
            return e.filler() != filler || !open(e, tier, turns) ? 0 : e.weight() * RiftMath.depthFactor(depth, e.depth());
        }

        /** Würfelt einen Fund aus, null nur bei einer leeren Epoche. */
        @Nullable
        public Source roll(int tier, int turns, double depth, RandomSource random) {
            boolean filler = random.nextDouble() >= RiftMath.oreShare(tier, depth);
            Source found = pick(filler, tier, turns, depth, random);
            return found == null ? pick(!filler, tier, turns, depth, random) : found;
        }

        @Nullable
        private Source pick(boolean filler, int tier, int turns, double depth, RandomSource random) {
            double sum = 0;
            for (Source source : sources) {
                sum += weight(source, filler, tier, turns, depth);
            }
            double pick = random.nextDouble() * sum;
            for (Source source : sources) {
                double weight = weight(source, filler, tier, turns, depth);
                pick -= weight;
                if (weight > 0 && pick < 0) {
                    return source;
                }
            }
            return null;
        }

        /** Anteil an allem, was bei dieser Tiefe herauskommt. */
        public double share(Source source, int tier, int turns, double depth) {
            boolean filler = source.entry.filler();
            double sum = 0;
            for (Source other : sources) {
                sum += weight(other, filler, tier, turns, depth);
            }
            double group = RiftMath.oreShare(tier, depth);
            return sum <= 0 ? 0 : weight(source, filler, tier, turns, depth) / sum * (filler ? 1 - group : group);
        }
    }

    private Map<ResourceLocation, Epoch> loaded = Map.of();
    @Nullable
    private volatile List<Resolved> resolved;

    private Epochs() {
        super(new Gson(), "zeitriss/epochs");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Epoch> next = new java.util.HashMap<>();
        files.forEach((id, json) -> Epoch.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("Epoche {} ist fehlerhaft: {}", id, error))
                .ifPresent(epoch -> next.put(id, epoch)));
        loaded = Map.copyOf(next);
        resolved = null;
    }

    /** Tags stehen erst nach dem Laden fest, darum wird beim ersten Zugriff aufgelöst. */
    public void invalidate() {
        resolved = null;
    }

    /** Alle Epochen in Spielreihenfolge. */
    public List<Resolved> all() {
        List<Resolved> current = resolved;
        if (current == null) {
            current = loaded.entrySet().stream()
                    .sorted(Comparator.comparingInt((Map.Entry<ResourceLocation, Epoch> e) -> e.getValue().order()).thenComparing(Map.Entry::getKey))
                    .map(e -> new Resolved(e.getKey(), e.getValue(), e.getValue().entries().stream().map(Epochs::resolve).flatMap(Optional::stream).toList()))
                    .toList();
            resolved = current;
            LOGGER.info("Zeitriss kennt {} Epochen mit {} Funden", current.size(), current.stream().mapToInt(e -> e.sources().size()).sum());
        }
        return current;
    }

    @Nullable
    public Resolved get(int index) {
        List<Resolved> all = all();
        return index >= 0 && index < all.size() ? all.get(index) : null;
    }

    private static Optional<Source> resolve(EpochEntry entry) {
        return entry.blocks().isEmpty()
                ? find(BuiltInRegistries.ITEM, entry.items(), item -> item != Items.AIR).map(item -> new Source(entry, null, item))
                : find(BuiltInRegistries.BLOCK, entry.blocks(), block -> !block.defaultBlockState().isAir()).map(block -> new Source(entry, block, block.asItem()));
    }

    private static <T> Optional<T> find(Registry<T> registry, List<String> candidates, Predicate<T> usable) {
        List<T> found = new ArrayList<>();
        for (String candidate : candidates) {
            if (candidate.startsWith("#")) {
                registry.getTag(TagKey.create(registry.key(), ResourceLocation.parse(candidate.substring(1))))
                        .ifPresent(set -> set.stream().map(Holder::value).filter(usable).forEach(found::add));
            } else {
                registry.getOptional(ResourceLocation.parse(candidate)).filter(usable).ifPresent(found::add);
            }
            if (!found.isEmpty()) {
                return found.stream().min(Comparator.comparingInt((T t) -> rank(registry.getKey(t)))
                        .thenComparingInt(t -> registry.getKey(t).getPath().length()).thenComparing(t -> registry.getKey(t).toString()));
            }
        }
        return Optional.empty();
    }

    private static int rank(ResourceLocation id) {
        int namespace = PREFERRED_NAMESPACES.indexOf(id.getNamespace());
        int rank = namespace < 0 ? PREFERRED_NAMESPACES.size() : namespace;
        return VARIANT_MARKERS.stream().anyMatch(id.getPath()::contains) ? rank + 100 : rank;
    }
}
