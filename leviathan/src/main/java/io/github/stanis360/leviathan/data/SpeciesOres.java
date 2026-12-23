package io.github.stanis360.leviathan.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.leviathan.body.Species;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

/** Welche Erze eine Art trägt. Jede Datei {@code data/<namespace>/leviathan/species/<art>.json} fügt etwas hinzu. */
public final class SpeciesOres extends SimpleJsonResourceReloadListener {
    public static final SpeciesOres INSTANCE = new SpeciesOres();
    /** AllTheOres zuerst, weil Modpacks die Erze darauf vereinheitlichen. */
    private static final List<String> PREFERRED_NAMESPACES = List.of("minecraft", "alltheores", "allthemodium");
    private static final int SAMPLES = 24;
    private static final Logger LOGGER = LogUtils.getLogger();

    /** {@code blocks} nennt Kandidaten der Reihe nach, IDs oder Tags mit "#". Der erste vorhandene gewinnt, fehlt alles, fällt der Eintrag weg. */
    private record Entry(List<String> blocks, double weight, int minTier) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.validate(Entry::validateId).listOf().fieldOf("blocks").forGetter(Entry::blocks),
                Codec.doubleRange(0, 10_000).optionalFieldOf("weight", 1.0).forGetter(Entry::weight),
                Codec.intRange(1, 6).optionalFieldOf("min_tier", 1).forGetter(Entry::minTier)
        ).apply(i, Entry::new));
        static final Codec<List<Entry>> FILE = CODEC.listOf().fieldOf("ores").codec();

        private static DataResult<String> validateId(String s) {
            return ResourceLocation.read(s.startsWith("#") ? s.substring(1) : s).map(id -> s);
        }
    }

    /** {@code minTier} ist die Kettenstufe, ab der es dieses Erz gibt. */
    public record Ore(Block block, double weight, int minTier) {}

    private Map<Species, List<Entry>> entries = Map.of();
    private volatile Map<Species, List<Ore>> resolved;
    /** Spielerseite: vom Server geschickt. */
    private static volatile Map<Species, List<Ore>> received = Map.of();

    private SpeciesOres() {
        super(new Gson(), "leviathan/species");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Species, List<Entry>> loaded = new EnumMap<>(Species.class);
        for (Species species : Species.values()) {
            List<Entry> all = new ArrayList<>();
            files.forEach((id, json) -> {
                if (id.getPath().equals(species.id())) {
                    Entry.FILE.parse(JsonOps.INSTANCE, json)
                            .resultOrPartial(error -> LOGGER.error("Erzliste {} ist fehlerhaft: {}", id, error)).ifPresent(all::addAll);
                }
            });
            loaded.put(species, all);
        }
        entries = loaded;
        resolved = null;
    }

    /** Tags stehen erst nach dem Laden fest, darum wird beim ersten Zugriff aufgelöst. */
    public void invalidate() {
        resolved = null;
    }

    public Map<Species, List<Ore>> all() {
        Map<Species, List<Ore>> current = resolved;
        if (current == null) {
            current = new EnumMap<>(Species.class);
            for (Species species : Species.values()) {
                current.put(species, entries.getOrDefault(species, List.of()).stream().map(SpeciesOres::resolve).filter(Objects::nonNull).toList());
            }
            resolved = current;
        }
        return current;
    }

    private static Ore resolve(Entry entry) {
        for (String candidate : entry.blocks()) {
            Block block = candidate.startsWith("#")
                    ? BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, ResourceLocation.parse(candidate.substring(1)))).stream()
                            .flatMap(set -> set.stream().map(Holder::value))
                            .min(Comparator.comparingInt(SpeciesOres::rank).thenComparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString())).orElse(Blocks.AIR)
                    : BuiltInRegistries.BLOCK.get(ResourceLocation.parse(candidate));
            if (block != Blocks.AIR) {
                return new Ore(block, entry.weight(), entry.minTier());
            }
        }
        return null;
    }

    private static int rank(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        int namespace = PREFERRED_NAMESPACES.indexOf(id.getNamespace());
        // Von mehreren Varianten desselben Erzes die gewöhnliche nehmen.
        boolean variant = id.getPath().contains("deepslate") || id.getPath().contains("nether_") || id.getPath().contains("end_") || id.getPath().contains("other_");
        return (namespace < 0 ? PREFERRED_NAMESPACES.size() : namespace) * 2 + (variant ? 1 : 0);
    }

    public static void receive(Map<Species, List<Ore>> ores) {
        received = ores;
    }

    public static List<Ore> client(int lineage) {
        List<Ore> list = new ArrayList<>();
        for (Species species : Species.inMask(lineage)) {
            list.addAll(received.getOrDefault(species, List.of()));
        }
        return list;
    }

    /** Alle Erze der genannten Arten. Jede Art zählt gleich viel, egal wie lang ihre Liste ist. */
    public List<Ore> of(int lineage, int tier) {
        List<Ore> list = new ArrayList<>();
        for (Species species : Species.inMask(lineage)) {
            List<Ore> own = all().getOrDefault(species, List.of()).stream().filter(o -> o.minTier <= tier).toList();
            double total = own.stream().mapToDouble(Ore::weight).sum();
            own.forEach(o -> list.add(new Ore(o.block, o.weight / total, o.minTier)));
        }
        return list;
    }

    /** Verteilt {@code amount} Erze zufällig auf die Liste. Große Mengen werden anteilig verteilt, damit es schnell geht. */
    public static Map<Block, Long> pick(List<Ore> ores, long amount, RandomSource random) {
        Map<Block, Long> picked = new HashMap<>();
        double total = ores.stream().mapToDouble(Ore::weight).sum();
        if (ores.isEmpty() || total <= 0) {
            return picked;
        }
        long left = amount;
        if (amount > 200) {
            for (Ore ore : ores) {
                long share = (long) Math.floor((amount - 100) * ore.weight / total);
                picked.merge(ore.block, share, Long::sum);
                left -= share;
            }
        }
        for (long i = 0; i < left; i++) {
            double roll = random.nextDouble() * total;
            Ore chosen = ores.getLast();
            for (Ore ore : ores) {
                roll -= ore.weight;
                if (roll < 0) {
                    chosen = ore;
                    break;
                }
            }
            picked.merge(chosen.block, 1L, Long::sum);
        }
        picked.values().removeIf(v -> v <= 0);
        return picked;
    }

    public interface Sink {
        void accept(ItemStack item, long amount);
    }

    /** Baut {@code count} Blöcke mit dem Werkzeug ab. Bei großen Mengen wird eine Stichprobe hochgerechnet. */
    public static void drops(ServerLevel level, BlockPos pos, Block block, long count, ItemStack tool, Sink sink) {
        BlockState state = block.defaultBlockState();
        int rolls = (int) Math.min(count, SAMPLES);
        List<ItemStack> sum = new ArrayList<>();
        List<Long> counts = new ArrayList<>();
        for (int i = 0; i < rolls; i++) {
            List<ItemStack> drops = Block.getDrops(state, level, pos, null, null, tool);
            if (drops.isEmpty() && !new ItemStack(block).isEmpty()) {
                // Packeis und Ähnliches gibt es sonst nur mit Behutsamkeit.
                drops = List.of(new ItemStack(block));
            }
            for (ItemStack drop : drops) {
                int at = 0;
                while (at < sum.size() && !ItemStack.isSameItemSameComponents(sum.get(at), drop)) {
                    at++;
                }
                if (at == sum.size()) {
                    sum.add(drop);
                    counts.add(0L);
                }
                counts.set(at, counts.get(at) + drop.getCount());
            }
        }
        for (int i = 0; i < sum.size(); i++) {
            double scaled = counts.get(i) * (count / (double) rolls);
            long whole = (long) scaled;
            sink.accept(sum.get(i), whole + (level.random.nextDouble() < scaled - whole ? 1 : 0));
        }
    }
}
