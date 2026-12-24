package io.github.stanis360.himmelsherz.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.himmelsherz.Himmelsherz;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Eine Aufgabe auf dem Weg zum Himmelsherz, aus {@code data/<name>/himmelsherz/goal/}. Die Gegenstände stehen als
 * Kennung darin, damit die Datei auch lädt, wenn eine Mod fehlt.
 */
public record Goal(Kind kind, int order, int color, ResourceLocation icon, List<Need> needs) {
    public static final ResourceKey<Registry<Goal>> REGISTRY = ResourceKey.createRegistryKey(Himmelsherz.id("goal"));

    public enum Kind implements StringRepresentable {
        /** Die sechs Wege zu Rohstoffen und Strom. */
        RAY,
        /** Die Meisterstücke der übrigen Mods. */
        GEM,
        /** Riesige Mengen für die Schale. */
        SHELL;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Need(ResourceLocation item, long count) {
        public static final Codec<Need> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("item").forGetter(Need::item),
                Codec.LONG.validate(c -> c > 0 ? com.mojang.serialization.DataResult.success(c)
                        : com.mojang.serialization.DataResult.error(() -> "count muss größer als 0 sein"))
                        .fieldOf("count").forGetter(Need::count)
        ).apply(i, Need::new));

        public boolean exists() {
            return BuiltInRegistries.ITEM.containsKey(item);
        }

        public Item get() {
            return BuiltInRegistries.ITEM.get(item);
        }
    }

    public static final Codec<Goal> CODEC = RecordCodecBuilder.create(i -> i.group(
            Kind.CODEC.fieldOf("kind").forGetter(Goal::kind),
            Codec.INT.optionalFieldOf("order", 0).forGetter(Goal::order),
            Codec.INT.optionalFieldOf("color", 0xFFFFFF).forGetter(Goal::color),
            ResourceLocation.CODEC.fieldOf("icon").forGetter(Goal::icon),
            ExtraCodecs.nonEmptyList(Need.CODEC.listOf()).fieldOf("needs").forGetter(Goal::needs)
    ).apply(i, Goal::new));

    /** Eine Aufgabe, von der im Spiel mindestens ein Gegenstand vorhanden ist. {@code needs} enthält nur noch diese. */
    public record Active(ResourceLocation id, Goal goal, List<Need> needs) {
        public Component title() {
            return Component.translatable("goal." + id.getNamespace() + "." + id.getPath());
        }

        public Component hint() {
            return Component.translatable("goal." + id.getNamespace() + "." + id.getPath() + ".hint");
        }

        public ItemStack icon() {
            return BuiltInRegistries.ITEM.containsKey(goal.icon()) ? new ItemStack(BuiltInRegistries.ITEM.get(goal.icon()))
                    : new ItemStack(needs.getFirst().get());
        }
    }

    public static List<Active> active(RegistryAccess registries) {
        return registries.registryOrThrow(REGISTRY).entrySet().stream()
                .map(e -> new Active(e.getKey().location(), e.getValue(), e.getValue().needs().stream().filter(Need::exists).toList()))
                .filter(a -> !a.needs().isEmpty())
                .sorted(Comparator.comparing((Active a) -> a.goal().kind()).thenComparing(a -> a.goal().order()).thenComparing(Active::id))
                .toList();
    }
}
