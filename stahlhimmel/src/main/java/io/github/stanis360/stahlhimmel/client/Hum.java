package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.Stahlhimmel;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Status;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Das Brummen laufender Maschinen. Von jeder Klangart ist nur die nächste Maschine zu hören,
 * sonst würden fünfzig Brecher zusammen unerträglich laut.
 */
final class Hum {
    private static final int LOOK_EVERY = 10;
    private static final Voice[] VOICES = new Voice[Type.values().length];
    private static int ticks;

    private enum Type {
        SMALL(ModContent.Sounds.HUM_SMALL, 10), POWER(ModContent.Sounds.HUM_POWER, 14), PLANT(ModContent.Sounds.HUM_PLANT, 20), GIANT(ModContent.Sounds.HUM_GIANT, 36);

        final Supplier<SoundEvent> sound;
        final int range;

        Type(Supplier<SoundEvent> sound, int range) {
            this.sound = sound;
            this.range = range;
        }

        static Type of(Kind kind) {
            return switch (kind) {
                case WELL, CONTROL_ROOM -> null;
                case WORLD_MACHINE -> GIANT;
                case STEAM_TURBINE, GAS_ENGINE, HEAT_RECOVERY, STAR_CORE -> POWER;
                case DRILL, SCRAPYARD, BRINE_BASIN -> PLANT;
                default -> kind.isPlant() ? PLANT : SMALL;
            };
        }
    }

    private Hum() {}

    static void tick() {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null || game.isPaused() || ++ticks % LOOK_EVERY != 0) {
            return;
        }
        Machine[] nearest = new Machine[VOICES.length];
        double[] best = new double[VOICES.length];
        if (Config.SOUNDS.get() && Config.HUM.get() > 0) {
            Vec3 ear = game.player.getEyePosition();
            for (Machine machine : Machine.SEEN) {
                Type type = Type.of(machine.kind);
                if (type == null || machine.getLevel() != game.level || machine.status() != Status.RUNNING) {
                    continue;
                }
                double distance = machine.getBlockPos().getCenter().distanceToSqr(ear);
                int i = type.ordinal();
                if (distance < type.range * type.range && (nearest[i] == null || distance < best[i])) {
                    nearest[i] = machine;
                    best[i] = distance;
                }
            }
        }
        for (Type type : Type.values()) {
            int i = type.ordinal();
            if (VOICES[i] != null && !game.getSoundManager().isActive(VOICES[i])) {
                VOICES[i] = null;
            }
            if (VOICES[i] == null && nearest[i] != null) {
                VOICES[i] = new Voice(type, nearest[i]);
                game.getSoundManager().play(VOICES[i]);
            } else if (VOICES[i] != null) {
                VOICES[i].target = nearest[i];
            }
        }
    }

    static void clear() {
        Machine.SEEN.clear();
        java.util.Arrays.fill(VOICES, null);
    }

    /** Ausgeschaltete Geräusche kommen gar nicht erst beim Spieler an. */
    static void filter(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound != null && sound.getLocation().getNamespace().equals(Stahlhimmel.ID) && !Config.SOUNDS.get()) {
            event.setSound(null);
        }
    }

    private static final class Voice extends AbstractTickableSoundInstance {
        private final Type type;
        private Machine target;

        Voice(Type type, Machine target) {
            super(type.sound.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.type = type;
            this.target = target;
            looping = true;
            volume = 0.001f;
            // Die Entfernung rechnet tick() selbst ein, damit jede Klangart ihre eigene Reichweite hat.
            attenuation = Attenuation.NONE;
            move(target.getBlockPos().getCenter(), 1);
        }

        private void move(Vec3 to, double by) {
            x = Mth.lerp(by, x, to.x);
            y = Mth.lerp(by, y, to.y);
            z = Mth.lerp(by, z, to.z);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            float goal = 0;
            var player = Minecraft.getInstance().player;
            if (target != null && player != null) {
                Vec3 at = target.getBlockPos().getCenter();
                move(at, 0.2);
                float near = (float) Math.max(0, 1 - at.distanceTo(player.getEyePosition()) / type.range);
                goal = near * Config.HUM.get() / 100f;
            }
            volume = Mth.approach(volume, goal, 0.02f);
            if (target == null && volume <= 0) {
                stop();
            }
        }
    }
}
