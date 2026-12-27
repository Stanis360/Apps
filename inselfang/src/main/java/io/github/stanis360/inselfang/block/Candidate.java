package io.github.stanis360.inselfang.block;

import io.github.stanis360.inselfang.island.Island;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** Eine Insel, die gerade vorbeitreibt. Ihr Weg steht von Anfang an fest, darum müssen Server und Spieler nichts abgleichen. */
public record Candidate(int id, Island island, float angle, float drift, float distance, float height, long born, int life) {
    private static final int FADE = 60;

    public boolean expired(long time) {
        return time >= born + life;
    }

    /** Mitte der Insel zu einem Zeitpunkt. */
    public Vec3 position(BlockPos winch, Direction facing, double time) {
        double age = time - born;
        double a = Math.toRadians(facing.toYRot() + angle + drift * (age / life - 0.5));
        double bob = Math.sin(age * 0.013 + id) * 1.2;
        return Vec3.atCenterOf(winch).add(-Math.sin(a) * distance, height + bob, Math.cos(a) * distance);
    }

    /** Wächst beim Auftauchen aus der Ferne und schrumpft beim Verschwinden. */
    public float scale(double time) {
        double age = time - born;
        double k = Math.clamp(Math.min(age, life - age) / FADE, 0, 1);
        return (float) (k * k * (3 - 2 * k));
    }

    CompoundTag save() {
        CompoundTag tag = island.save();
        tag.putInt("id", id);
        tag.putFloat("angle", angle);
        tag.putFloat("drift", drift);
        tag.putFloat("distance", distance);
        tag.putFloat("height", height);
        tag.putLong("born", born);
        tag.putInt("life", life);
        return tag;
    }

    static Candidate load(CompoundTag tag) {
        return new Candidate(tag.getInt("id"), Island.load(tag), tag.getFloat("angle"), tag.getFloat("drift"), tag.getFloat("distance"),
                tag.getFloat("height"), tag.getLong("born"), Math.max(1, tag.getInt("life")));
    }
}
