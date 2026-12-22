package io.github.stanis360.miniplanet.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import io.github.stanis360.miniplanet.logic.PlanetMath;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** Lädt alle Dateien unter {@code data/<namespace>/planet_ores/} und sucht die passenden Blöcke im Modpack. */
public final class PlanetOres extends SimpleJsonResourceReloadListener {
    public static final PlanetOres INSTANCE = new PlanetOres();

    /** AllTheOres zuerst, weil das Modpack die Erze darauf vereinheitlicht. */
    private static final List<String> PREFERRED_NAMESPACES = List.of("minecraft", "alltheores", "allthemodium");
    private static final List<String> VARIANT_MARKERS =
            List.of("deepslate", "nether", "end_", "_end", "other", "ancient", "slate");
    private static final Logger LOGGER = LogUtils.getLogger();

    /** {@code deep} ist die Tiefenschiefer-Variante oder derselbe Block, wenn es keine gibt. */
    public record Resolved(OreEntry entry, Block block, Block deep) {}

    public record Share(Block block, double chance) {}

    private List<OreEntry> entries = List.of();
    @Nullable
    private volatile List<Resolved> resolved;

    private PlanetOres() {
        super(new Gson(), "planet_ores");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<OreEntry> loaded = new ArrayList<>();
        files.forEach((id, json) -> OreEntry.FILE_CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> LOGGER.error("Planeten-Erze {} sind fehlerhaft: {}", id, error))
                .ifPresent(loaded::addAll));
        entries = List.copyOf(loaded);
        resolved = null;
    }

    /** Tags stehen erst nach dem Laden fest, darum wird beim ersten Zugriff aufgelöst. */
    public void invalidate() {
        resolved = null;
    }

    public List<Resolved> all() {
        List<Resolved> current = resolved;
        if (current == null) {
            current = entries.stream().map(PlanetOres::resolve).flatMap(Optional::stream).toList();
            resolved = current;
            LOGGER.info("Mini-Planet kennt {} von {} Erzen in diesem Modpack", current.size(), entries.size());
        }
        return current;
    }

    private static Optional<Resolved> resolve(OreEntry entry) {
        for (String candidate : entry.blocks()) {
            if (candidate.startsWith("#")) {
                TagKey<Block> tag = TagKey.create(Registries.BLOCK, ResourceLocation.parse(candidate.substring(1)));
                List<Block> blocks = BuiltInRegistries.BLOCK.getTag(tag).stream()
                        .flatMap(set -> set.stream().map(Holder::value))
                        .filter(PlanetOres::isUsable)
                        .sorted(Comparator.comparingInt(PlanetOres::rank)
                                .thenComparingInt(b -> id(b).getPath().length())
                                .thenComparing(b -> id(b).toString()))
                        .toList();
                if (!blocks.isEmpty()) {
                    Block block = blocks.getFirst();
                    Block deep = blocks.stream()
                            .filter(b -> id(b).getPath().contains("deepslate")
                                    && id(b).getNamespace().equals(id(block).getNamespace()))
                            .findFirst().orElse(block);
                    return Optional.of(new Resolved(entry, block, deep));
                }
            } else {
                Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(candidate)).orElse(Blocks.AIR);
                if (isUsable(block)) {
                    return Optional.of(new Resolved(entry, block, block));
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isUsable(Block block) {
        // Fallende Blöcke würden aus dem schwebenden Planeten herausrieseln.
        return !block.defaultBlockState().isAir() && !(block instanceof FallingBlock)
                && !block.defaultBlockState().hasBlockEntity();
    }

    private static int rank(Block block) {
        ResourceLocation id = id(block);
        int namespace = PREFERRED_NAMESPACES.indexOf(id.getNamespace());
        int rank = namespace < 0 ? PREFERRED_NAMESPACES.size() : namespace;
        boolean variant = VARIANT_MARKERS.stream().anyMatch(id.getPath()::contains);
        return variant ? rank + 100 : rank;
    }

    private static ResourceLocation id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block);
    }

    /** Würfelt einen neuen Block aus. {@code null} heißt taubes Gestein. */
    @Nullable
    public Resolved roll(int tier, int richness, int heat, int pressure, double configMultiplier, RandomSource random) {
        List<Resolved> ores = all();
        double[] weights = new double[ores.size()];
        double sum = 0;
        double best = 0;
        for (int i = 0; i < weights.length; i++) {
            OreEntry e = ores.get(i).entry();
            if (e.minTier() <= tier) {
                double c = PlanetMath.closeness(heat, pressure, e.heat(), e.pressure(), e.spread());
                best = Math.max(best, c);
                weights[i] = c * e.weight();
                sum += weights[i];
            }
        }
        if (sum <= 0 || random.nextDouble() >= PlanetMath.oreChance(tier, richness, best) * configMultiplier) {
            return null;
        }
        double pick = random.nextDouble() * sum;
        for (int i = 0; i < weights.length; i++) {
            pick -= weights[i];
            if (pick < 0) {
                return ores.get(i);
            }
        }
        return null;
    }

    /** Die häufigsten Erze bei dieser Einstellung, für die Vorschau im Menü. */
    public List<Share> preview(int tier, int richness, int heat, int pressure, double configMultiplier, int limit) {
        List<Share> shares = new ArrayList<>();
        double sum = 0;
        double best = 0;
        for (Resolved ore : all()) {
            OreEntry e = ore.entry();
            if (e.minTier() <= tier) {
                double c = PlanetMath.closeness(heat, pressure, e.heat(), e.pressure(), e.spread());
                best = Math.max(best, c);
                sum += c * e.weight();
                shares.add(new Share(ore.block(), c * e.weight()));
            }
        }
        if (sum <= 0) {
            return List.of();
        }
        double scale = Math.min(1, PlanetMath.oreChance(tier, richness, best) * configMultiplier) / sum;
        return shares.stream()
                .map(s -> new Share(s.block(), s.chance() * scale))
                .filter(s -> s.chance() >= 0.0005)
                .sorted(Comparator.comparingDouble(Share::chance).reversed())
                .limit(limit)
                .toList();
    }
}
