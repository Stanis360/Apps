package io.github.stanis360.zeitriss.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.zeitriss.block.AnchorBlockEntity;
import io.github.stanis360.zeitriss.block.RiftView;
import io.github.stanis360.zeitriss.logic.RiftMath;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Zeichnet Rahmen, Stundenlichter, fliegende Blöcke, Strahlen und Blitze. Am Riss stehen keine echten Blöcke. */
final class RiftRenderer implements BlockEntityRenderer<AnchorBlockEntity> {
    private static final int VIEW_DISTANCE = 192;
    private static final int GOLD = 0xFFD66B;
    private static final int DANGER = 0xFF4A2A;

    @Override
    public void render(AnchorBlockEntity anchor, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = anchor.getLevel();
        if (level == null) {
            return;
        }
        RiftView view = anchor.view;
        // Nach einem Tag springt die Zeit für Kommazahlen sonst sichtbar.
        float time = level.getGameTime() % 24000 + partial;
        float open = view.open(partial);
        float unrest = Mth.clamp(view.instability(partial) / 100, 0, 1);
        float radius = view.radius(partial);
        float flash = view.flash(partial);
        int tint = anchor.epochColor();
        BlockPos pos = anchor.getBlockPos();
        Vec3 center = anchor.riftCenter().subtract(Vec3.atLowerCornerOf(pos));
        int lit = LevelRenderer.getLightColor(level, BlockPos.containing(anchor.riftCenter()));
        lit = LightTexture.pack(Math.max(LightTexture.block(lit), (int) (4 + 9 * open)), LightTexture.sky(lit));

        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(Axis.YP.rotationDegrees(-anchor.facing().toYRot()));
        RingShape ring = RingShape.of(anchor.tier());
        float grow = radius / (float) RiftMath.radius(anchor.tier());
        frame(ring, pose, buffers, lit, time, unrest * open, view.shake(), grow, anchor.tier());
        if (open > 0.3f && anchor.isOpen()) {
            debris(anchor, pose, buffers, center, radius * open, time, unrest);
        }
        if (flash >= 0 && (view.flashKind() == AnchorBlockEntity.EVENT_COLLAPSE || view.flashKind() == AnchorBlockEntity.EVENT_TURNING)) {
            shrapnel(anchor, pose, buffers, radius, flash);
        }
        VertexConsumer glow = buffers.getBuffer(RiftTypes.GLOW);
        hours(ring, pose, glow, view.depth(partial), anchor, time, tint, grow);
        if (unrest * open > 0.55f) {
            bolts(pose, glow, radius, time, unrest, tint);
        }
        if (flash >= 0) {
            shockwave(pose, glow, radius, flash, view.flashKind(), tint);
        }
        pose.popPose();

        beams(anchor, pose.last(), glow, center, radius, time, open);
        thread(pose.last(), glow, center, radius, open, time, tint);

        RiftHud.offer(anchor);
        if (!ShaderPacks.drawingShadows()) {
            float burst = flash < 0 ? 0 : (1 - flash) * (1 - flash) * (view.flashKind() == AnchorBlockEntity.EVENT_OPEN ? 0.45f : 0.9f);
            RiftWindow.add(new RiftWindow.Sight(anchor.epochId().getPath(), tint, anchor.riftCenter(), anchor.facing(), radius, Math.max(0.001f, open),
                    unrest, burst, time, anchor.isOpen(), anchor.recent()));
        }
    }

    // ---------------------------------------------------------------- Rahmen

