package io.github.stanis360.beutegolem.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.beutegolem.Beutegolem;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Ein Gebiet, in das der Golem ziehen kann, aus {@code data/<name>/beutegolem/area/}. Mobs und Gegenstände stehen als
 * Kennung darin, damit die Datei auch lädt, wenn eine Mod fehlt.
 */
public record Area(World world, int order, Hazard hazard, Optional<ResourceLocation> requires, int requiresStage,
                   List<Encounter> mobs, Encounter leader, List<Find> finds) {
    public static final ResourceKey<Registry<Area>> REGISTRY = ResourceKey.createRegistryKey(Beutegolem.id("area"));

    public enum World implements StringRepresentable {
        OVERWORLD, NETHER, END;

        public static final Codec<World> CODEC = StringRepresentable.fromEnum(World::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Was einem Golem ohne passende Ausrüstung zusetzt. */
    public enum Hazard implements StringRepresentable {
        NONE, WATER, DARK, HEAT, VOID;

        public static final Codec<Hazard> CODEC = StringRepresentable.fromEnum(Hazard::values);
        /** Gegenstände, die helfen, egal ob als Rüstung oder in der zweiten Hand. */
        public final TagKey<Item> items = TagKey.create(Registries.ITEM, Beutegolem.id("against_" + getSerializedName()));
        public final TagKey<Enchantment> enchantments = TagKey.create(Registries.ENCHANTMENT, Beutegolem.id("against_" + getSerializedName()));

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * {@code damage} ersetzt den Angriffswert des Mobs, zum Beispiel bei Fernkämpfern, die keinen haben. {@code health}
     * vervielfacht sein Leben, {@code hand} ist nur fürs Bild.
     */
    public record Encounter(ResourceLocation mob, int weight, Optional<Double> damage, Optional<Double> health, Optional<ResourceLocation> hand) {
        public static final Codec<Encounter> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("mob").forGetter(Encounter::mob),
                Codec.intRange(1, 10_000).optionalFieldOf("weight", 10).forGetter(Encounter::weight),
                Codec.doubleRange(0, 10_000).optionalFieldOf("damage").forGetter(Encounter::damage),
                Codec.doubleRange(0.01, 1000).optionalFieldOf("health").forGetter(Encounter::health),
                ResourceLocation.CODEC.optionalFieldOf("hand").forGetter(Encounter::hand)
        ).apply(i, Encounter::new));

        public Optional<EntityType<?>> type() {
            return BuiltInRegistries.ENTITY_TYPE.getOptional(mob);
        }
    }

    /** Ein seltener Fund. {@code chance} gilt pro besiegtem Anführer auf Stufe 1. */
    public record Find(ResourceLocation item, DataComponentPatch components, int count, double chance) {
        public static final Codec<Find> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Find::item),
                DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(Find::components),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Find::count),
                Codec.doubleRange(0, 100).fieldOf("chance").forGetter(Find::chance)
        ).apply(i, Find::new));

        public boolean exists() {
            return BuiltInRegistries.ITEM.containsKey(item);
        }

        public ItemStack stack() {
            return new ItemStack(BuiltInRegistries.ITEM.wrapAsHolder(BuiltInRegistries.ITEM.get(item)), count, components);
        }
    }

    public static final Codec<Area> CODEC = RecordCodecBuilder.create(i -> i.group(
            World.CODEC.fieldOf("world").forGetter(Area::world),
            Codec.INT.optionalFieldOf("order", 0).forGetter(Area::order),
            Hazard.CODEC.optionalFieldOf("hazard", Hazard.NONE).forGetter(Area::hazard),
            ResourceLocation.CODEC.optionalFieldOf("requires").forGetter(Area::requires),
            Codec.INT.optionalFieldOf("requires_stage", 2).forGetter(Area::requiresStage),
            Encounter.CODEC.listOf().fieldOf("mobs").forGetter(Area::mobs),
            Encounter.CODEC.fieldOf("leader").forGetter(Area::leader),
            Find.CODEC.listOf().optionalFieldOf("finds", List.of()).forGetter(Area::finds)
    ).apply(i, Area::new));

    /** Ein Gebiet, wie es in diesem Spiel vorkommt: ohne Mobs und Funde aus fehlenden Mods. */
    public record Active(ResourceLocation id, Area area, List<Encounter> mobs, List<Find> finds) {
        public Component title() {
            return title(id);
        }

        public static Component title(ResourceLocation id) {
            return Component.translatable("area." + id.getNamespace() + "." + id.getPath());
        }

        public ResourceLocation picture() {
            return id.withPath(p -> "textures/area/" + p + ".png");
        }
    }

    /** Spieler- und Serverseite haben je ein eigenes Verzeichnis, nach jedem Weltwechsel ein neues. */
    private static final Map<Registry<Area>, List<Active>> CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    public static List<Active> active(RegistryAccess registries) {
        return CACHE.computeIfAbsent(registries.registryOrThrow(REGISTRY), Area::load);
    }

    private static List<Active> load(Registry<Area> registry) {
        return registry.entrySet().stream()
                .map(e -> new Active(e.getKey().location(), e.getValue(),
                        e.getValue().mobs().stream().filter(m -> m.type().isPresent()).toList(),
                        e.getValue().finds().stream().filter(Find::exists).toList()))
                .filter(a -> !a.mobs().isEmpty() && a.area().leader().type().isPresent())
                .sorted(Comparator.comparing((Active a) -> a.area().world()).thenComparing(a -> a.area().order()).thenComparing(Active::id))
                .toList();
    }
}
