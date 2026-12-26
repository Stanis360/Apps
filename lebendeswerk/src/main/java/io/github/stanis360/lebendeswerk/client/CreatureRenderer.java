package io.github.stanis360.lebendeswerk.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Zeichnet das ganze Werk vom Nest aus. Gerechnet wird in Kammern: x zeigt nach vorn, y nach oben, z nach rechts,
 * der Bauch liegt auf Höhe 1, weil darunter die Beine stehen.
 */
final class CreatureRenderer implements BlockEntityRenderer<NestBlockEntity> {
    private static final int BLOOD = 0xFF6A2C;
    private static final int DIM = 0x4A1E18;

    /** Weiche Bewegungen, je Werk. */
    private static final class View {
        float yaw;
        float pitch;
        float sleep;
        float last;
    }

    @Override
    public void render(NestBlockEntity nest, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = nest.getLevel();
        if (level == null) {
            return;
        }
        Body body = nest.body();
        int s = body.scale();
        int cols = body.columns();
        int rows = body.rows();
        float wide = body.width() / (float) s;
        float time = (level.getGameTime() + (nest.getBlockPos().hashCode() & 1023)) % 72000 + partialTick;
        View view = nest.view instanceof View known ? known : new View();
        nest.view = view;
        boolean awake = nest.anyWorking();

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(270 - body.facing().toYRot()));
        pose.translate(-0.5, 0, 0);
        float size = s * grown(nest, body, partialTick);
        pose.scale(size, size, size);

        int[] lights = new int[cols];
        for (int c = 0; c < cols; c++) {
            lights[c] = LevelRenderer.getLightColor(level, body.at(c * s + s / 2, s + rows * s / 2, 0));
        }
        legs(pose, buffers, body, wide, time, awake, lights);

