package io.github.stanis360.inselfang.block;

import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.logic.FangMath;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.phys.Vec3;

/** Eine Insel am Haken, unterwegs zur Winde. */
public final class Haul {
    public enum Goal { DOCK, MERGE, SALVAGE }

    public final Island island;
    public final Goal goal;
    public final Vec3 from;
    public final BlockPos target;
    /** Zählt den Flug der Harpune, danach beginnt das Ziehen. */
    public int age;
    public double progress;

    Haul(Island island, Goal goal, Vec3 from, BlockPos target) {
        this.island = island;
        this.goal = goal;
        this.from = from;
        this.target = target;
    }

    public boolean shooting() {
        return age < FangMath.SHOOT_TICKS;
    }

    /** Position der Inselmitte. Der Zug beginnt mit einem Ruck und wird vor dem Anlegen sanft. */
    public Vec3 position(double progress) {
        double p = Math.clamp(progress, 0, 1);
        double eased = 1 - Math.pow(1 - p, 1.6);
        Vec3 end = Vec3.atCenterOf(target);
        double sway = Math.sin(p * Math.PI * 5) * (1 - p) * 1.5;
        Vec3 side = end.subtract(from).cross(new Vec3(0, 1, 0)).normalize().scale(sway);
        return from.lerp(end, eased).add(side).add(0, -Math.sin(p * Math.PI) * 3, 0);
    }

    CompoundTag save() {
        CompoundTag tag = island.save();
        tag.putInt("goal", goal.ordinal());
        tag.putDouble("x", from.x);
        tag.putDouble("y", from.y);
        tag.putDouble("z", from.z);
        tag.put("target", NbtUtils.writeBlockPos(target));
        tag.putInt("age", age);
        tag.putDouble("progress", progress);
        return tag;
    }

    static Haul load(CompoundTag tag) {
        Haul haul = new Haul(Island.load(tag), Goal.values()[Math.clamp(tag.getInt("goal"), 0, 2)],
                new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z")), NbtUtils.readBlockPos(tag, "target").orElse(BlockPos.ZERO));
        haul.age = tag.getInt("age");
        haul.progress = tag.getDouble("progress");
        return haul;
    }
}
