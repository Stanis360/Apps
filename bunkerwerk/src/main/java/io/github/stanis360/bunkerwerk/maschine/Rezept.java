package io.github.stanis360.bunkerwerk.maschine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.bunkerwerk.Register;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/** Was eine Maschine aus was macht. Die Suche übernimmt {@link Rezepte}, nicht Minecraft. */
public record Rezept(String maschine, List<Zutat> ein, List<Menge> fluidEin, List<Ausgabe> aus, List<Menge> fluidAus, int zeit, int fe, boolean netz) implements Recipe<RecipeInput> {
    public record Zutat(Ingredient zutat, int anzahl) {
        static final Codec<Zutat> CODEC = RecordCodecBuilder.create(i -> i.group(Ingredient.CODEC_NONEMPTY.fieldOf("zutat").forGetter(Zutat::zutat),
                Codec.INT.optionalFieldOf("anzahl", 1).forGetter(Zutat::anzahl)).apply(i, Zutat::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Zutat> NETZ = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, Zutat::zutat, ByteBufCodecs.VAR_INT, Zutat::anzahl, Zutat::new);
    }

    public record Menge(Fluid fluid, int menge) {
        static final Codec<Menge> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(Menge::fluid),
                Codec.INT.fieldOf("menge").forGetter(Menge::menge)).apply(i, Menge::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Menge> NETZ = StreamCodec.composite(ByteBufCodecs.registry(Registries.FLUID), Menge::fluid, ByteBufCodecs.VAR_INT, Menge::menge, Menge::new);

        public FluidStack stapel(int n) {
            return new FluidStack(fluid, menge * n);
        }
    }

    public record Ausgabe(Item item, int anzahl, double chance) {
        static final Codec<Ausgabe> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Ausgabe::item),
                Codec.INT.optionalFieldOf("anzahl", 1).forGetter(Ausgabe::anzahl), Codec.DOUBLE.optionalFieldOf("chance", 1.0).forGetter(Ausgabe::chance)).apply(i, Ausgabe::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Ausgabe> NETZ = StreamCodec.composite(ByteBufCodecs.registry(Registries.ITEM), Ausgabe::item, ByteBufCodecs.VAR_INT, Ausgabe::anzahl,
                ByteBufCodecs.DOUBLE, Ausgabe::chance, Ausgabe::new);

        public boolean sicher() {
            return chance >= 1;
        }
    }

    private static final MapCodec<Rezept> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("maschine").forGetter(Rezept::maschine),
            Zutat.CODEC.listOf().optionalFieldOf("ein", List.of()).forGetter(Rezept::ein), Menge.CODEC.listOf().optionalFieldOf("fluid_ein", List.of()).forGetter(Rezept::fluidEin),
            Ausgabe.CODEC.listOf().optionalFieldOf("aus", List.of()).forGetter(Rezept::aus), Menge.CODEC.listOf().optionalFieldOf("fluid_aus", List.of()).forGetter(Rezept::fluidAus),
            Codec.INT.fieldOf("zeit").forGetter(Rezept::zeit), Codec.INT.fieldOf("fe").forGetter(Rezept::fe), Codec.BOOL.optionalFieldOf("netz", false).forGetter(Rezept::netz))
            .apply(i, Rezept::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, Rezept> NETZ = StreamCodec.of((b, r) -> {
        b.writeUtf(r.maschine);
        Zutat.NETZ.apply(ByteBufCodecs.list()).encode(b, r.ein);
        Menge.NETZ.apply(ByteBufCodecs.list()).encode(b, r.fluidEin);
        Ausgabe.NETZ.apply(ByteBufCodecs.list()).encode(b, r.aus);
        Menge.NETZ.apply(ByteBufCodecs.list()).encode(b, r.fluidAus);
        b.writeVarInt(r.zeit).writeVarInt(r.fe).writeBoolean(r.netz);
    }, b -> new Rezept(b.readUtf(), Zutat.NETZ.apply(ByteBufCodecs.list()).decode(b), Menge.NETZ.apply(ByteBufCodecs.list()).decode(b), Ausgabe.NETZ.apply(ByteBufCodecs.list()).decode(b),
            Menge.NETZ.apply(ByteBufCodecs.list()).decode(b), b.readVarInt(), b.readVarInt(), b.readBoolean()));

    public static final class Schreiber implements RecipeSerializer<Rezept> {
        @Override
        public MapCodec<Rezept> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Rezept> streamCodec() {
            return NETZ;
        }
    }

    /** Wie viele Zutaten es hat. Enthält ein Rezept alle Zutaten eines anderen, geht das größere vor. */
    public int zutaten() {
        return ein.size() + fluidEin.size();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider p) {
        return getResultItem(p);
    }

    @Override
    public boolean canCraftInDimensions(int b, int h) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider p) {
        return aus.isEmpty() ? ItemStack.EMPTY : new ItemStack(aus.getFirst().item(), Math.min(aus.getFirst().anzahl(), 64));
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> l = NonNullList.create();
        ein.forEach(z -> l.add(z.zutat()));
        return l;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Register.VERARBEITUNG.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Register.VERARBEITUNG_ART.get();
    }
}
