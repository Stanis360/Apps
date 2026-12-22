package io.github.stanis360.miniplanet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.miniplanet.MiniPlanet;
import io.github.stanis360.miniplanet.PlanetConfig;
import io.github.stanis360.miniplanet.block.AnchorBlockEntity;
import io.github.stanis360.miniplanet.block.ShellBlockEntity;
import io.github.stanis360.miniplanet.logic.OrbitMath;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Zeichnet die klappbaren Platten rund um den Planeten. */
final class ShellRenderer implements BlockEntityRenderer<ShellBlockEntity> {
    private static final List<ResourceLocation> OUTSIDE = Stream.of("copper", "gold", "diamond", "star")
            .map(n -> MiniPlanet.id("textures/entity/plate_" + n + ".png")).toList();
    private static final ResourceLocation INSIDE = MiniPlanet.id("textures/entity/plate_inside.png");
    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
    private static final float GAP = 2.4f;

    @Override
    public void render(ShellBlockEntity shell, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockPos anchorPos = shell.anchorPos();
        if (anchorPos == null || shell.getLevel() == null || shell.plates() == 0
                || shell.status() == ShellBlockEntity.Status.OCCUPIED
                || !(shell.getLevel().getBlockEntity(anchorPos) instanceof AnchorBlockEntity anchor)) {
            return;
        }
        BlockPos offset = anchorPos.above(PlanetConfig.PLANET_HEIGHT.get()).subtract(shell.getBlockPos());
        float radius = anchor.radius() + GAP;
        // Etwas größer als der Platz pro Platte, damit sich die Ränder wie Schuppen überlappen.
        float half = (float) Math.sqrt(4 * Math.PI * radius * radius / OrbitMath.SHELL_PLATES) * 0.55f;
        float open = (100 - shell.closed()) / 100f * 80;
        int glow = shell.status() == ShellBlockEntity.Status.OVERHEATED ? 0xFFFF7050 : 0xFFFFFFFF;
        int plateLight = shell.temperature() > 50 ? LightTexture.FULL_BRIGHT : LightTexture.pack(8, 15);

        pose.pushPose();
        pose.translate(offset.getX() + 0.5, offset.getY() + 0.5, offset.getZ() + 0.5);
        int[] counts = shell.plateCounts();
        int index = 0;
        for (int sort = 0; sort < counts.length; sort++) {
            for (int n = 0; n < counts[sort] && index < OrbitMath.SHELL_PLATES; n++, index++) {
                drawPlate(pose, buffers, index, sort, radius, half, open, glow, plateLight);
            }
        }
        pose.popPose();
    }

    /** Von unten nach oben auf einer Spirale verteilt, so liegen alle Platten gleich dicht. */
    private static void drawPlate(PoseStack pose, MultiBufferSource buffers, int index, int sort, float radius, float half,
                                  float open, int color, int light) {
        double y = -1 + 2 * (index + 0.5) / OrbitMath.SHELL_PLATES;
        double ring = Math.sqrt(1 - y * y);
        double angle = index * GOLDEN_ANGLE;
        Vector3f normal = new Vector3f((float) (Math.cos(angle) * ring), (float) y, (float) (Math.sin(angle) * ring));
        // Erst um die Hochachse drehen, dann kippen: so stehen alle Kanten sauber waagerecht.
        Quaternionf facing = new Quaternionf().rotateY((float) Math.atan2(normal.x, normal.z)).rotateX((float) -Math.asin(y));
        pose.pushPose();
        pose.translate(normal.x * radius, normal.y * radius, normal.z * radius);
        pose.mulPose(facing);
        // Klappt an der oberen Kante nach außen auf.
        pose.translate(0, half, 0);
        pose.mulPose(new Quaternionf().rotateX((float) Math.toRadians(-open)));
        pose.translate(0, -half, 0);
        quad(buffers.getBuffer(RenderType.entityCutout(OUTSIDE.get(sort))), pose.last(), half, 0.06f, 1, color, light);
        quad(buffers.getBuffer(RenderType.entityCutout(INSIDE)), pose.last(), half, -0.06f, -1, color, light);
        pose.popPose();
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float h, float z, int side, int color, int light) {
        float[][] corners = {{-h, -h, 0, 1}, {h, -h, 1, 1}, {h, h, 1, 0}, {-h, h, 0, 0}};
        for (int i = 0; i < 4; i++) {
            float[] c = corners[side > 0 ? i : 3 - i];
            out.addVertex(pose, c[0], c[1], z).setColor(color).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(pose, 0, 0, side);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ShellBlockEntity shell) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return Beam.VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(ShellBlockEntity shell) {
        BlockPos anchor = shell.anchorPos();
        return anchor == null ? new AABB(shell.getBlockPos())
                : new AABB(anchor.above(PlanetConfig.PLANET_HEIGHT.get())).inflate(14);
    }
}
