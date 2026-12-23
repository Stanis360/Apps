package io.github.stanis360.inselfang.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.stanis360.inselfang.FangConfig;
import io.github.stanis360.inselfang.Inselfang;
import io.github.stanis360.inselfang.block.Candidate;
import io.github.stanis360.inselfang.block.Haul;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.island.IslandTemplate;
import io.github.stanis360.inselfang.logic.ChainPath;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Zeichnet Trommel, Ketten, treibende Inseln und die Insel am Haken. */
final class WinchRenderer implements BlockEntityRenderer<WinchBlockEntity> {
    private static final RenderType METAL = RenderType.entityCutout(Inselfang.id("textures/entity/winch.png"));
    private static final int VIEW_DISTANCE = 256;
    /** Kacheln im Bild, 4 x 4 Stück. */
    private static final int LINK = 0;
    private static final int BRASS = 1;
    private static final int COIL = 2;
    private static final int TIP = 3;
    private static final float LINK_SPACING = 0.44f;

    @Override
    public void render(WinchBlockEntity winch, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = winch.getLevel();
        if (level == null) {
            return;
        }
        BlockPos home = winch.getBlockPos();
        double time = level.getGameTime() + partialTick;
        int bright = LevelRenderer.getLightColor(level, home.above());
        VertexConsumer metal = buffers.getBuffer(METAL);
        drum(winch, partialTick, pose, metal, bright);

        Haul haul = winch.shownHaul();
        Vec3 start = winch.chainStart();
        Direction front = winch.facing().getOpposite();
        BlockPos anchor = winch.anchorPos();
        int open = LightTexture.pack(LightTexture.block(bright), 15);
        if (anchor != null && winch.phase() != WinchBlockEntity.Phase.REMOVING) {
            chain(pose, metal, home, start, WinchBlockEntity.chainEnd(anchor), 0, open);
        }
        if (haul != null) {
            IslandMesh mesh = IslandMesh.get(haul.island, front);
            Vec3 center = haul.position(winch.shownProgress(partialTick));
            if (winch.haul() == null || haul.shooting()) {
                center = winch.haul() == null ? Vec3.atCenterOf(haul.target) : haul.from;
            }
            BlockPos hook = mesh == null ? BlockPos.ZERO : mesh.template.anchor;
            Vec3 end = center.add(hook.getX(), hook.getY() + 0.22, hook.getZ());
            if (haul.shooting() && winch.haul() != null) {
                double flown = Math.min(1, (haul.age + partialTick) / FangMath.SHOOT_TICKS);
                end = start.lerp(end, flown).add(0, Math.sin(flown * Math.PI) * 3, 0);
            }
            if (winch.haul() != null || anchor == null) {
                chain(pose, metal, home, start, end, haul.shooting() ? 0.7 : 0.55, open);
                tip(pose, metal, home, start, end, open);
            }
            if (mesh != null) {
                pose.pushPose();
                pose.translate(center.x - home.getX(), center.y - home.getY(), center.z - home.getZ());
                mesh.draw(pose, false);
                pose.popPose();
            }
        }
        if (FangConfig.SHOW_SKY.get() && Minecraft.getInstance().player != null && SkyAim.winches(Minecraft.getInstance().player).contains(winch)) {
            sky(winch, pose, buffers, partialTick, time, front);
        }
        if (winch.showBerth() && winch.docked() == null) {
            berth(winch, pose, buffers);
        }
    }

