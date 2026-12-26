package io.github.stanis360.wolkenweide.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.block.AnchorBlockEntity;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.level.Level;

/** Was auf der Wolke zu sehen ist. Läuft nur im Client, die Tiere hier sind Schauspieler ohne Einfluss auf den Ertrag. */
final class PastureView {
    private static final int GROWING = 1200;

    private static final class Actor {
        final Species species;
        final LivingEntity body;
        float x;
        float z;
        float oldX;
        float oldZ;
        float yaw;
        float oldYaw;
        float goalX;
        float goalZ;
        float hop;
        float oldHop;
        int rest;
        int young;

        Actor(Species species, LivingEntity body) {
            this.species = species;
            this.body = body;
        }
    }

    private final AnchorBlockEntity anchor;
    private final Random random = new Random();
    private final List<Actor> actors = new ArrayList<>();
    private long ticked = Long.MIN_VALUE;
    private boolean settled;

    private PastureView(AnchorBlockEntity anchor) {
        this.anchor = anchor;
    }

    static PastureView of(AnchorBlockEntity anchor) {
        if (anchor.view instanceof PastureView view) {
            return view;
        }
        PastureView view = new PastureView(anchor);
        anchor.view = view;
        return view;
    }

    CloudMesh mesh() {
        return CloudMesh.of(anchor.tier(), Math.floorMod(anchor.getBlockPos().hashCode(), 4));
    }

    private float radius() {
        return PastureMath.radius(anchor.tier());
    }

    /** Wo ein Schmuckstück steht: gleichmäßig verteilt auf einem Kreis. */
    private float spotX(Decor what) {
        return Mth.cos(what.ordinal() * Mth.TWO_PI / Decor.values().length + 0.9f) * radius() * 0.56f;
    }

    private float spotZ(Decor what) {
        return Mth.sin(what.ordinal() * Mth.TWO_PI / Decor.values().length + 0.9f) * radius() * 0.56f;
    }

    private float pondSize() {
        return 0.7f + radius() * 0.16f;
    }

    void update(long time) {
        if (time == ticked) {
            return;
        }
        int steps = ticked == Long.MIN_VALUE ? 1 : (int) Mth.clamp(time - ticked, 1, 5);
        ticked = time;
        cast();
        for (int i = 0; i < steps; i++) {
            for (Actor actor : actors) {
                move(actor);
            }
        }
    }

    /** Holt so viele Tiere auf die Bühne, wie zur Herde passen. */
    private void cast() {
        Level level = anchor.getLevel();
        int all = anchor.animals();
        int stage = PastureMath.shown(anchor.tier());
        for (Species species : Species.values()) {
            int count = anchor.count(species);
            int shown = all <= stage ? count : count == 0 ? 0 : Math.max(1, Math.round(count * (float) stage / all));
            int here = 0;
            for (int i = actors.size() - 1; i >= 0; i--) {
                if (actors.get(i).species == species && ++here > shown) {
                    actors.remove(i);
                }
            }
            for (; here < shown && level != null; here++) {
                Actor actor = new Actor(species, AnimalRenders.create(species, level));
                choose(actor);
                actor.x = actor.oldX = actor.goalX;
                actor.z = actor.oldZ = actor.goalZ;
                actor.yaw = actor.oldYaw = random.nextFloat() * 360;
                actor.body.tickCount = random.nextInt(4000);
                boolean pulled = anchor.loads.stream().anyMatch(AnchorRenderer::bringsAnimal);
                if (settled && !pulled && actor.body instanceof AgeableMob young) {
                    young.setBaby(true);
                    actor.young = GROWING;
                }
                choose(actor);
                actors.add(actor);
            }
        }
        settled = true;
    }

    private void choose(Actor actor) {
        boolean pond = anchor.has(Decor.POND);
        for (int tries = 0; tries < 12; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            if (actor.species.swims() && pond) {
                float far = random.nextFloat() * pondSize() * 0.45f;
                actor.goalX = spotX(Decor.POND) + Mth.cos(angle) * far;
                actor.goalZ = spotZ(Decor.POND) + Mth.sin(angle) * far;
                return;
            }
            // Viele stehen gern am Rand, dort sieht man sie auch von unten.
            float far = (random.nextInt(5) < 2 ? 0.93f : Mth.sqrt(random.nextFloat()) * 0.85f) * radius();
            actor.goalX = Mth.cos(angle) * far;
            actor.goalZ = Mth.sin(angle) * far;
            if (free(actor.goalX, actor.goalZ)) {
                return;
            }
        }
    }

