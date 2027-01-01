package io.github.stanis360.himmelsfluegel.client;

import io.github.stanis360.himmelsfluegel.wings.Wings;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** Rauscht umso lauter, je schneller man fliegt. */
final class WindSound extends AbstractTickableSoundInstance {
    private static final double FROM = 24;
    private final LocalPlayer player;

    WindSound(LocalPlayer player) {
        super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        looping = true;
        delay = 0;
        volume = 0.01f;
    }

    static boolean wanted(LocalPlayer player) {
        return Wings.of(player).worn() && player.getAbilities().flying && Pilot.speed > FROM;
    }

    @Override
    public void tick() {
        if (player.isRemoved() || !wanted(player)) {
            volume -= 0.04f;
            if (volume <= 0 || player.isRemoved()) {
                stop();
            }
            return;
        }
        x = player.getX();
        y = player.getY();
        z = player.getZ();
        float part = (float) Mth.clamp((Pilot.speed - FROM) / 60, 0, 1);
        volume += (0.12f + 0.5f * part - volume) * 0.15f;
        pitch = 0.9f + 0.4f * part;
    }
}
