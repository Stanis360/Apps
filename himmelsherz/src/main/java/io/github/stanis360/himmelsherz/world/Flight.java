package io.github.stanis360.himmelsherz.world;

import io.github.stanis360.himmelsherz.Himmelsherz;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForgeMod;

/** Fliegen für immer, für alle, die das Himmelsherz einmal berührt haben. */
public final class Flight {
    private static final String KEY = "himmelsherz_flight";
    private static final ResourceLocation MODIFIER = Himmelsherz.id("flight");

    private Flight() {}

    public static boolean has(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(KEY);
    }

    /** @return ob es neu war */
    public static boolean grant(Player player) {
        boolean fresh = !has(player);
        // Nur was unter diesem Schlüssel liegt, übersteht den Tod.
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        kept.putBoolean(KEY, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        apply(player);
        return fresh;
    }

    public static void apply(Player player) {
        AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (flight != null && has(player)) {
            flight.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, 1, AttributeModifier.Operation.ADD_VALUE));
        }
    }
}