    private boolean free(float x, float z) {
        for (Decor what : Decor.values()) {
            float room = what == Decor.POND ? pondSize() + 0.4f : what == Decor.FLOWERS || what == Decor.BELL ? 0.8f : 0.9f;
            if (anchor.has(what) && Mth.square(x - spotX(what)) + Mth.square(z - spotZ(what)) < room * room) {
                return false;
            }
        }
        return true;
    }

    private void move(Actor actor) {
        LivingEntity body = actor.body;
        body.tickCount++;
        actor.oldX = actor.x;
        actor.oldZ = actor.z;
        actor.oldYaw = actor.yaw;
        actor.oldHop = actor.hop;
        if (actor.young > 0 && --actor.young == 0 && body instanceof AgeableMob grown) {
            grown.setBaby(false);
        }
        if (body instanceof Sheep sheep && sheep.eatAnimationTick > 0) {
            sheep.eatAnimationTick--;
        }
        if (body instanceof Squid squid) {
            squid.oldTentacleAngle = squid.tentacleAngle;
            squid.tentacleAngle = Mth.abs(Mth.sin(body.tickCount * 0.07f)) * 0.8f;
        }
        float dx = actor.goalX - actor.x;
        float dz = actor.goalZ - actor.z;
        float way = Mth.sqrt(dx * dx + dz * dz);
        float speed = 0;
        if (actor.rest > 0) {
            actor.rest--;
        } else if (way < 0.15f) {
            choose(actor);
            actor.rest = 40 + random.nextInt(160);
            if (body instanceof Sheep sheep && random.nextInt(2) == 0) {
                sheep.eatAnimationTick = 40;
            }
        } else {
            speed = switch (actor.species) {
                case SQUID, GLOW_SQUID, TURTLE -> 0.012f;
                case SNIFFER -> 0.02f;
                case RABBIT, SILK_RABBIT, SNOW_RABBIT, MOON_RABBIT, BEE, BLOSSOM_BEE -> 0.05f;
                default -> 0.03f;
            };
            float wish = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
            float turn = Mth.clamp(Mth.wrapDegrees(wish - actor.yaw), -8, 8);
            actor.yaw += turn;
            float nx = actor.x + dx / way * speed;
            float nz = actor.z + dz / way * speed;
            if (!actor.species.swims() && !(actor.species.body == net.minecraft.world.entity.EntityType.BEE) && free(actor.x, actor.z) && !free(nx, nz)) {
                choose(actor);
                speed = 0;
            } else {
                actor.x = nx;
                actor.z = nz;
            }
        }
        // Nicht ineinander stehen.
        for (Actor other : actors) {
            float ox = actor.x - other.x;
            float oz = actor.z - other.z;
            float gap = ox * ox + oz * oz;
            float room = (body.getBbWidth() + other.body.getBbWidth()) * 0.45f;
            if (other != actor && gap < room * room && gap > 1e-5f && !actor.species.swims()) {
                float push = 0.012f / Mth.sqrt(gap);
                float px = actor.x + ox * push;
                float pz = actor.z + oz * push;
                if (free(px, pz) && px * px + pz * pz < Mth.square(radius() * 0.95f)) {
                    actor.x = px;
                    actor.z = pz;
                }
            }
        }
        actor.hop = switch (actor.species) {
            case RABBIT, SILK_RABBIT, SNOW_RABBIT, MOON_RABBIT -> speed > 0 ? Mth.abs(Mth.sin(body.tickCount * 0.35f)) * 0.22f : actor.hop * 0.5f;
            case BEE, BLOSSOM_BEE -> 1 + 0.25f * Mth.sin(body.tickCount * 0.06f);
            default -> 0;
        };
        if (body instanceof Chicken chicken) {
            chicken.oFlap = chicken.flap;
            chicken.oFlapSpeed = chicken.flapSpeed;
            boolean flutter = body.tickCount % 200 < 14;
            chicken.flapSpeed = Mth.clamp(chicken.flapSpeed + (flutter ? 0.3f : -0.2f), 0, 1);
            chicken.flap += 1.4f;
        }
        body.walkAnimation.update(speed * 14, 0.4f);
        body.yBodyRotO = body.yBodyRot;
        body.yBodyRot = actor.yaw;
        body.yHeadRotO = body.yHeadRot;
        float glance = actor.rest > 0 ? 28 * Mth.sin(body.tickCount * 0.03f) : 0;
        body.yHeadRot = actor.yaw + glance;
        body.setYRot(actor.yaw);
    }

