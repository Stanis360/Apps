package io.github.stanis360.lebendeswerkzeug.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.stanis360.lebendeswerkzeug.Content;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Wie satt ein Stück Metall macht und wie viele Blöcke lang es das Werkzeug beflügelt. */
public record Food(int food, int boost) {
    public static final Codec<Food> CODEC = Codec.withAlternative(
            RecordCodecBuilder.create(i -> i.group(
                    Codec.intRange(1, 10_000_000).fieldOf("food").forGetter(Food::food),
                    Codec.intRange(0, 10_000_000).optionalFieldOf("boost", 0).forGetter(Food::boost)).apply(i, Food::new)),
            Codec.intRange(1, 10_000_000).xmap(food -> new Food(food, 0), Food::food));

    @Nullable
    public static Food of(ItemStack stack) {
        return stack.isEmpty() ? null : stack.getItemHolder().getData(Content.FOOD);
    }
}
