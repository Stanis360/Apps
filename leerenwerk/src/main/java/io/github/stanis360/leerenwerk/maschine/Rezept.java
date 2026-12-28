package io.github.stanis360.leerenwerk.maschine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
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

/** Ein Rezept einer Maschine. Proben müssen in der Maschine liegen und werden nicht verbraucht. */
public record Rezept(String maschine, List<Zutat> eingaben, List<Ingredient> proben, List<Menge> fluessigEin, List<Ausgabe> ausgaben, List<Menge> fluessigAus, int ticks, int fe, boolean ertrag)
        implements Recipe<RecipeInput> {
    public record Zutat(Ingredient zutat, int anzahl) {
        static final Codec<Zutat> CODEC = RecordCodecBuilder.create(i -> i.group(Ingredient.CODEC_NONEMPTY.fieldOf("zutat").forGetter(Zutat::zutat),
                Codec.INT.optionalFieldOf("anzahl", 1).forGetter(Zutat::anzahl)).apply(i, Zutat::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Zutat> STREAM = StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, Zutat::zutat, ByteBufCodecs.VAR_INT, Zutat::anzahl, Zutat::new);
    }

    public record Menge(Fluid fluid, int menge) {
        static final Codec<Menge> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(Menge::fluid),
                Codec.INT.fieldOf("menge").forGetter(Menge::menge)).apply(i, Menge::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Menge> STREAM = StreamCodec.composite(ByteBufCodecs.registry(net.minecraft.core.registries.Registries.FLUID), Menge::fluid, ByteBufCodecs.VAR_INT, Menge::menge, Menge::new);
    }

    public record Ausgabe(Item item, int anzahl, float chance) {
        static final Codec<Ausgabe> CODEC = RecordCodecBuilder.create(i -> i.group(BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(Ausgabe::item),
                Codec.INT.optionalFieldOf("anzahl", 1).forGetter(Ausgabe::anzahl), Codec.FLOAT.optionalFieldOf("chance", 1f).forGetter(Ausgabe::chance)).apply(i, Ausgabe::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Ausgabe> STREAM = StreamCodec.composite(ByteBufCodecs.registry(net.minecraft.core.registries.Registries.ITEM), Ausgabe::item, ByteBufCodecs.VAR_INT, Ausgabe::anzahl,
                ByteBufCodecs.FLOAT, Ausgabe::chance, Ausgabe::new);

        public ItemStack stapel() {
            return new ItemStack(item, anzahl);
        }

        public boolean sicher() {
            return chance >= 1;
        }
    }

    public int zutaten() {
        return eingaben.size() + proben.size() + fluessigEin.size();
    }

    /** Ab dieser Ausbaustufe passen die Zutaten in die Fächer. */
    public int mindestStufe() {
        int n = 1;
        for (Zutat z : eingaben) {
            while (n < Stufe.HOECHSTE && z.anzahl() > Stufe.fach(n)) {
                n++;
            }
        }
        for (Menge m : fluessigEin) {
            while (n < Stufe.HOECHSTE && m.menge() > Stufe.tank(n)) {
                n++;
            }
        }
        return n;
    }

    /** Das Ding, unter dem das Rezept im Menü und im ME-Netz steht. */
    public ItemStack symbol() {
        return ausgaben.isEmpty() ? ItemStack.EMPTY : ausgaben.getFirst().stapel();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return symbol();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return symbol();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Register.REZEPTFORM.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Register.REZEPTTYP.get();
    }

    public static final class Leser implements RecipeSerializer<Rezept> {
        private static final MapCodec<Rezept> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("maschine").forGetter(Rezept::maschine),
                Zutat.CODEC.listOf().optionalFieldOf("eingaben", List.of()).forGetter(Rezept::eingaben), Ingredient.CODEC_NONEMPTY.listOf().optionalFieldOf("proben", List.of()).forGetter(Rezept::proben),
                Menge.CODEC.listOf().optionalFieldOf("fluessig_ein", List.of()).forGetter(Rezept::fluessigEin), Ausgabe.CODEC.listOf().optionalFieldOf("ausgaben", List.of()).forGetter(Rezept::ausgaben),
                Menge.CODEC.listOf().optionalFieldOf("fluessig_aus", List.of()).forGetter(Rezept::fluessigAus), Codec.INT.fieldOf("ticks").forGetter(Rezept::ticks), Codec.INT.fieldOf("fe").forGetter(Rezept::fe),
                Codec.BOOL.optionalFieldOf("ertrag", true).forGetter(Rezept::ertrag))
                .apply(i, Rezept::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, Rezept> STREAM = StreamCodec.of((b, r) -> {
            b.writeUtf(r.maschine);
            Zutat.STREAM.apply(ByteBufCodecs.list()).encode(b, r.eingaben);
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).encode(b, r.proben);
            Menge.STREAM.apply(ByteBufCodecs.list()).encode(b, r.fluessigEin);
            Ausgabe.STREAM.apply(ByteBufCodecs.list()).encode(b, r.ausgaben);
            Menge.STREAM.apply(ByteBufCodecs.list()).encode(b, r.fluessigAus);
            b.writeVarInt(r.ticks);
            b.writeVarInt(r.fe);
            b.writeBoolean(r.ertrag);
        }, b -> new Rezept(b.readUtf(), Zutat.STREAM.apply(ByteBufCodecs.list()).decode(b), Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()).decode(b),
                Menge.STREAM.apply(ByteBufCodecs.list()).decode(b), Ausgabe.STREAM.apply(ByteBufCodecs.list()).decode(b), Menge.STREAM.apply(ByteBufCodecs.list()).decode(b), b.readVarInt(), b.readVarInt(), b.readBoolean()));

        @Override
        public MapCodec<Rezept> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, Rezept> streamCodec() {
            return STREAM;
        }
    }
}