    /** Zeichnet die Wolke mit allem darauf. Der Nullpunkt ist die Mitte der Wiese. */
    void draw(PoseStack pose, MultiBufferSource buffers, int light, float partialTick, float time, boolean animals) {
        VertexConsumer out = buffers.getBuffer(Boxes.TYPE);
        mesh().draw(pose.last(), out, light);
        tufts(pose.last(), out, light);
        for (Decor what : Decor.values()) {
            if (anchor.has(what)) {
                pose.pushPose();
                pose.translate(spotX(what), 0, spotZ(what));
                decor(what, pose, out, light, time);
                pose.popPose();
            }
        }
        if (!animals) {
            return;
        }
        for (Actor actor : actors) {
            pose.pushPose();
            float x = Mth.lerp(partialTick, actor.oldX, actor.x);
            float z = Mth.lerp(partialTick, actor.oldZ, actor.z);
            pose.translate(x, Mth.lerp(partialTick, actor.oldHop, actor.hop) + (actor.species.swims() ? -0.15f : 0), z);
            if (actor.species.swims()) {
                pose.scale(0.6f, 0.6f, 0.6f);
            }
            AnimalRenders.draw(actor.species, actor.body, Mth.rotLerp(partialTick, actor.oldYaw, actor.yaw), partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    private void tufts(PoseStack.Pose pose, VertexConsumer out, int light) {
        Random fixed = new Random(anchor.getBlockPos().asLong());
        int count = (int) (radius() * radius() * 0.8f);
        for (int i = 0; i < count; i++) {
            float angle = fixed.nextFloat() * Mth.TWO_PI;
            float far = Mth.sqrt(fixed.nextFloat()) * radius() * 0.8f;
            float x = Mth.cos(angle) * far;
            float z = Mth.sin(angle) * far;
            float high = 0.12f + fixed.nextFloat() * 0.14f;
            int kind = fixed.nextInt(6);
            if (!free(x, z)) {
                continue;
            }
            Boxes.post(pose, out, 0x7CC474, light, x, 0, z, 0.03f, high);
            Boxes.post(pose, out, 0x8ED386, light, x + 0.09f, 0, z + 0.05f, 0.03f, high * 0.7f);
            if (kind < 3) {
                Boxes.post(pose, out, new int[] {0xFFFFFF, 0xFFB3D1, 0xFFE27A}[kind], light, x, high, z, 0.055f, 0.08f);
            }
        }
    }

    private void decor(Decor what, PoseStack pose, VertexConsumer out, int light, float time) {
        PoseStack.Pose p = pose.last();
        int shine = LightTexture.FULL_BRIGHT;
        switch (what) {
            case POND -> {
                float size = pondSize();
                int cells = Math.round(size * 4);
                for (int x = -cells; x < cells; x++) {
                    for (int z = -cells; z < cells; z++) {
                        float cx = (x + 0.5f) * 0.25f;
                        float cz = (z + 0.5f) * 0.25f;
                        float r = Mth.sqrt(cx * cx + cz * cz) / size;
                        if (r > 1) {
                            continue;
                        }
                        boolean edge = r > 0.84f;
                        float wave = Mth.sin(time * 0.05f + x * 0.9f + z * 0.6f);
                        int color = edge ? ((x * 5 + z * 3 & 3) == 0 ? 0xC9CED8 : 0xAEB6C4) : Boxes.mix(0x3E9BE0, 0x7FD0F5, 0.4f + 0.35f * wave);
                        Boxes.box(p, out, color, light, x * 0.25f, 0, z * 0.25f, (x + 1) * 0.25f, edge ? 0.12f + ((x + z & 1) == 0 ? 0.05f : 0) : 0.05f, (z + 1) * 0.25f);
                    }
                }
                Boxes.box(p, out, 0x5DB85B, light, -0.35f, 0.05f, 0.3f, 0.05f, 0.08f, 0.65f);
                Boxes.post(p, out, 0xFF9CCB, light, -0.15f, 0.08f, 0.47f, 0.07f, 0.1f);
            }
            case FLOWERS -> {
                Boxes.box(p, out, 0x8A5A34, light, -0.65f, 0, -0.5f, 0.65f, 0.1f, 0.5f);
                int[] petals = {0xFF6B6B, 0xFFD24A, 0xC792FF, 0xFFFFFF, 0xFF9CCB, 0x7FB6FF};
                for (int i = 0; i < 15; i++) {
                    float x = -0.5f + i % 5 * 0.25f;
                    float z = -0.32f + i / 5 * 0.32f;
                    float high = 0.35f + (i * 7 % 5) * 0.05f;
                    float sway = 0.025f * Mth.sin(time * 0.06f + i);
                    Boxes.post(p, out, 0x5CA84F, light, x, 0.1f, z, 0.025f, high - 0.1f);
                    Boxes.post(p, out, petals[i % petals.length], light, x + sway, high, z, 0.09f, 0.1f);
                    Boxes.post(p, out, 0xFFF1A8, light, x + sway, high + 0.1f, z, 0.04f, 0.03f);
                }
            }
            case SALT -> {
                Boxes.post(p, out, 0x7A5534, light, 0, 0, 0, 0.32f, 0.15f);
                Boxes.box(p, out, 0xF6B9C4, light, -0.24f, 0.15f, -0.24f, 0.24f, 0.68f, 0.24f);
                Boxes.box(p, out, 0xFFDDE3, light, -0.14f, 0.68f, -0.2f, 0.18f, 0.82f, 0.12f);
                Boxes.box(p, out, 0xE79AAA, light, -0.26f, 0.3f, -0.1f, -0.2f, 0.5f, 0.12f);
            }
            case TREE -> {
                Boxes.post(p, out, 0x7D5735, light, 0, 0, 0, 0.16f, 1.5f);
                float sway = 0.03f * Mth.sin(time * 0.04f);
                Boxes.box(p, out, 0x63B45E, light, -0.95f + sway, 1.2f, -0.85f, 0.85f + sway, 1.75f, 0.95f);
                Boxes.box(p, out, 0x78C76E, light, -0.7f + sway, 1.75f, -0.65f, 0.65f + sway, 2.2f, 0.7f);
                Boxes.box(p, out, 0x93DA85, light, -0.35f + sway, 2.2f, -0.4f, 0.4f + sway, 2.5f, 0.35f);
                float[][] apples = {{-0.98f, 1.35f, 0.2f}, {0.3f, 1.3f, 0.97f}, {0.87f, 1.45f, -0.3f}, {-0.2f, 1.4f, -0.88f}, {0.66f, 1.9f, 0.3f}};
                for (float[] a : apples) {
                    Boxes.post(p, out, 0xF0504A, light, a[0] + sway, a[1], a[2], 0.09f, 0.18f);
                }
            }
            case NEST -> {
                Boxes.post(p, out, 0x7A5534, light, 0, 0, 0, 0.09f, 0.7f);
                Boxes.box(p, out, 0xC79A62, light, -0.4f, 0.7f, -0.36f, 0.4f, 1.25f, 0.36f);
                Boxes.box(p, out, 0x3A281A, light, -0.14f, 0.82f, 0.355f, 0.14f, 1.12f, 0.37f);
                Boxes.box(p, out, 0xF3DF8E, light, -0.2f, 0.74f, 0.36f, 0.2f, 0.82f, 0.52f);
                for (int i = 0; i < 4; i++) {
                    Boxes.box(p, out, i % 2 == 0 ? 0xD9584F : 0xC24A43, light, -0.52f + i * 0.13f, 1.25f + i * 0.11f, -0.46f, 0.52f - i * 0.13f, 1.36f + i * 0.11f, 0.46f);
                }
            }
            case LANTERN -> {
                Boxes.post(p, out, 0x4A5470, light, 0, 0, 0, 0.18f, 0.1f);
                Boxes.post(p, out, 0x5B6688, light, 0, 0.1f, 0, 0.06f, 1.5f);
                Boxes.box(p, out, 0x5B6688, light, 0, 1.52f, -0.05f, 0.45f, 1.6f, 0.05f);
                float beat = 0.5f + 0.5f * Mth.sin(time * 0.05f);
                Boxes.post(p, out, Boxes.mix(0xFFE9A0, 0xFFFFFF, beat * 0.6f), shine, 0.42f, 1.1f, 0, 0.16f, 0.32f);
                Boxes.post(p, out, 0x4A5470, light, 0.42f, 1.42f, 0, 0.19f, 0.08f);
                Boxes.post(p, out, 0x4A5470, light, 0.42f, 1.03f, 0, 0.19f, 0.07f);
            }
            case BELL -> {
                Boxes.box(p, out, 0x7D5735, light, -0.5f, 0, -0.07f, -0.36f, 1.35f, 0.07f);
                Boxes.box(p, out, 0x7D5735, light, 0.36f, 0, -0.07f, 0.5f, 1.35f, 0.07f);
                Boxes.box(p, out, 0x93693F, light, -0.6f, 1.35f, -0.1f, 0.6f, 1.5f, 0.1f);
                pose.pushPose();
                pose.translate(0, 1.35f, 0);
                pose.mulPose(Axis.XP.rotationDegrees(14 * Mth.sin(time * 0.09f)));
                Boxes.box(pose.last(), out, 0xFFD34A, light, -0.17f, -0.5f, -0.17f, 0.17f, -0.1f, 0.17f);
                Boxes.box(pose.last(), out, 0xF2B632, light, -0.25f, -0.62f, -0.25f, 0.25f, -0.5f, 0.25f);
                Boxes.box(pose.last(), out, 0x8A5A1C, light, -0.05f, -0.72f, -0.05f, 0.05f, -0.62f, 0.05f);
                pose.popPose();
            }
        }
    }
}
