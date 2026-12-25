package io.github.stanis360.traumaquarium.client;

import io.github.stanis360.traumaquarium.block.HeartBlockEntity;
import io.github.stanis360.traumaquarium.logic.Coral;
import io.github.stanis360.traumaquarium.logic.Species;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Was im Becken zu sehen ist: Fische, die durchs echte Wasser schwimmen, und Korallen am Boden. Lebt nur beim Spieler. */
final class ReefView {
    private static final int SCAN_TICKS = 100;
    private static final int MAX_STEPS = 10;
    private static final int TRIES = 14;

    /** {@code turn} und {@code size} sind für jeden Stock anders, damit der Garten nicht gleichmäßig aussieht. */
    record Colony(Coral coral, Vec3 at, float turn, float size) {}

    final class Swimmer {
        final Species species;
        final float phase;
        final float scale;
        final VoxelMesh mesh;
        private final double speed;
        Vec3 pos;
        Vec3 before;
        private Vec3 target;
        private Vec3 drift = Vec3.ZERO;
        float yaw;
        float yawBefore;
        float pitch;
        float pitchBefore;

        private Swimmer(Species species) {
            this.species = species;
            mesh = VoxelMesh.of(species.id());
            phase = random.nextFloat() * 200;
            // Große Tiere müssen auch in ein kleines Becken passen.
            float room = (float) Math.min(1, Math.min(0.55 * Math.min(bounds.getXsize(), bounds.getZsize()) / Math.max(mesh.length, mesh.width),
                    0.7 * bounds.getYsize() / mesh.height));
            scale = room * (0.88f + 0.24f * random.nextFloat());
            speed = (species.tier >= 4 ? 0.028 : 0.045) * (0.8 + 0.4 * random.nextDouble()) * switch (species) {
                case HERZQUALLE, SPARSEEPFERD, UHRWERKSKRABBE -> 0.4;
                default -> 1;
            };
            pos = before = target = spot(null);
            yaw = yawBefore = random.nextFloat() * 360;
        }

        private boolean walks() {
            return species == Species.UHRWERKSKRABBE;
        }

        private boolean fits(Vec3 at) {
            double side = Math.min(mesh.length, 1.6) * scale * 0.42;
            double up = walks() ? 0 : mesh.height * scale * 0.4;
            return wet(at.x - side, at.y, at.z) && wet(at.x + side, at.y, at.z) && wet(at.x, at.y, at.z - side) && wet(at.x, at.y, at.z + side)
                    && wet(at.x, at.y - up, at.z) && wet(at.x, at.y + up, at.z);
        }

        private Vec3 spot(Vec3 near) {
            List<BlockPos> choice = walks() ? floor : cells;
            for (int i = 0; i < TRIES; i++) {
                BlockPos cell = choice.get(random.nextInt(choice.size()));
                Vec3 at = near != null && !walks() ? near.add(random.nextGaussian() * 0.7, random.nextGaussian() * 0.35, random.nextGaussian() * 0.7)
                        : new Vec3(cell.getX() + random.nextDouble(), walks() ? cell.getY() + mesh.height * scale / 2 : cell.getY() + 0.2 + random.nextDouble() * 0.6,
                        cell.getZ() + random.nextDouble());
                if (fits(at) && (pos == null || clear(pos, at))) {
                    return at;
                }
            }
            return pos == null ? Vec3.atCenterOf(choice.get(random.nextInt(choice.size()))) : pos;
        }

        private boolean clear(Vec3 from, Vec3 to) {
            int steps = (int) Math.ceil(from.distanceTo(to) * 2);
            for (int i = 1; i < steps; i++) {
                if (!fits(from.lerp(to, i / (double) steps))) {
                    return false;
                }
            }
            return true;
        }

        private void step() {
            before = pos;
            yawBefore = yaw;
            pitchBefore = pitch;
            Vec3 way = target.subtract(pos);
            if (way.lengthSqr() < 0.12 || random.nextInt(260) == 0) {
                Swimmer leader = leader();
                target = spot(leader == this ? null : leader.target);
                way = target.subtract(pos);
            }
            Vec3 wish = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(speed);
            drift = drift.lerp(wish, 0.07);
            Vec3 next = pos.add(drift);
            if (fits(next) || !fits(pos)) {
                pos = next;
            } else {
                drift = drift.scale(-0.3);
                target = spot(null);
            }
            if (drift.horizontalDistanceSqr() > 1e-5) {
                float aim = (float) Math.toDegrees(Math.atan2(-drift.z, drift.x)) + (walks() ? 90 : 0);
                yaw += Mth.clamp(Mth.wrapDegrees(aim - yaw), -5, 5);
                pitch += (Mth.clamp((float) Math.toDegrees(Math.atan2(drift.y, drift.horizontalDistance())), -25, 25) - pitch) * 0.08f;
            }
        }