        // Der Rumpf atmet über den Beinen.
        float breath = Mth.sin(time * (awake ? 0.09f : 0.045f));
        pose.translate(0, 1 + 0.018f * breath, 0);
        pose.pushPose();
        pose.scale(1, 1, wide * (1 + 0.012f * breath));
        frame(pose, buffers, cols, rows, time, awake, lights);
        pose.popPose();

        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(nest.stage(), c)) {
                chamber(nest, c, pose, buffers, time, lights[c % WorkMath.COLUMNS]);
            }
        }
        head(nest, view, body, wide, pose, buffers, time, awake, lights[cols - 1]);
        tail(pose, buffers, wide, time, awake, lights[0]);
        pose.popPose();
    }

    /** Von der alten Größe zur neuen, mit einem kleinen Nachschwingen. */
    private static float grown(NestBlockEntity nest, Body body, float partialTick) {
        float t = (nest.getLevel().getGameTime() - nest.grownAt + partialTick) / NestBlockEntity.GROW_TIME;
        if (t < 0 || t >= 1) {
            return 1;
        }
        float before = WorkMath.columns(nest.stageBefore) * nest.scaleBefore / (body.columns() * body.scale());
        float ease = 1 - (float) Math.pow(1 - t, 3) + Mth.sin(t * 25) * 0.05f * (1 - t);
        return Mth.lerp(ease, before, 1);
    }

    private static void legs(PoseStack pose, MultiBufferSource buffers, Body body, float wide, float time, boolean awake, int[] lights) {
        int cols = body.columns();
        int[] at = cols >= 5 ? new int[] {0, cols / 2, cols - 1} : new int[] {0, cols - 1};
        for (int i = 0; i < at.length; i++) {
            for (int side = 0; side < 2; side++) {
                pose.pushPose();
                pose.translate(at[i] + 0.5, 1, 0);
                pose.mulPose(Axis.YP.rotationDegrees(side * 180));
                // Ab und zu verlagert es das Gewicht.
                float shift = Math.max(0, Mth.sin(time * 0.013f + i * 2.4f + side * 1.3f) - 0.93f) * 40;
                pose.mulPose(Axis.ZP.rotationDegrees(side == 0 ? shift : -shift));
                pose.scale(1, 1, wide * 0.97f);
                pose.translate(-0.5, 0, -0.5);
                // Die Zehen zeigen auf beiden Seiten nach vorn.
                Parts.draw(side == 0 ? Parts.LEG : Parts.LEG_BACK, pose, buffers, lights[at[i]]);
                Parts.glow(Parts.LEG_GLOW, pose, buffers, awake ? BLOOD : DIM);
                pose.popPose();
            }
        }
    }

    private static void frame(PoseStack pose, MultiBufferSource buffers, int cols, int rows, float time, boolean awake, int[] lights) {
        for (int c = 0; c <= cols; c++) {
            int light = lights[Math.min(c, cols - 1)];
            for (int r = 0; r < rows; r++) {
                pose.pushPose();
                pose.translate(c, r, 0);
                bulge(pose, (r + 0.5f) / rows);
                Parts.draw(Parts.RIB, pose, buffers, light);
                if (c == 0) {
                    Parts.draw(Parts.BACK, pose, buffers, light);
                } else if (c == cols) {
                    Parts.draw(Parts.NECK, pose, buffers, light);
                }
                pose.popPose();
            }
        }
        for (int c = 0; c < cols; c++) {
            for (int r = 0; r <= rows; r++) {
                pose.pushPose();
                pose.translate(c, r, 0);
                bulge(pose, r / (float) rows);
                Parts.draw(Parts.DECK, pose, buffers, lights[c]);
                pose.popPose();
            }
            pose.pushPose();
            pose.translate(c, 0, 0);
            bulge(pose, 0);
            Parts.draw(Parts.BELLY, pose, buffers, lights[c]);
            // Der Rücken wölbt sich, je größer das Werk, desto höher.
            float arch = Mth.sin(Mth.PI * (c + 0.5f) / cols);
            pose.translate(0, rows, 0);
            pose.scale(1, 1 + arch * (0.3f + 0.75f * (rows - 2)), 1);
            Parts.draw(Parts.SHELL, pose, buffers, lights[c]);
            // Ein Leuchten läuft über den Rücken nach vorn.
            float wave = awake ? 0.5f + 0.5f * Mth.sin(time * 0.2f - c * 0.9f) : 0.1f;
            Parts.glow(Parts.FIN_GLOW, pose, buffers, Parts.mix(DIM, 0xFFB060, wave));
            pose.popPose();
        }
    }

    /** Der Bauch ist in der Mitte breiter als oben und unten. Setzt zugleich die Mitte des Modells auf die Mitte des Körpers. */
    private static void bulge(PoseStack pose, float height) {
        pose.scale(1, 1, 0.9f + 0.17f * Mth.sin(Mth.PI * height));
        pose.translate(0, 0, -0.5);
    }

    private static void chamber(NestBlockEntity nest, int chamber, PoseStack pose, MultiBufferSource buffers, float time, int light) {
        // Im Bauch ist es nie ganz dunkel, sonst sieht man nachts keine Organe.
        light = LightTexture.pack(Math.max(11, LightTexture.block(light)), LightTexture.sky(light));
        Organ organ = OrganItem.organ(nest.organs.getStackInSlot(chamber));
        int level = OrganItem.level(nest.organs.getStackInSlot(chamber));
        boolean working = nest.working(chamber) || organ == Organ.HEART && nest.anyWorking();
        pose.pushPose();
        pose.translate(chamber % WorkMath.COLUMNS, chamber / WorkMath.COLUMNS, -0.5);
        if (organ == null) {
            Parts.draw(Parts.BUD, pose, buffers, light);
            Parts.glow(Parts.BUD_GLOW, pose, buffers, Parts.mix(DIM, BLOOD, 0.3f + 0.3f * Mth.sin(time * 0.05f + chamber)));
            pose.popPose();
            return;
        }
        Parts.draw(Parts.STEM, pose, buffers, light);
        veins(nest, chamber, pose, buffers, time);
        float phase = time + chamber * 7;
        float x = 1;
        float y = 1;
        float turn = 0;
        float bright = working ? 0.75f + 0.25f * Mth.sin(phase * 0.25f) : 0.5f;
        switch (organ) {
            case HEART -> {
                float beat = (time % (working ? 32 : 60)) / 32;
                float thump = bump(beat, 0.08f) + 0.7f * bump(beat, 0.3f);
                x = y = 1 + 0.13f * thump;
                bright = 0.6f + 0.4f * thump;
            }
            case STOMACH -> {
                y = 1 + (working ? 0.08f : 0.02f) * Mth.sin(phase * 0.3f);
                x = 2 - y;
                turn = working ? 5 * Mth.sin(phase * 0.21f) : 0;
            }
            case EMBER -> bright = working ? 0.7f + 0.3f * Mth.sin(phase * 0.9f) * Mth.sin(phase * 0.37f) : 0.25f;
            case GALL, FAT -> {
                y = 1 + 0.04f * Mth.sin(phase * 0.12f);
                x = 1 - 0.03f * Mth.sin(phase * 0.12f);
            }
            case LIVER -> x = 1 + (working ? 0.05f : 0.015f) * Mth.sin(phase * 0.18f);
            case KIDNEY -> turn = working ? 4 * Mth.sin(phase * 0.4f) : 0;
            case MARROW -> turn = working ? phase * 3 % 360 : 0;
            case NERVE -> bright = working ? (Mth.sin(phase * 0.7f) + Mth.sin(phase * 1.13f) > 0.6f ? 1 : 0.45f) : 0.2f;
        }
        float size = 0.8f + 0.055f * level;
        pose.translate(0.5, 0.52, 0.5);
        if (organ == Organ.MARROW) {
            pose.mulPose(Axis.YP.rotationDegrees(turn));
        } else {
            pose.mulPose(Axis.ZP.rotationDegrees(turn));
        }
        pose.scale(x * size, y * size, x * size);
        pose.translate(-0.5, -0.5, -0.5);
        Parts.draw(Parts.ORGAN[organ.ordinal()], pose, buffers, light);
        int glow = level == 1 ? organ.glow : Parts.mix(organ.glow, 0xFFFFFF, 0.12f * level);
        Parts.glow(Parts.ORGAN_GLOW[organ.ordinal()], pose, buffers, Parts.mix(0x20140F, glow, bright));
        pose.popPose();
    }

    private static float bump(float t, float at) {
        return (float) Math.exp(-Math.pow((t - at) / 0.055, 2));
    }

    /** Adern zu den Nachbarn rechts und oben, in denen das Blut läuft. */
    private static void veins(NestBlockEntity nest, int chamber, PoseStack pose, MultiBufferSource buffers, float time) {
        int[] next = WorkMath.neighbours(nest.stage(), chamber);
        for (int i = 1; i < 4; i += 2) {
            if (next[i] < 0 || nest.organs.getStackInSlot(next[i]).isEmpty()) {
                continue;
            }
            boolean flows = nest.anyWorking();
            for (int k = 0; k < 4; k++) {
                float a = 0.8f + k * 0.1f;
                float wave = flows ? 0.5f + 0.5f * Mth.sin(time * 0.35f - (chamber % WorkMath.COLUMNS + chamber / WorkMath.COLUMNS + a) * 4) : 0;
                pose.pushPose();
                if (i == 1) {
                    pose.translate(a, 0.46, 0.45);
                    pose.scale(0.1f, 0.1f, 0.1f);
                } else {
                    pose.translate(0.45, a + 0.02, 0.45);
                    pose.scale(0.1f, 0.1f, 0.1f);
                }
                Parts.glow(Parts.UNIT, pose, buffers, Parts.mix(0x7A1A14, 0xFF8A4A, wave * wave));
                pose.popPose();
            }
        }
    }

    private static void head(NestBlockEntity nest, View view, Body body, float wide, PoseStack pose, MultiBufferSource buffers, float time, boolean awake, int light) {
        float passed = Mth.clamp(time - view.last, 0, 5);
        view.last = time;
        float ease = 1 - (float) Math.pow(0.88, passed);
        var player = Minecraft.getInstance().player;
        Vec3 center = body.mouthCenter();
        float yaw = 6 * Mth.sin(time * 0.021f);
        float pitch = 3 * Mth.sin(time * 0.034f);
        boolean near = player != null && player.getEyePosition().distanceToSqr(center) < 14 * 14;
        if (near) {
            Vec3 to = player.getEyePosition().subtract(center);
            float angle = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - body.facing().toYRot());
            if (Math.abs(angle) < 130) {
                yaw = Mth.clamp(-angle, -38, 38);
                pitch = Mth.clamp((float) Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))), -22, 22);
            }
        }
        view.yaw += (yaw - view.yaw) * ease;
        view.pitch += (pitch - view.pitch) * ease;
        view.sleep += ((awake || near ? 0 : 1) - view.sleep) * ease * 0.3f;

        float size = 1.05f + 0.16f * (body.rows() - 2);
        pose.pushPose();
        pose.translate(body.columns() + 0.12, body.rows() - 0.52 - view.sleep * 0.12, 0);
        pose.mulPose(Axis.YP.rotationDegrees(view.yaw));
        pose.mulPose(Axis.ZP.rotationDegrees(view.pitch - view.sleep * 14));
        pose.scale(size, size, size * Mth.lerp(0.55f, 1, wide));
        pose.translate(-0.06, -0.52, -0.5);
        Parts.draw(Parts.HEAD, pose, buffers, light);
        boolean blink = time % 97 < 4 || time % 233 < 4;
        if (view.sleep > 0.6f || blink) {
            Parts.draw(Parts.LIDS, pose, buffers, light);
        } else {
            Parts.glow(Parts.EYES, pose, buffers, awake ? 0xFFD060 : 0xC08040);
            Parts.draw(Parts.PUPILS, pose, buffers, light);
        }
        float bite = (nest.getLevel().getGameTime() - nest.bitAt) / 14f;
        float open = bite >= 0 && bite < 1 ? 26 * Math.abs(Mth.sin(bite * Mth.TWO_PI)) : 2 + 2 * Mth.sin(time * 0.05f);
        pose.translate(3 / 16f, 3 / 16f, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-open));
        pose.translate(-3 / 16f, -2.6f / 16, 0);
        Parts.draw(Parts.JAW, pose, buffers, light);
        pose.popPose();
    }

    private static void tail(PoseStack pose, MultiBufferSource buffers, float wide, float time, boolean awake, int light) {
        pose.pushPose();
        pose.translate(-0.05, 0.62, 0);
        pose.scale(0.92f, 0.92f, 0.92f * Mth.lerp(0.5f, 1, wide));
        for (int i = 0; i < 4; i++) {
            pose.mulPose(Axis.YP.rotationDegrees((awake ? 11 : 4) * Mth.sin(time * (awake ? 0.1f : 0.04f) - i * 0.7f)));
            pose.mulPose(Axis.ZP.rotationDegrees(-16 - 3 * Mth.sin(time * 0.05f - i)));
            pose.pushPose();
            pose.translate(0, -0.5, -0.5);
            Parts.draw(Parts.TAIL, pose, buffers, light);
            pose.popPose();
            pose.translate(-0.46, 0, 0);
            pose.scale(0.8f, 0.8f, 0.8f);
        }
        pose.translate(0, -0.5, -0.5);
        Parts.draw(Parts.PLUG, pose, buffers, light);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(NestBlockEntity nest) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(NestBlockEntity nest) {
        return nest.body().bounds();
    }

    /** Der Umriss einer Kammer in der Welt. */
    static AABB chamberBox(Body body, int chamber) {
        int s = body.scale();
        int f = chamber % WorkMath.COLUMNS * s;
        int u = s + chamber / WorkMath.COLUMNS * s;
        int side = body.width() / 2;
        BlockPos a = body.at(f, u, -side);
        BlockPos b = body.at(f + s - 1, u + s - 1, side);
        return AABB.encapsulatingFullBlocks(a, b);
    }
}
