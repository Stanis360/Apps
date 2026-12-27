package io.github.stanis360.sternweber.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.sternweber.beast.StarBeast;
import io.github.stanis360.sternweber.client.BeastModel.Part;
import io.github.stanis360.sternweber.logic.BeastKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zeichnet ein Sternentier als Körper, als Kometen auf dem Weg zum Himmel oder als Sternbild. */
final class BeastRenderer extends EntityRenderer<StarBeast> {
    private static final float FIGURE_SIZE = 7;
    private static final float HOP = 2.6f;

    private final ItemRenderer items;

    BeastRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(StarBeast beast) {
        return BeastModel.of(beast.kind()).texture();
    }

    @Override
    public void render(StarBeast beast, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = beast.tickCount + partial + beast.getId() * 17;
        Vec3 eye = entityRenderDispatcher.camera.getPosition().subtract(beast.getPosition(partial));
        switch (beast.looks()) {
            case StarBeast.FIGURE -> figure(beast.kind(), pose, buffers, eye, time);
            case StarBeast.COMET -> comet(beast, pose, buffers, eye, time);
            default -> body(beast, partial, pose, buffers, eye, time);
        }
    }

    private void body(StarBeast beast, float partial, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time) {
        BeastKind kind = beast.kind();
        BeastModel model = BeastModel.of(kind);
        float walked = Mth.lerp(partial, beast.walkedOld, beast.walked);
        float pace = Mth.lerp(partial, beast.paceOld, beast.pace);
        float yaw = Mth.rotLerp(partial, beast.yRotO, beast.getYRot());
        // Je Stufe ein wenig größer.
        float scale = (kind == BeastKind.WHALE ? 1.1f : 0.85f) * (1 + 0.03f * (beast.beastLevel() - 1)) / 16;
        double lift = switch (kind) {
            case HARE -> Math.abs(Math.sin(walked / HOP * Math.PI)) * 0.9 * pace + (beast.busy() ? Math.abs(Math.sin(time * 0.45)) * 0.12 : 0);
            case WHALE -> Math.sin(time * 0.04) * 0.4;
            case OWL, SWAN -> Math.sin(time * 0.1) * 0.05;
            default -> 0;
        };
        pose.pushPose();
        pose.translate(0, lift, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(scale, scale, scale);
        Map<Part, Matrix4f> turns = turns(kind, model, walked, pace, time);
        model.draw(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(model.texture())), turns);

        double angle = Math.toRadians(180 - yaw);
        Vec3 d = eye.subtract(0, lift, 0);
        Vec3 local = new Vec3(d.x * Math.cos(angle) - d.z * Math.sin(angle), d.y, d.x * Math.sin(angle) + d.z * Math.cos(angle)).scale(1 / scale);
        VertexConsumer glow = buffers.getBuffer(Draw.GLOW);
        for (int[] link : model.links()) {
            Vec3 a = model.star(link[0], turns);
            Vec3 b = model.star(link[1], turns);
            Draw.ribbon(pose.last(), glow, a, b, local, 1.1, 1.1, model.rgb(), 0.75f, 0.75f);
            Draw.ribbon(pose.last(), glow, a, b, local, 0.28, 0.28, Draw.WHITE, 0.8f, 0.8f);
        }
        Quaternionf camera = Axis.YP.rotationDegrees(yaw - 180).mul(entityRenderDispatcher.cameraOrientation(), new Quaternionf());
        for (int i = 0; i < model.stars().size(); i++) {
            Vec3 at = model.star(i, turns);
            float size = model.stars().get(i).size() * (1 + 0.12f * (float) Math.sin(time * 0.13 + i * 2));
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            Draw.halo(pose, glow, camera, size * 2.6f, model.rgb(), 0.95f);
            pose.popPose();
        }
        VertexConsumer solid = buffers.getBuffer(Draw.SOLID);
        for (int i = 0; i < model.stars().size(); i++) {
            Vec3 at = model.star(i, turns);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            SkyRenderer.star(pose, solid, model.stars().get(i).size() * 0.62f, model.rgb(), time + i * 30);
            pose.popPose();
        }
        if (!beast.cargo().isEmpty()) {
            carry(beast, pose, buffers, time);
        }
        pose.popPose();
    }

    /** Die Ladung schwebt über dem Rücken, die Eule und der Schwan halten sie in den Füßen. */
    private void carry(StarBeast beast, PoseStack pose, MultiBufferSource buffers, float time) {
        pose.pushPose();
        boolean flies = beast.kind() == BeastKind.OWL || beast.kind() == BeastKind.SWAN;
        pose.translate(0, flies ? -3.5 : 17 + Math.sin(time * 0.12) * 0.6, flies ? 0 : 1.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 3));
        pose.scale(10, 10, 10);
        items.renderStatic(beast.cargo(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, beast.level(), beast.getId());
        pose.popPose();
    }