        private Swimmer leader() {
            for (Swimmer other : fish) {
                if (other.species == species) {
                    return other;
                }
            }
            return this;
        }
    }

    private final HeartBlockEntity heart;
    private final Random random;
    private final LongOpenHashSet water = new LongOpenHashSet();
    private List<BlockPos> cells = List.of();
    private List<BlockPos> floor = List.of();
    private final List<Swimmer> fish = new ArrayList<>();
    private List<Colony> colonies = List.of();
    private AABB bounds;
    private long scanned;
    private int seenWater = -1;
    private long stepped;
    private int seenLevels = -1;

    ReefView(HeartBlockEntity heart) {
        this.heart = heart;
        random = new Random(heart.getBlockPos().asLong());
        bounds = new AABB(heart.getBlockPos());
    }

    AABB bounds() {
        return bounds;
    }

    List<Swimmer> fish() {
        return fish;
    }

    List<Colony> colonies() {
        return colonies;
    }

    private boolean wet(double x, double y, double z) {
        return water.contains(BlockPos.asLong(Mth.floor(x), Mth.floor(y), Mth.floor(z)));
    }

    void update(long time) {
        if (time - scanned >= SCAN_TICKS || time < scanned || heart.water() != seenWater) {
            scan();
            scanned = time;
            seenWater = heart.water();
        }
        settle();
        long steps = Mth.clamp(time - stepped, 0, MAX_STEPS);
        stepped = time;
        for (int i = 0; i < steps; i++) {
            fish.forEach(Swimmer::step);
        }
    }

    private void scan() {
        List<BlockPos> now = heart.waterCells();
        if (now.size() == cells.size() && now.stream().allMatch(p -> water.contains(p.asLong()))) {
            return;
        }
        cells = now;
        water.clear();
        cells.forEach(p -> water.add(p.asLong()));
        floor = new ArrayList<>(cells.stream().filter(p -> !water.contains(p.below().asLong())).toList());
        AABB box = new AABB(heart.getBlockPos());
        for (BlockPos p : cells) {
            box = box.minmax(new AABB(p));
        }
        bounds = box;
        fish.clear();
        seenLevels = -1;
    }

    /** Lässt neue Bewohner einziehen und verabschiedet die, die weg sind. */
    private void settle() {
        if (cells.isEmpty()) {
            fish.clear();
            colonies = List.of();
            return;
        }
        int living = 0;
        for (int slot = 0; slot < HeartBlockEntity.FISH_SLOTS; slot++) {
            Species species = heart.species(slot);
            if (species != null && heart.swims(slot)) {
                living |= species.bit();
            }
        }
        int wanted = living;
        fish.removeIf(s -> (wanted & s.species.bit()) == 0);
        for (Species species : Species.values()) {
            if ((living & species.bit()) != 0 && fish.stream().noneMatch(s -> s.species == species)) {
                for (int i = 0; i < species.school; i++) {
                    fish.add(new Swimmer(species));
                }
            }
        }
        int levels = 0;
        for (Coral coral : Coral.values()) {
            levels = levels * 6 + heart.coralLevel(coral);
        }
        if (levels != seenLevels) {
            seenLevels = levels;
            plant();
        }
    }

    /** Verteilt die Korallen auf den Boden. Jede Farbe hat feste Plätze und breitet sich von dort aus. */
    private void plant() {
        Random fixed = new Random(heart.getBlockPos().asLong() * 31 + 7);
        List<BlockPos> beds = new ArrayList<>(floor.stream().filter(p -> !p.equals(heart.getBlockPos()) && (p.getX() + p.getZ() & 1) == 0 || floor.size() < 12).toList());
        beds.remove(heart.getBlockPos());
        Collections.shuffle(beds, fixed);
        List<Colony> planted = new ArrayList<>();
        Coral[] corals = Coral.values();
        for (int i = 0; i < beds.size(); i++) {
            Coral coral = corals[i % corals.length];
            float turn = fixed.nextFloat() * 360;
            float size = 0.42f + 0.3f * fixed.nextFloat();
            double dx = 0.35 + 0.3 * fixed.nextDouble();
            double dz = 0.35 + 0.3 * fixed.nextDouble();
            int level = heart.coralLevel(coral);
            // Auf Stufe 1 steht von jeder Farbe ein Stock, auf Stufe 5 sind bis zu neun Beete voll.
            if (level > 0 && i / corals.length < level * 2 - 1) {
                BlockPos p = beds.get(i);
                planted.add(new Colony(coral, new Vec3(p.getX() + dx, p.getY(), p.getZ() + dz), turn, size * (0.7f + 0.12f * level)));
            }
        }
        colonies = planted;
    }
}
