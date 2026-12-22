package io.github.stanis360.weltenbaum.data;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Dauerhafte Kräfte der Kronenfrüchte. */
public enum Power implements StringRepresentable {
    HEART(0xFF5A6E, 10, new Boost(Attributes.MAX_HEALTH, 2, Operation.ADD_VALUE)),
    WIND(0x8FF0FF, 8, new Boost(Attributes.MOVEMENT_SPEED, 0.05, Operation.ADD_MULTIPLIED_BASE)),
    REACH(0xC79BFF, 8, new Boost(Attributes.BLOCK_INTERACTION_RANGE, 0.5, Operation.ADD_VALUE),
            new Boost(Attributes.ENTITY_INTERACTION_RANGE, 0.25, Operation.ADD_VALUE)),
    BARK(0xC98B55, 10, new Boost(Attributes.ARMOR, 1, Operation.ADD_VALUE),
            new Boost(Attributes.ARMOR_TOUGHNESS, 0.5, Operation.ADD_VALUE)),
    MIGHT(0xFF9A3C, 10, new Boost(Attributes.ATTACK_DAMAGE, 0.1, Operation.ADD_MULTIPLIED_BASE)),
    MINER(0xFFE066, 10, new Boost(Attributes.BLOCK_BREAK_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE)),
    FEATHER(0xF4F7FF, 6, new Boost(Attributes.SAFE_FALL_DISTANCE, 4, Operation.ADD_VALUE),
            new Boost(Attributes.JUMP_STRENGTH, 0.05, Operation.ADD_MULTIPLIED_BASE)),
    SKY(0x6FA8FF, 1, new Boost(NeoForgeMod.CREATIVE_FLIGHT, 1, Operation.ADD_VALUE));

    public record Boost(Holder<Attribute> attribute, double amount, Operation operation) {}

    public static final Codec<Power> CODEC = StringRepresentable.fromEnum(Power::values);

    public final int color;
    /** So oft wirkt dieselbe Frucht. */
    public final int max;
    public final List<Boost> boosts;

    Power(int color, int max, Boost... boosts) {
        this.color = color;
        this.max = max;
        this.boosts = List.of(boosts);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public static Power byIndex(int index) {
        return index >= 0 && index < values().length ? values()[index] : HEART;
    }
}
