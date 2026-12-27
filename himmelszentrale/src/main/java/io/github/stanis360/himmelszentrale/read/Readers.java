package io.github.stanis360.himmelszentrale.read;

import com.mojang.logging.LogUtils;
import io.github.stanis360.himmelszentrale.hub.Extra;
import io.github.stanis360.himmelszentrale.hub.Group;
import io.github.stanis360.himmelszentrale.hub.Kind;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Alle Leser für andere Mods. Jede Mod hat ihre eigene Klasse, die erst geladen wird, wenn die Mod da ist. Darum läuft
 * die Zentrale auch, wenn eine davon fehlt.
 */
public final class Readers {
    public static final Logger LOG = LogUtils.getLogger();

    private final Map<BlockEntityType<?>, Kind<?>> kinds = new HashMap<>();
    private final Map<BlockEntityType<?>, Kind.Helper> helpers = new HashMap<>();
    private final Map<String, Kind<?>> byId = new HashMap<>();
    private final List<Extra.Source> extras = new ArrayList<>();

    /** Trägt die Anlagen einer Mod ein. */
    interface ModReader {
        void register(Readers readers);
    }

    /** Erst nach dem Registrieren aller Blöcke aufrufen. */
    public static Readers load() {
        Readers readers = new Readers();
        readers.add("miniplanet", () -> new PlanetReader());
        readers.add("leviathan", () -> new LeviathanReader());
        readers.add("zeitriss", () -> new RiftReader());
        readers.add("weltenbaum", () -> new TreeReader());
        readers.add("inselfang", () -> new IslandReader());
        readers.add("klangkraftwerk", () -> new SoundReader());
        readers.add("sturmzucht", () -> new StormReader());
        readers.add("vulkanzucht", () -> new VolcanoReader());
        readers.add("fluxnetworks", () -> new FluxReader());
        readers.add("stadtimglas", () -> new CityReader());
        readers.add("schwarzesloch", () -> new HoleReader());
        readers.add("spiegelinsel", () -> new MirrorReader());
        readers.add("sternweber", () -> new LoomReader());
        readers.add("albtraumfaenger", () -> new DreamReader());
        readers.add("himmelsherz", () -> new HeartReader());
        readers.add("sternengiesserei", () -> new FoundryReader());
        readers.add("lebendeswerk", () -> new HouseReader());
        readers.add("lebendeswerkzeug", () -> new OffshootReader());
        readers.add("ameisenstaat", () -> new AntReader());
        readers.add("lagerkrake", () -> new KrakenReader());
        readers.add("beutegolem", () -> new GolemReader());
        readers.add("waldriese", () -> new GiantReader());
        readers.add("wolkenweide", () -> new PastureReader());
        readers.add("schleimlabor", () -> new SlimeReader());
        readers.add("traumaquarium", () -> new ReefReader());
        readers.add("wetterwerkstatt", () -> new WeatherReader());
        return readers;
    }

    private void add(String mod, Supplier<ModReader> reader) {
        if (!ModList.get().isLoaded(mod)) {
            return;
        }
        try {
            reader.get().register(this);
        } catch (LinkageError e) {
            LOG.error("Die Himmelszentrale versteht diese Version von {} nicht", mod, e);
        }
    }

    <T extends BlockEntity> void kind(String id, Group group, Class<T> type, Kind.Reader<T> reader) {
        kind(id, group, type, "", reader);
    }

    /** Mit eigenem Namen, wenn der Block nur ein Teil vom Ganzen ist, etwa der Grundstein vom lebenden Haus. */
    <T extends BlockEntity> void kind(String id, Group group, Class<T> type, String title, Kind.Reader<T> reader) {
        swarm(id, group, type, 0, title, reader);
    }

    /** Viele gleiche kleine Anlagen nah beieinander, die nur zusammen eine Kachel bekommen. */
    <T extends BlockEntity> void swarm(String id, Group group, Class<T> type, int range, String title, Kind.Reader<T> reader) {
        Kind<T> kind = new Kind<>(id, group, type, range, title, reader);
        BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).ifPresent(entity -> {
            kinds.put(entity, kind);
            byId.put(id, kind);
        });
    }

    void helper(String id, String owner, int range) {
        BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(ResourceLocation.parse(id))
                .ifPresent(entity -> helpers.put(entity, new Kind.Helper(id, owner, range)));
    }

    void extra(Extra.Source source) {
        extras.add(source);
    }

    @Nullable
    public Kind<?> kind(BlockEntityType<?> type) {
        return kinds.get(type);
    }

    @Nullable
    public Kind<?> kind(String id) {
        return byId.get(id);
    }

    @Nullable
    public Kind.Helper helper(BlockEntityType<?> type) {
        return helpers.get(type);
    }

    public List<Extra.Source> extras() {
        return extras;
    }

    // ---------------------------------------------------------------- Kleinkram für die Leser

    static String low(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    interface Worth {
        double of(ItemStack stack);
    }

    /** Die Anlage selbst und alle gleichen, die mit ihr zusammengehören. */
    static <T extends BlockEntity> List<T> all(T first, List<BlockEntity> helpers, Class<T> type) {
        List<T> all = new ArrayList<>(List.of(first));
        helpers.stream().filter(type::isInstance).map(type::cast).forEach(all::add);
        return all;
    }

    /** Was in diesen Plätzen liegt, zusammengezählt. */
    static double sum(IItemHandler items, int first, int count, Worth worth) {
        double sum = 0;
        for (int slot = first; slot < first + count; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                sum += stack.getCount() * Math.max(0, worth.of(stack));
            }
        }
        return sum;
    }
}