    private static Map<Part, Matrix4f> turns(BeastKind kind, BeastModel model, float walked, float pace, float time) {
        float step = kind == BeastKind.HARE ? walked / HOP * Mth.TWO_PI : walked * 4.2f;
        float swing = Mth.sin(step) * 0.75f * pace;
        boolean whale = kind == BeastKind.WHALE;
        // Im Sitzen bleiben die Flügel fast still, in der Luft schlagen sie kräftig.
        float flap = whale ? 0.22f * Mth.sin(time * 0.05f) : 0.12f * Mth.sin(time * 0.08f) + 0.7f * pace * Mth.sin(time * 0.55f);
        float rest = switch (kind) {
            case OWL -> 0.62f * (1 - 0.7f * pace);
            case SWAN -> 0.5f * (1 - 0.8f * pace);
            default -> 0;
        };
        Map<Part, Matrix4f> turns = new EnumMap<>(Part.class);
        for (Part part : Part.values()) {
            Vector3f pivot = model.pivot(part);
            Matrix4f turn = new Matrix4f().translate(pivot);
            switch (part) {
                case BODY -> { }
                case HEAD -> turn.rotateX(0.05f * Mth.sin(time * 0.07f) + 0.06f * pace * Mth.sin(step * 2)).rotateY(0.16f * (1 - pace) * Mth.sin(time * 0.031f));
                case LEG_A -> turn.rotateX(swing);
                case LEG_B -> turn.rotateX(kind == BeastKind.HARE ? -swing * 0.8f : -swing);
                case TAIL -> {
                    if (whale) {
                        turn.rotateX(0.16f * Mth.sin(time * 0.07f));
                    } else {
                        turn.rotateY((kind == BeastKind.SWAN ? 0.1f : 0.3f) * Mth.sin(time * 0.11f + walked));
                    }
                }
                case WING_LEFT -> turn.rotateZ(-rest - flap);
                case WING_RIGHT -> turn.rotateZ(rest + flap);
            }
            turns.put(part, turn.translate(-pivot.x, -pivot.y, -pivot.z));
        }
        return turns;
    }

    private void comet(StarBeast beast, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time) {
        int rgb = BeastModel.of(beast.kind()).rgb();
        VertexConsumer glow = buffers.getBuffer(Draw.GLOW);
        Vec3 tail = new Vec3(beast.xOld - beast.getX(), beast.yOld - beast.getY(), beast.zOld - beast.getZ());
        if (tail.lengthSqr() > 1e-4) {
            Draw.ribbon(pose.last(), glow, Vec3.ZERO, tail.normalize().scale(7), eye, 0.5, 0.05, rgb, 0.9f, 0);
            Draw.ribbon(pose.last(), glow, Vec3.ZERO, tail.normalize().scale(4), eye, 0.15, 0.02, Draw.WHITE, 0.9f, 0);
        }
        Draw.halo(pose, glow, entityRenderDispatcher.cameraOrientation(), 1.5f, rgb, 1);
        pose.pushPose();
        SkyRenderer.star(pose, buffers.getBuffer(Draw.SOLID), 0.4f, rgb, time * 6);
        pose.popPose();
    }

    /** Das Sternbild steht immer aufrecht und zeigt zum Betrachter. */
    private void figure(BeastKind kind, PoseStack pose, MultiBufferSource buffers, Vec3 eye, float time) {
        BeastFigure figure = BeastFigure.of(kind);
        int rgb = BeastModel.of(kind).rgb();
        Vector3f right = entityRenderDispatcher.cameraOrientation().transform(new Vector3f(FIGURE_SIZE, 0, 0));
        Vector3f up = entityRenderDispatcher.cameraOrientation().transform(new Vector3f(0, FIGURE_SIZE, 0));
        Vec3[] points = new Vec3[figure.count()];
        for (int i = 0; i < points.length; i++) {
            double x = figure.x(i);
            double y = figure.y(i);
            points[i] = new Vec3(right.x * x + up.x * y, right.y * x + up.y * y, right.z * x + up.z * y);
        }
        VertexConsumer glow = buffers.getBuffer(Draw.GLOW);
        for (int i = 0; i < figure.links().length; i += 2) {
            Vec3 a = points[figure.links()[i]];
            Vec3 b = points[figure.links()[i + 1]];
            Draw.ribbon(pose.last(), glow, a, b, eye, 0.22, 0.22, rgb, 0.4f, 0.4f);
            Draw.ribbon(pose.last(), glow, a, b, eye, 0.06, 0.06, Draw.WHITE, 0.6f, 0.6f);
        }
        for (int i = 0; i < points.length; i++) {
            pose.pushPose();
            pose.translate(points[i].x, points[i].y, points[i].z);
            Draw.halo(pose, glow, entityRenderDispatcher.cameraOrientation(), 0.75f + 0.12f * (float) Math.sin(time * 0.07 + i * 1.9), rgb, 0.95f);
            pose.popPose();
        }
        VertexConsumer solid = buffers.getBuffer(Draw.SOLID);
        for (int i = 0; i < points.length; i++) {
            pose.pushPose();
            pose.translate(points[i].x, points[i].y, points[i].z);
            SkyRenderer.star(pose, solid, 0.2f, rgb, time + i * 40);
            pose.popPose();
        }
    }
}