    private static void sky(WinchBlockEntity winch, PoseStack pose, MultiBufferSource buffers, float partialTick, double time, Direction front) {
        BlockPos home = winch.getBlockPos();
        SkyAim.Target aimed = SkyAim.find(partialTick);
        for (Candidate candidate : winch.candidates()) {
            IslandMesh mesh = IslandMesh.get(candidate.island(), front);
            float scale = candidate.scale(time);
            if (mesh == null || scale < 0.02f) {
                continue;
            }
            boolean target = aimed != null && aimed.candidate() == candidate;
            if (target) {
                scale *= 1.04f + 0.02f * (float) Math.sin(time * 0.3);
            }
            Vec3 pos = candidate.position(home, winch.facing(), time);
            pose.pushPose();
            pose.translate(pos.x - home.getX(), pos.y - home.getY(), pos.z - home.getZ());
            pose.scale(scale, scale, scale);
            pose.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(time * 0.011 + candidate.id()) * 2));
            mesh.draw(pose, false);
            if (candidate.island().rarity().ordinal() >= Rarity.EPIC.ordinal()) {
                pose.translate(-0.5, 0, -0.5);
                BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partialTick, 1, (long) time, 0, 60,
                        0xFF000000 | candidate.island().rarity().color, 0.35f, 0.7f);
            }
            pose.popPose();
        }
    }

    /** Umriss des Liegeplatzes für die größte Insel, die diese Winde halten kann. */
    private static void berth(WinchBlockEntity winch, PoseStack pose, MultiBufferSource buffers) {
        BlockPos center = winch.berth().subtract(winch.getBlockPos());
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (int size = 1; size <= winch.tier(); size++) {
            int r = FangMath.radius(size);
            boolean largest = size == winch.tier();
            if (size == 1 || largest) {
                LevelRenderer.renderLineBox(pose, lines, new AABB(center).inflate(r, 0, r).expandTowards(0, r * 0.6, 0).expandTowards(0, -r * 0.7, 0),
                        largest ? 0.35f : 1, largest ? 0.85f : 0.85f, largest ? 1 : 0.5f, 1);
            }
        }
    }

    // ---------------------------------------------------------------- Metallteile

    private static void drum(WinchBlockEntity winch, float partialTick, PoseStack pose, VertexConsumer out, int light) {
        pose.pushPose();
        pose.translate(0.5, 17.5 / 16, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - winch.facing().toYRot()));
        pose.mulPose(Axis.XP.rotationDegrees((float) winch.drumAngle(partialTick) % 360));
        // Achteckige Trommel aus zwei verdrehten Kästen
        for (int i = 0; i < 2; i++) {
            box(pose.last(), out, COIL, 0.25f, 0.27f, 0.27f, light);
            box(pose.last(), out, BRASS, 0.06f, 0.36f, 0.36f, -0.27f, light);
            box(pose.last(), out, BRASS, 0.06f, 0.36f, 0.36f, 0.27f, light);
            pose.mulPose(Axis.XP.rotationDegrees(45));
        }
        box(pose.last(), out, LINK, 0.42f, 0.07f, 0.07f, light);
        // Kurbel
        pose.translate(0.43, 0, 0);
        box(pose.last(), out, LINK, 0.03f, 0.05f, 0.24f, light);
        pose.translate(0.05, 0, 0.22);
        box(pose.last(), out, BRASS, 0.07f, 0.045f, 0.045f, light);
        pose.popPose();
    }

    private static void chain(PoseStack pose, VertexConsumer out, BlockPos home, Vec3 from, Vec3 to, double tension, int light) {
        double length = from.distanceTo(to);
        double sag = ChainPath.sag(length, tension);
        int links = Math.max(1, (int) (length / LINK_SPACING));
        Vec3 last = from;
        for (int i = 1; i <= links; i++) {
            Vec3 next = ChainPath.point(from, to, i / (double) links, sag);
            Vec3 mid = last.lerp(next, 0.5);
            Vec3 dir = next.subtract(last);
            pose.pushPose();
            pose.translate(mid.x - home.getX(), mid.y - home.getY(), mid.z - home.getZ());
            aim(pose, dir);
            pose.mulPose(Axis.ZP.rotationDegrees(i % 2 * 90 + 45));
            float half = (float) dir.length() / 2 + 0.075f;
            PoseStack.Pose p = pose.last();
            box(p, out, LINK, 0.035f, 0.035f, half, -0.1f, 0, 0, light);
            box(p, out, LINK, 0.035f, 0.035f, half, 0.1f, 0, 0, light);
            box(p, out, LINK, 0.1f, 0.035f, 0.035f, 0, 0, half - 0.035f, light);
            box(p, out, LINK, 0.1f, 0.035f, 0.035f, 0, 0, -half + 0.035f, light);
            pose.popPose();
            last = next;
        }
    }

    /** Harpunenspitze am Ende der Kette. */
    private static void tip(PoseStack pose, VertexConsumer out, BlockPos home, Vec3 from, Vec3 to, int light) {
        pose.pushPose();
        pose.translate(to.x - home.getX(), to.y - home.getY(), to.z - home.getZ());
        aim(pose, to.subtract(from));
        PoseStack.Pose p = pose.last();
        box(p, out, TIP, 0.07f, 0.07f, 0.55f, 0, 0, 0.1f, light);
        box(p, out, BRASS, 0.12f, 0.12f, 0.12f, 0, 0, -0.35f, light);
        for (int i = 0; i < 4; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(i * 90));
            pose.translate(0, 0.16, 0.38);
            pose.mulPose(Axis.XP.rotationDegrees(35));
            box(pose.last(), out, TIP, 0.05f, 0.05f, 0.3f, light);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Dreht z in Richtung des Vektors. */
    private static void aim(PoseStack pose, Vec3 dir) {
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(dir.x, dir.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(dir.y, Math.hypot(dir.x, dir.z))));
    }

    private static void box(PoseStack.Pose pose, VertexConsumer out, int tile, float hx, float hy, float hz, int light) {
        box(pose, out, tile, hx, hy, hz, 0, 0, 0, light);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer out, int tile, float hx, float hy, float hz, float x, int light) {
        box(pose, out, tile, hx, hy, hz, x, 0, 0, light);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer out, int tile, float hx, float hy, float hz, float x, float y, float z, int light) {
        float x0 = x - hx;
        float x1 = x + hx;
        float y0 = y - hy;
        float y1 = y + hy;
        float z0 = z - hz;
        float z1 = z + hz;
        face(pose, out, tile, light, hx, hy, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(pose, out, tile, light, hx, hy, 0, 0, -1, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(pose, out, tile, light, hz, hy, 1, 0, 0, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
        face(pose, out, tile, light, hz, hy, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(pose, out, tile, light, hx, hz, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(pose, out, tile, light, hx, hz, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
    }

    private static void face(PoseStack.Pose pose, VertexConsumer out, int tile, int light, float halfU, float halfV, float nx, float ny, float nz, float... c) {
        // Ein Pixel im Bild ist so groß wie ein Pixel auf einem Block, höchstens eine ganze Kachel.
        float u0 = tile / 4f + 0.002f;
        float du = Math.min(1, halfU * 2) / 4 - 0.004f;
        float dv = Math.min(1, halfV * 2) / 4 - 0.004f;
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, c[i * 3], c[i * 3 + 1], c[i * 3 + 2]).setColor(-1).setUv(u0 + (i == 1 || i == 2 ? du : 0), 0.002f + (i < 2 ? dv : 0))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(WinchBlockEntity winch) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(WinchBlockEntity winch) {
        return AABB.INFINITE;
    }
}