    private static void frame(RingShape ring, PoseStack pose, MultiBufferSource buffers, int light, float time, float unrest, float shake, float grow, int tier) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        pose.pushPose();
        pose.scale(grow, grow, grow);
        float jitter = 0.10f * shake + 0.05f * Math.max(0, unrest - 0.5f) * 2;
        int index = 0;
        for (RingShape.Piece piece : ring.pieces) {
            index++;
            float wobble = jitter == 0 ? 0 : jitter * Mth.sin(time * 2.1f + index * 1.7f);
            // Die losen Brocken der ersten Stufe schweben für sich.
            float drift = tier == 1 ? 0.035f * Mth.sin(time * 0.05f + index * 0.9f) : 0;
            float out = 1 + (wobble + drift) / 2;
            block(dispatcher, piece, piece.x() * out, piece.y() * out, piece.z() + wobble * 0.6f, 0, pose, buffers, light);
        }
        if (!ring.gear.isEmpty()) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(time * (0.12f + 0.5f * unrest)));
            for (RingShape.Piece piece : ring.gear) {
                block(dispatcher, piece, piece.x(), piece.y(), piece.z(), (float) Math.atan2(piece.y(), piece.x()), pose, buffers, light);
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void block(BlockRenderDispatcher dispatcher, RingShape.Piece piece, float x, float y, float z, float roll, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(x, y, z);
        if (roll != 0) {
            pose.mulPose(Axis.ZP.rotation(roll));
        }
        pose.scale(piece.size(), piece.size(), piece.size());
        pose.translate(-0.5f, -0.5f, -0.5f);
        dispatcher.renderSingleBlock(piece.state(), pose, buffers, piece.glows() ? LightTexture.FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** Zwölf Lichter zeigen wie eine Uhr, wie tief der Riss schon ist. Ab Tiefe 100 leuchten alle golden. */
    private static void hours(RingShape ring, PoseStack pose, VertexConsumer glow, float depth, AnchorBlockEntity anchor, float time, int tint, float grow) {
        float size = (0.05f + 0.022f * anchor.tier()) * grow;
        boolean relic = depth >= RiftMath.RELIC_DEPTH;
        for (int i = 0; i < 12; i++) {
            float fill = Mth.clamp(depth / 100 * 12 - i, 0, 1);
            if (fill <= 0 || !anchor.isOpen()) {
                continue;
            }
            float angle = Mth.HALF_PI - Mth.TWO_PI * i / 12;
            float pulse = relic ? 0.8f + 0.2f * Mth.sin(time * 0.3f - i * 0.5f) : 0.85f;
            int rgb = relic ? GOLD : RiftTypes.mix(tint, 0xFFFFFF, 0.35);
            for (int side = -1; side <= 1; side += 2) {
                float x = Mth.cos(angle) * ring.hours * grow;
                float y = Mth.sin(angle) * ring.hours * grow;
                RiftTypes.cube(pose.last(), glow, x, y, side * ring.front * grow, size * fill, RiftTypes.color(rgb, pulse));
                RiftTypes.cube(pose.last(), glow, x, y, side * ring.front * grow, size * 2.2f * fill, RiftTypes.color(rgb, 0.25 * pulse));
            }
        }
    }

    // ---------------------------------------------------------------- Bewegung

    /** Blöcke schießen aus dem Riss, wirbeln und verschwinden in der Sanduhr. */
    private static void debris(AnchorBlockEntity anchor, PoseStack pose, MultiBufferSource buffers, Vec3 center, float radius, float time, float unrest) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        int count = (int) Math.min(26, 4 + Math.sqrt(anchor.blockRate()) * 3.2);
        float sink = (float) (1.05 - center.y);
        for (int i = 0; i < count; i++) {
            BlockState state = RiftWindow.block(anchor.recent(), i);
            if (state == null) {
                continue;
            }
            float t = Mth.frac(time * (0.009f + 0.004f * unrest) + i * 0.618f);
            float a = i * 2.4f + time * 0.004f;
            float r = radius * 0.8f * Mth.sqrt(Mth.frac(i * 0.37f + 0.13f));
            float swirl = a + t * 2.6f;
            float out = Mth.sin(Math.min(1, t * 1.25f) * Mth.PI) * (1.1f + radius * 0.35f);
            float fall = t * t * (3 - 2 * t);
            float x = Mth.lerp(fall, Mth.cos(a) * r, Mth.cos(swirl) * 0.12f);
            float y = Mth.lerp(fall * fall, Mth.sin(a) * r, sink);
            float size = (0.24f + 0.045f * anchor.tier()) * Math.min(1, t * 7) * (1 - 0.65f * fall);
            pose.pushPose();
            pose.translate(x, y, out + 0.05f);
            pose.mulPose(new Quaternionf().rotationXYZ(time * 0.07f + i, time * 0.05f + i * 2, 0));
            pose.scale(size, size, size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            dispatcher.renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Beim Zusammenbruch fliegt die lose Beute auseinander. */
    private static void shrapnel(AnchorBlockEntity anchor, PoseStack pose, MultiBufferSource buffers, float radius, float flash) {
        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        float out = 1 - (1 - flash) * (1 - flash);
        for (int i = 0; i < 40; i++) {
            BlockState state = RiftWindow.block(anchor.recent(), i);
            if (state == null) {
                continue;
            }
            float a = i * 2.4f;
            float r = radius * (0.3f + 0.5f * Mth.frac(i * 0.37f) + out * (0.8f + 1.4f * Mth.frac(i * 0.71f)));
            float size = (0.3f + 0.07f * anchor.tier()) * (1 - flash);
            pose.pushPose();
            pose.translate(Mth.cos(a) * r, Mth.sin(a) * r - flash * flash * 3, (Mth.frac(i * 0.53f) - 0.35f) * out * radius * 2.2f);
            pose.mulPose(new Quaternionf().rotationXYZ(flash * 9 + i, flash * 7 + i * 2, 0));
            pose.scale(size, size, size);
            pose.translate(-0.5f, -0.5f, -0.5f);
            dispatcher.renderSingleBlock(state, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    private static void bolts(PoseStack pose, VertexConsumer glow, float radius, float time, float unrest, int tint) {
        int moment = (int) (time / 3);
        int count = (int) ((unrest - 0.5f) * 14);
        int rgb = RiftTypes.mix(tint, DANGER, Mth.clamp((unrest - 0.6f) * 2.5f, 0, 0.8f));
        for (int i = 0; i < count; i++) {
            Random random = new Random(moment * 131L + i * 977L);
            double a = random.nextDouble() * Math.PI * 2;
            double b = a + 0.35 + random.nextDouble() * 0.6;
            Vec3 at = new Vec3(Math.cos(a) * radius * 1.05, Math.sin(a) * radius * 1.05, 0.25);
            int steps = 6;
            for (int s = 1; s <= steps; s++) {
                double angle = Mth.lerp(s / (double) steps, a, b);
                double wide = radius * (1.05 + 0.32 * Math.sin(s / (double) steps * Math.PI) + (random.nextDouble() - 0.5) * 0.16);
                Vec3 next = new Vec3(Math.cos(angle) * wide, Math.sin(angle) * wide, 0.25 + (random.nextDouble() - 0.3) * radius * 0.25);
                RiftTypes.beam(pose.last(), glow, at, next, 0.012 + 0.006 * radius, RiftTypes.color(0xFFFFFF, 0.9), RiftTypes.color(0xFFFFFF, 0.9));
                RiftTypes.beam(pose.last(), glow, at, next, 0.035 + 0.014 * radius, RiftTypes.color(rgb, 0.4), RiftTypes.color(rgb, 0.4));
                at = next;
            }
        }
    }

    private static void shockwave(PoseStack pose, VertexConsumer glow, float radius, float flash, int kind, int tint) {
        int rgb = switch (kind) {
            case AnchorBlockEntity.EVENT_COLLAPSE -> DANGER;
            case AnchorBlockEntity.EVENT_TURNING -> GOLD;
            case AnchorBlockEntity.EVENT_SECURE -> 0x9BFFB0;
            default -> tint;
        };
        boolean big = kind == AnchorBlockEntity.EVENT_TURNING || kind == AnchorBlockEntity.EVENT_COLLAPSE;
        float eased = 1 - (1 - flash) * (1 - flash) * (1 - flash);
        float alpha = (1 - flash) * (1 - flash);
        for (int wave = 0; wave < (kind == AnchorBlockEntity.EVENT_TURNING ? 4 : big ? 2 : 1); wave++) {
            float reach = radius * (big ? 3.2f + wave * 1.6f : 1.7f);
            float at = radius * 0.4f + (reach - radius * 0.4f) * eased;
            float width = radius * 0.16f * (1 - flash) + 0.04f;
            pose.pushPose();
            if (wave > 0) {
                pose.mulPose(Axis.XP.rotationDegrees(wave * 47));
                pose.mulPose(Axis.YP.rotationDegrees(wave * 31));
            }
            circle(pose.last(), glow, at, width, RiftTypes.color(rgb, alpha * 0.9), RiftTypes.color(rgb, 0));
            pose.popPose();
        }
    }

    /** Heller Kreis, der nach innen und außen ausläuft. */
    private static void circle(PoseStack.Pose pose, VertexConsumer out, float radius, float width, int bright, int faint) {
        int segments = 56;
        for (int i = 0; i < segments; i++) {
            float a = Mth.TWO_PI * i / segments;
            float b = Mth.TWO_PI * (i + 1) / segments;
            for (int side = -1; side <= 1; side += 2) {
                float other = Math.max(0, radius + side * width);
                out.addVertex(pose, Mth.cos(a) * radius, Mth.sin(a) * radius, 0).setColor(bright);
                out.addVertex(pose, Mth.cos(b) * radius, Mth.sin(b) * radius, 0).setColor(bright);
                out.addVertex(pose, Mth.cos(b) * other, Mth.sin(b) * other, 0).setColor(faint);
                out.addVertex(pose, Mth.cos(a) * other, Mth.sin(a) * other, 0).setColor(faint);
            }
        }
    }

    // ---------------------------------------------------------------- Strahlen

    private static void beams(AnchorBlockEntity anchor, PoseStack.Pose pose, VertexConsumer glow, Vec3 center, float radius, float time, float open) {
        BlockPos pos = anchor.getBlockPos();
        Vec3 side = Vec3.atLowerCornerOf(anchor.facing().getClockWise().getNormal());
        int[] colors = {0x53C8DC, 0x4EA6FF, 0xFFD24E};
        for (AnchorBlockEntity.Pylon pylon : anchor.pylons()) {
            Vec3 from = Vec3.atLowerCornerOf(pylon.pos().subtract(pos)).add(0.5, 1.25, 0.5);
            Vec3 toward = from.subtract(center);
            double across = toward.dot(side);
            // Der Strahl trifft den Rahmen auf der Seite, auf der die Säule steht.
            double angle = Math.atan2(Math.min(0, toward.y) * 0.5, across);
            Vec3 to = center.add(side.scale(Math.cos(angle) * radius * 1.12)).add(0, Math.sin(angle) * radius * 1.12, 0);
            boolean strong = anchor.isOpen() && anchor.pylonsPowered();
            double alpha = (anchor.isOpen() ? strong ? 0.6 : 0.35 : 0.08) + 0.06 * Math.sin(time * 0.2 + pylon.pos().getX());
            int rgb = colors[Math.clamp(pylon.mark(), 1, 3) - 1];
            double width = 0.012 + 0.007 * pylon.mark();
            RiftTypes.beam(pose, glow, from, to, width * 0.5, RiftTypes.color(0xFFFFFF, alpha), RiftTypes.color(0xFFFFFF, alpha));
            RiftTypes.beam(pose, glow, from, to, width * 2.6, RiftTypes.color(rgb, alpha * 0.5), RiftTypes.color(rgb, alpha * 0.5));
            if (anchor.isOpen()) {
                for (int i = 0; i < 3; i++) {
                    Vec3 bead = from.lerp(to, Mth.frac(time * 0.02f + i / 3f));
                    RiftTypes.cube(pose, glow, (float) bead.x, (float) bead.y, (float) bead.z, (float) width * 2.4f, RiftTypes.color(rgb, 0.7));
                }
            }
        }
    }

    /** Feiner Lichtfaden von der Sanduhr zum Riss. */
    private static void thread(PoseStack.Pose pose, VertexConsumer glow, Vec3 center, float radius, float open, float time, int tint) {
        Vec3 from = new Vec3(0.5, 1.05, 0.5);
        Vec3 to = center.subtract(0, radius * Mth.lerp(open, 0.5f, 0.96f), 0);
        double alpha = 0.25 + 0.35 * open + 0.08 * Math.sin(time * 0.15);
        RiftTypes.beam(pose, glow, from, to, 0.02 + 0.03 * open, RiftTypes.color(0xFFFFFF, alpha), RiftTypes.color(tint, alpha));
        RiftTypes.beam(pose, glow, from, to, 0.06 + 0.09 * open, RiftTypes.color(tint, alpha * 0.45), RiftTypes.color(tint, alpha * 0.45));
    }

    // ---------------------------------------------------------------- Sichtbarkeit

    @Override
    public boolean shouldRenderOffScreen(AnchorBlockEntity anchor) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(AnchorBlockEntity anchor) {
        return new AABB(anchor.getBlockPos()).minmax(AABB.ofSize(anchor.riftCenter(), 0, 0, 0).inflate(RiftMath.radius(anchor.tier()) * 1.7 + 4));
    }
}
