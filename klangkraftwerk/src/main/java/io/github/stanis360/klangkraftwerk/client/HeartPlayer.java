package io.github.stanis360.klangkraftwerk.client;

import io.github.stanis360.klangkraftwerk.KlangConfig;
import io.github.stanis360.klangkraftwerk.ModContent;
import io.github.stanis360.klangkraftwerk.block.CrystalBlockEntity;
import io.github.stanis360.klangkraftwerk.block.HeartBlockEntity;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Spielt das Lied auf der Spielerseite und lässt dabei die Kristalle aufleuchten. */
public final class HeartPlayer {
    private static final double HEARING_RANGE = 26;
    private static final int LEAD_TICKS = 40;
    private static final RandomSource RANDOM = SoundInstance.createUnseededRandom();

    /** Bei mehreren Herzen hört man nur das nächste, sonst spielen die Lieder durcheinander. */
    @Nullable
    private static BlockPos lead;
    private static double leadDistance;
    private static long leadUntil;

    private HeartPlayer() {}

    public static void tick(Level level, HeartBlockEntity heart) {
        long time = level.getGameTime();
        if (!heart.startStep(time / Score.STEP_TICKS)) {
            return;
        }
        Score score = Score.at(heart, time);
        if (score == null) {
            return;
        }
        int step = score.barStart() / Score.STEP_TICKS;
        int voice = score.voice(step);
        if (voice >= 0) {
            ringCrystals(level, heart, score, voice, time);
        }
        if (leads(heart, time)) {
            play(heart, score, step, voice);
        }
    }

    private static void ringCrystals(Level level, HeartBlockEntity heart, Score score, int voice, long time) {
        List<BlockPos> crystals = heart.crystals();
        int color = ToneColors.of(score.tone(voice));
        for (int i = voice; i < crystals.size(); i += score.tones().length) {
            BlockPos pos = crystals.get(i);
            if (level.getBlockEntity(pos) instanceof CrystalBlockEntity crystal) {
                crystal.ring(color, time);
                if (level.random.nextInt(6) == 0) {
                    level.addParticle(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, score.tone(voice) / 12.0, 0, 0);
                }
            }
        }
    }

    private static boolean leads(HeartBlockEntity heart, long time) {
        Vec3 ear = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = ear.distanceTo(heart.getBlockPos().getCenter());
        if (distance > HEARING_RANGE) {
            return false;
        }
        boolean free = lead == null || time > leadUntil || time < leadUntil - LEAD_TICKS || distance < leadDistance;
        if (!free && !heart.getBlockPos().equals(lead)) {
            return false;
        }
        lead = heart.getBlockPos();
        leadDistance = distance;
        leadUntil = time + LEAD_TICKS;
        return true;
    }

    /** Mit jeder Stufe kommt ein Instrument dazu. */
    private static void play(HeartBlockEntity heart, Score score, int step, int voice) {
        int stage = heart.stage();
        if (voice >= 0) {
            boolean octave = step >= 6 && score.tone(voice) < 5;
            float accent = step == 0 ? 0.8f : step == 4 ? 0.6f : 0.42f;
            sound(ModContent.CHIME, heart, accent, pitch(score.tone(voice)) * (octave ? 2 : 1));
        }
        if (stage >= 2 && step == 0) {
            sound(ModContent.BASS, heart, 0.75f, pitch(score.tone(0)));
        }
        if (stage >= 3 && (step == 0 || step == 1)) {
            sound(ModContent.CHOIR, heart, 0.3f, pitch(score.tone(step == 0 ? score.tones().length - 1 : score.tones().length / 2)));
        }
        if (stage >= 4 && (step == 3 || step == 6)) {
            sound(ModContent.SPARKLE, heart, 0.22f, pitch(score.tone(step == 3 ? 1 : 0)));
        }
        if (stage >= 5 && step == 5) {
            sound(ModContent.SPARKLE, heart, 0.18f, pitch(score.tone(2)));
        }
    }

    /** Die Aufnahmen liegen auf Fis, der Mitte zwischen C und H. */
    private static float pitch(int tone) {
        return (float) Math.pow(2, (tone - 6) / 12.0);
    }

    private static void sound(Supplier<SoundEvent> sound, HeartBlockEntity heart, float loudness, float pitch) {
        float volume = loudness * KlangConfig.VOLUME.get() / 100f;
        if (volume > 0) {
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.get(), SoundSource.BLOCKS, volume,
                    pitch, RANDOM, heart.getBlockPos()));
        }
    }

    public static void strike(HeartBlockEntity heart) {
        sound(ModContent.GONG, heart, 1, 1);
        Level level = heart.getLevel();
        if (level == null) {
            return;
        }
        Score score = Score.at(heart, level.getGameTime());
        for (int i = 0; score != null && i < heart.crystals().size(); i++) {
            if (level.getBlockEntity(heart.crystals().get(i)) instanceof CrystalBlockEntity crystal) {
                crystal.ring(ToneColors.of(score.tone(i)), level.getGameTime());
            }
        }
        Vec3 center = heart.getBlockPos().getCenter().add(0, 0.8, 0);
        for (int i = 0; i < 24; i++) {
            double angle = i * Math.PI / 12;
            level.addParticle(ParticleTypes.END_ROD, center.x, center.y, center.z, Math.cos(angle) * 0.25, 0.02, Math.sin(angle) * 0.25);
        }
    }

    /** Vorschau im Menü. */
    static void preview(HeartBlockEntity heart, int mask) {
        int[] tones = Score.tones(mask);
        for (int tone : tones) {
            sound(ModContent.CHIME, heart, 0.9f / (float) Math.sqrt(tones.length), pitch(tone));
        }
    }

    static void fanfare(HeartBlockEntity heart, int mask) {
        for (int tone : Score.tones(mask)) {
            sound(ModContent.SPARKLE, heart, 0.35f, pitch(tone));
        }
        sound(ModContent.GONG, heart, 0.5f, 1.4f);
    }
}
