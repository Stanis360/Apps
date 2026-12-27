package io.github.stanis360.zeitriss.block;

import io.github.stanis360.zeitriss.RiftConfig;
import io.github.stanis360.zeitriss.logic.RiftMath;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Was die Spielerseite vom Riss zeigt: weiche Übergänge, Blitze, Funken und Geräusche. Läuft nur beim Spieler. */
public final class RiftView {
    private static final int HUM_INTERVAL = 90;
    private static final int FLASH_TICKS = 40;

    private float open;
    private float lastOpen;
    private float instability;
    private float lastInstability;
    private float depth;
    private float lastDepth;
    private float radius = (float) RiftMath.radius(1);
    private float lastRadius = radius;
    private float shake;
    private int flash = FLASH_TICKS;
    private int flashKind;
    private int tick;

    public float open(float partial) {
        return Mth.lerp(partial, lastOpen, open);
    }

    public float instability(float partial) {
        return Mth.lerp(partial, lastInstability, instability);
    }

    public float depth(float partial) {
        return Mth.lerp(partial, lastDepth, depth);
    }

    public float radius(float partial) {
        return Mth.lerp(partial, lastRadius, radius);
    }

    public float shake() {
        return shake;
    }

    /** 0 bis 1 während eines Lichtblitzes, sonst -1. */
    public float flash(float partial) {
        return flash >= FLASH_TICKS ? -1 : (flash + partial) / FLASH_TICKS;
    }

    public int flashKind() {
        return flashKind;
    }

    /** Für Bilder und Tests: ohne langsames Öffnen sofort zeigen. */
    public void settle(AnchorBlockEntity anchor) {
        open = lastOpen = openTarget(anchor);
        instability = lastInstability = (float) anchor.instability();
        depth = lastDepth = (float) anchor.depth();
        radius = lastRadius = (float) RiftMath.radius(anchor.tier());
        shake = 0;
        flash = FLASH_TICKS;
    }

    private static float openTarget(AnchorBlockEntity anchor) {
        return anchor.isOpen() ? 0.84f + 0.16f * anchor.opening() / 100f : 0;
    }

    void tick(AnchorBlockEntity anchor) {
        Level level = anchor.getLevel();
        if (level == null) {
            return;
        }
        tick++;
        lastOpen = open;
        lastInstability = instability;
        lastDepth = depth;
        lastRadius = radius;
        open += (openTarget(anchor) - open) * (anchor.isOpen() ? 0.07f : 0.16f);
        instability += ((float) anchor.instability() - instability) * 0.2f;
        depth += ((float) anchor.depth() - depth) * 0.2f;
        radius += ((float) RiftMath.radius(anchor.tier()) - radius) * 0.08f;
        shake *= 0.88f;
        flash = Math.min(FLASH_TICKS, flash + 1);
        if (anchor.isOpen()) {
            sounds(anchor, level);
            sparks(anchor, level);
        }
    }

    private void sounds(AnchorBlockEntity anchor, Level level) {
        float volume = RiftConfig.VOLUME.get().floatValue();
        if (volume <= 0) {
            return;
        }
        Vec3 at = anchor.riftCenter();
        if (tick % HUM_INTERVAL == 0) {
            level.playLocalSound(at.x, at.y, at.z, SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, volume * 0.35f, 0.5f + 0.1f * anchor.tier(), false);
        }
        // Das Ticken wird immer schneller, je näher der Zusammenbruch kommt.
        if (instability > 50) {
            int beat = instability > 90 ? 3 : instability > 80 ? 6 : instability > 65 ? 10 : 20;
            if (tick % beat == 0) {
                level.playLocalSound(at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, volume * (0.4f + instability / 120f),
                        tick / beat % 2 == 0 ? 0.8f : 1.1f, false);
            }
        }
    }

    private static Vec3 onRim(AnchorBlockEntity anchor, double angle, double distance, double out) {
        Vec3 side = Vec3.atLowerCornerOf(anchor.facing().getClockWise().getNormal());
        Vec3 front = Vec3.atLowerCornerOf(anchor.facing().getNormal());
        return anchor.riftCenter().add(side.scale(Math.cos(angle) * distance)).add(0, Math.sin(angle) * distance, 0).add(front.scale(out));
    }

    private void sparks(AnchorBlockEntity anchor, Level level) {
        RandomSource random = level.random;
        int count = 1 + anchor.tier() / 2 + (instability > 70 ? 2 : 0);
        for (int i = 0; i < count; i++) {
            Vec3 at = onRim(anchor, random.nextDouble() * Math.PI * 2, radius * open * (0.9 + 0.2 * random.nextDouble()), (random.nextDouble() - 0.5) * 0.6);
            if (instability > 75 && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, random.nextGaussian() * 0.4, random.nextGaussian() * 0.4, random.nextGaussian() * 0.4);
            } else {
                level.addParticle(new DustParticleOptions(Vec3.fromRGB24(anchor.epochColor()).toVector3f(), 0.9f + random.nextFloat()), at.x, at.y, at.z, 0, 0, 0);
            }
        }
    }

    void event(AnchorBlockEntity anchor, int id) {
        Level level = anchor.getLevel();
        if (level == null) {
            return;
        }
        switch (id) {
            case AnchorBlockEntity.EVENT_OPEN -> {
                flash(id);
                play(anchor, level, SoundEvents.BEACON_ACTIVATE, 1, 0.7f);
            }
            case AnchorBlockEntity.EVENT_SECURE -> {
                flash(id);
                play(anchor, level, SoundEvents.BEACON_DEACTIVATE, 0.9f, 1.3f);
                play(anchor, level, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.2f);
            }
            case AnchorBlockEntity.EVENT_COLLAPSE -> {
                flash(id);
                shake = 1;
                play(anchor, level, SoundEvents.GENERIC_EXPLODE.value(), 1, 0.6f);
                play(anchor, level, SoundEvents.GLASS_BREAK, 1, 0.5f);
                burst(anchor, level, 90);
            }
            case AnchorBlockEntity.EVENT_TURNING -> {
                flash(id);
                shake = 1.5f;
                play(anchor, level, SoundEvents.END_PORTAL_SPAWN, 0.8f, 0.8f);
                play(anchor, level, SoundEvents.GENERIC_EXPLODE.value(), 1, 0.5f);
                burst(anchor, level, 260);
            }
            case AnchorBlockEntity.EVENT_CALM -> play(anchor, level, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4f);
            case AnchorBlockEntity.EVENT_QUAKE -> {
                shake = Math.max(shake, 0.6f);
                play(anchor, level, SoundEvents.WARDEN_HEARTBEAT, 1, 0.6f);
            }
            default -> { }
        }
    }

    private void flash(int kind) {
        flash = 0;
        flashKind = kind;
    }

    private static void play(AnchorBlockEntity anchor, Level level, SoundEvent sound, float volume, float pitch) {
        Vec3 at = anchor.riftCenter();
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume * RiftConfig.VOLUME.get().floatValue() * 1.6f, pitch, false);
    }

    private void burst(AnchorBlockEntity anchor, Level level, int count) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 at = onRim(anchor, random.nextDouble() * Math.PI * 2, radius * Math.sqrt(random.nextDouble()), 0);
            level.addParticle(i % 3 == 0 ? ParticleTypes.END_ROD : ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z,
                    random.nextGaussian() * 0.25, random.nextGaussian() * 0.25, random.nextGaussian() * 0.25);
        }
    }
}
