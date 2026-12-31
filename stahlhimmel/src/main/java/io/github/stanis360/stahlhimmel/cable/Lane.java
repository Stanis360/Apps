package io.github.stanis360.stahlhimmel.cable;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * Sorte einer Leitung. Jede hat ihre feste Farbe und ihre eigene Spur im Block, darum passen alle drei nebeneinander.
 * Der Abstand gilt auf allen drei Achsen, so treffen sich Kabel auch um Ecken herum. Die Reihenfolge entspricht {@link End#ITEMS} und so weiter.
 */
public enum Lane implements StringRepresentable {
    ITEM("item", 8, 0xF0883A), FLUID("fluid", 4, 0x3FA9F0), POWER("power", 12, 0xFFD23F);

    public static final Lane[] ALL = values();
    public static final Codec<Lane> CODEC = StringRepresentable.fromEnum(Lane::values);

    public final String id;
    public final float offset;
    public final int color;

    Lane(String id, float offset, int color) {
        this.id = id;
        this.offset = offset;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
