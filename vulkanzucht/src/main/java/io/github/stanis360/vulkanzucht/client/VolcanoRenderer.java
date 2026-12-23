package io.github.stanis360.vulkanzucht.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.stanis360.vulkanzucht.VolcanoConfig;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.net.EruptionPayload.Bomb;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Zeichnet Berg, Rauch, Lavafontäne und Bomben. */
final class VolcanoRenderer implements BlockEntityRenderer<CoreBlockEntity> {
    private static final int VIEW_DISTANCE = 256;
    private static final int[] EMBERS = {0xFFFBE0, 0xFFE27A, 0xFFB036, 0xFF7A1E, 0xE0400F};
    private static final String[] BOULDERS = {"blackstone", "smooth_basalt", "basalt_side", "tuff"};
    private static final float DAY = 24000;
    private static final int TRAIL = 24;
    /** So weit können Bomben über der Insel zu sehen sein. */
    private static final double RANGE_WITH_ARC = 40;

    @Override
    public void render(CoreBlockEntity core, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = core.getLevel();
        if (level == null || !VolcanoConfig.SHOW_VOLCANO.get()) {
            return;
        }
        VolcanoView view = VolcanoView.of(core);
        VolcanoMesh mesh = view.mesh();
        Vec3 base = view.base(partialTick);
        float scale = view.scale(partialTick);
        float activity = view.activity(partialTick);
        // Nach einem Tag springt die Zeit für Kommazahlen sonst sichtbar.
        float time = level.getGameTime() % (long) DAY + partialTick;
        int sky = level.dimensionType().hasSkyLight() ? 15 : 4;
        Sprites.keepLavaMoving();

        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atLowerCornerOf(core.getBlockPos())).subtract(base);
        VertexConsumer solid = buffers.getBuffer(RenderType.solid());
        pose.pushPose();
        pose.translate(base.x, base.y, base.z);
        pose.scale(scale, scale, scale);
        mesh.draw(pose.last(), solid, new Vector3f((float) eye.x, (float) eye.y, (float) eye.z).div(scale), sky, (int) (Math.max(0, activity - 0.3f) * 8));
        pose.popPose();

        chain(core, view, base, pose.last(), solid, time, sky);
        Vec3 crater = view.crater(partialTick);
        if (VolcanoConfig.SHOW_SMOKE.get()) {
            plume(view, core.headroom(), crater, pose.last(), solid, time, sky, activity);
        }
        CoreBlockEntity.Eruption eruption = core.eruption();
        float age = eruption == null ? -1 : level.getGameTime() - eruption.start() + partialTick;
        boolean erupting = age >= 0 && age < VolcanoView.ERUPTION_TICKS;
        if (activity > 0.42f) {
            fountain(view, core.headroom(), crater, pose.last(), solid, time, activity);
        }
        if (erupting) {
            bombs(core, crater, eruption, age, pose.last(), solid, sky);
            shockwave(mesh, base, crater, pose.last(), solid, age, sky, eruption.collapse());
        }
        if (!view.cold()) {
            glow(mesh, crater, pose.last(), buffers.getBuffer(RenderType.lightning()), activity, scale, time);
        }
    }

    // ---------------------------------------------------------------- Verbindung zur Insel

    /** Schwebende Brocken führen von der Insel zum Berg. Ein Glühen läuft auf ihnen zum Kern, solange Druck da ist. */
    private static void chain(CoreBlockEntity core, VolcanoView view, Vec3 base, PoseStack.Pose pose, VertexConsumer out, float time, int sky) {
        Direction side = core.site().side;
        if (side == null) {
            return;
        }
        double edge = Math.max(0, core.gap() - 5);
        Vec3 from = new Vec3(0.5 + side.getStepX() * edge, -5, 0.5 + side.getStepZ() * edge);
        Vec3 to = base.add(-side.getStepX() * view.mesh().foot * 0.93, 0, -side.getStepZ() * view.mesh().foot * 0.93);
        double length = from.distanceTo(to);
        int count = (int) (length / 1.7);
        for (int i = 0; i <= count; i++) {
            double f = i / (double) Math.max(1, count);
            double sag = Math.sin(f * Math.PI) * -length * 0.16;
            Vec3 at = from.lerp(to, f).add(side.getStepZ() * (rand(i, 1) - 0.5) * 1.6, sag + Math.sin(time * 0.04 + i * 1.3) * 0.12, side.getStepX() * (rand(i, 1) - 0.5) * 1.6);
            double half = 0.28 + 0.42 * rand(i, 2);
            float wave = view.cold() ? 0 : Math.max(0, 1 - Math.abs(Mth.frac((float) f + time / 70) - 0.5f) * 7);
            Voxels.cube(pose, out, Sprites.get(BOULDERS[i % BOULDERS.length]), at.x, at.y, at.z, half, 0xFFFFFF, LightTexture.pack((int) (wave * 13), sky), true);
            if (i % 2 == 0 && !view.cold()) {
                Voxels.cube(pose, out, Sprites.get("magma"), at.x + 0.25, at.y - half * 0.7, at.z - 0.2, half * 0.55, 0xFFFFFF, LightTexture.FULL_BRIGHT, false);
            }
        }
    }

    // ---------------------------------------------------------------- Rauch

    private static void plume(VolcanoView view, int headroom, Vec3 crater, PoseStack.Pose pose, VertexConsumer out, float time, int sky, float activity) {
        TextureAtlasSprite ash = Sprites.get("white_concrete_powder");
        double width = view.mesh().crater;
        double height = view.plumeHeight() * (0.45 + 1.15 * activity);
        int count = (int) ((70 + view.layersShown() * 9) * (0.4 + activity * 1.5));
        float cap = Mth.clamp((activity - 0.55f) * 2.2f, 0, 1);
        int dark = view.cold() ? 0xB9B4B2 : Voxels.mix(0x8A8280, 0x3E3734, cap);
        for (int i = 0; i < count; i++) {
            float speed = 0.0032f + 0.0014f * rand(i, 1);
            float f = Mth.frac(time * speed + rand(i, 2));
            double angle = rand(i, 3) * Math.PI * 2 + time * 0.006 * (rand(i, 4) - 0.3);
            // Beim Ausbruch breitet sich die Säule oben zu einem Pilz aus.
            double spread = width * (0.3 + 1.1 * f) + cap * Math.pow(Math.max(0, f - 0.55) / 0.45, 0.7) * height * 0.34;
            double r = spread * Math.sqrt(rand(i, 5));
            double drift = (1 - cap * 0.7) * f * f * height * 0.22;
            double y = f * height * (1 - cap * 0.12 * r / Math.max(1, spread));
            if (y > headroom) {
                // Unter der Insel staut sich der Rauch und rollt nach außen weg.
                r += (y - headroom) * 0.55;
                y = headroom - rand(i, 8) * 2.5;
                drift = 0;
            }
            double grow = Math.min(1, f * 6) * Math.min(1, (1 - f) * 3.2);
            double half = (0.22 + width * 0.11 * (0.5 + f) + cap * f * 0.9) * (0.5 + 0.8 * rand(i, 6)) * grow;
            // Unten leuchtet die Lava den Rauch an.
            float hot = view.cold() ? 0 : (float) Math.max(0, 1 - f * 5) * (0.35f + 0.65f * activity);
            int color = Voxels.mix(Voxels.mix(dark, 0xC9C3C0, f * (1 - cap * 0.55f)), 0xFF8A3A, hot);
            Voxels.cube(pose, out, ash, crater.x + Math.cos(angle) * r + drift, crater.y + 0.5 + y, crater.z + Math.sin(angle) * r + drift * 0.4, half, color,
                    LightTexture.pack((int) (15 * hot), sky), true);
        }
    }

    // ---------------------------------------------------------------- Ausbruch

    private static void fountain(VolcanoView view, int headroom, Vec3 crater, PoseStack.Pose pose, VertexConsumer out, float time, float activity) {
        TextureAtlasSprite white = Sprites.get("snow");
        float force = Mth.clamp((activity - 0.42f) / 0.5f, 0, 1);
        double width = view.mesh().crater;
        int count = (int) ((90 + view.layersShown() * 12) * (0.25 + 0.75 * force));
        double lift = (0.7 + view.layersShown() * 0.035) * (0.45 + 0.75 * force);
        double gravity = 0.045;
        lift = Math.min(lift, Math.sqrt(2 * gravity * headroom) / 1.2);
        for (int i = 0; i < count; i++) {
            double speed = lift * (0.65 + 0.5 * rand(i, 1));
            float life = (float) (2.25 * speed / gravity);
            float shifted = time / life + rand(i, 2);
            float t = Mth.frac(shifted) * life;
            int turn = (int) shifted;
            double angle = rand(i + turn * 57, 3) * Math.PI * 2;
            // Die meiste Lava bleibt nah an der Mitte, einzelne Fetzen fliegen weit.
            double outward = (0.02 + 0.2 * Math.pow(rand(i + turn * 57, 4), 2)) * (0.6 + width * 0.18);
            double r = width * 0.35 * rand(i, 5) + outward * t;
            double y = speed * t - gravity * t * t / 2;
            float f = t / life;
            int color = EMBERS[Math.min(EMBERS.length - 1, (int) (f * EMBERS.length + rand(i, 6) * 0.8))];
            Voxels.cube(pose, out, white, crater.x + Math.cos(angle) * r, crater.y + y, crater.z + Math.sin(angle) * r,
                    (0.18 + 0.3 * rand(i, 7)) * (1 + width * 0.22) * (1 - f * 0.65), color, LightTexture.FULL_BRIGHT, false);
        }
    }

    private static void bombs(CoreBlockEntity core, Vec3 crater, CoreBlockEntity.Eruption eruption, float age, PoseStack.Pose pose, VertexConsumer out, int sky) {
        TextureAtlasSprite magma = Sprites.get("magma");
        TextureAtlasSprite white = Sprites.get("snow");
        TextureAtlasSprite ash = Sprites.get("white_concrete_powder");
        List<Bomb> bombs = eruption.bombs();
        for (int i = 0; i < bombs.size(); i++) {
            Bomb bomb = bombs.get(i);
            float t = age - bomb.launch();
            // Der Schweif darf noch kurz nachglühen, wenn die Bombe schon liegt.
            if (t < 0 || t > bomb.flight() + 10) {
                continue;
            }
            double size = 0.42 + 0.3 * rand(i, 21);
            double big = 1 + core.layers().size() * 0.045;
            for (int k = TRAIL; k >= 0; k--) {
                float at = (t - k * 0.42f) / bomb.flight();
                if (at < 0 || at > 1) {
                    continue;
                }
                Vec3 p = path(core, crater, bomb.target(), i, at);
                // Große Berge werfen große Brocken. Zum Kelch hin schrumpfen sie, bis sie hineinpassen.
                double here = size * Mth.lerp(at, big, 0.55);
                if (k == 0) {
                    Voxels.cube(pose, out, magma, p.x, p.y, p.z, here, 0xFFFFFF, LightTexture.FULL_BRIGHT, false);
                } else {
                    float f = k / (float) TRAIL;
                    double jitter = f * 0.35;
                    boolean smoke = f > 0.6f;
                    Voxels.cube(pose, out, smoke ? ash : white, p.x + (rand(i * 17 + k, 22) - 0.5) * jitter, p.y + (rand(i * 17 + k, 23) - 0.5) * jitter,
                            p.z + (rand(i * 17 + k, 24) - 0.5) * jitter, here * (smoke ? 0.75 - f * 0.45 : 0.85 - f * 0.65),
                            smoke ? 0x5A504C : EMBERS[Math.min(4, (int) (f * 8))], smoke ? LightTexture.pack(6, sky) : LightTexture.FULL_BRIGHT, smoke);
                }
            }
        }
    }

    /** Bogen vom Krater zum Ziel, immer hoch über der Insel. Steht der Berg darunter, fliegt die Bombe außen herum. */
    private static Vec3 path(CoreBlockEntity core, Vec3 crater, BlockPos target, int index, double t) {
        BlockPos origin = core.getBlockPos();
        Vec3 end = new Vec3(target.getX() - origin.getX() + 0.5, target.getY() - origin.getY() + 0.6, target.getZ() - origin.getZ() + 0.5);
        Vec3 first;
        Vec3 second;
        if (core.site().side == null) {
            double angle = rand(index, 25) * Math.PI * 2;
            Vec3 outward = new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(46);
            first = crater.add(outward);
            second = end.add(outward.scale(0.9)).add(0, 44, 0);
        } else {
            double rise = 26 + 14 * rand(index, 26);
            first = crater.lerp(end, 0.15).add(0, rise, 0);
            second = end.lerp(crater, 0.2).add(0, rise, 0);
        }
        double s = 1 - t;
        return crater.scale(s * s * s).add(first.scale(3 * s * s * t)).add(second.scale(3 * s * t * t)).add(end.scale(t * t * t));
    }

    /** Eine Ringwelle aus Staub läuft vom Krater weg, beim Einsturz auch eine vom Fuß. */
    private static void shockwave(VolcanoMesh mesh, Vec3 base, Vec3 crater, PoseStack.Pose pose, VertexConsumer out, float age, int sky, boolean collapse) {
        if (age < 36) {
            ring(pose, out, crater.add(0, 1.5, 0), mesh.crater + age * 1.1, age / 36, 0.7, sky);
        }
        if (collapse && age > 12 && age < 100) {
            ring(pose, out, base.add(0, 2, 0), mesh.foot + (age - 12) * 0.5, (age - 12) / 88, 2.2, sky);
            ring(pose, out, base.add(0, 4.5, 0), mesh.foot * 0.8 + (age - 12) * 0.35, (age - 12) / 88, 2.6, sky);
        }
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer out, Vec3 center, double radius, float f, double size, int sky) {
        TextureAtlasSprite ash = Sprites.get("white_concrete_powder");
        int count = 72;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            double r = radius * (0.94 + 0.12 * rand(i, 31));
            Voxels.cube(pose, out, ash, center.x + Math.cos(angle) * r, center.y + rand(i, 32) * size * 1.4, center.z + Math.sin(angle) * r,
                    size * (0.5 + 0.6 * rand(i, 33)) * (1 - f), Voxels.mix(0xE8B48A, 0x9A918C, f), LightTexture.pack((int) (10 * (1 - f)), sky), true);
        }
    }

    // ---------------------------------------------------------------- Glut

    /** Lichtkegel über dem Krater, wird mit dem Druck kräftiger. */
    private static void glow(VolcanoMesh mesh, Vec3 crater, PoseStack.Pose pose, VertexConsumer out, float activity, float scale, float time) {
        float flicker = 0.9f + 0.1f * Mth.sin(time * 0.35f) * Mth.sin(time * 0.13f);
        float strength = Mth.clamp((activity - 0.05f) * 1.1f, 0, 1) * flicker;
        double inner = mesh.crater * scale;
        int segments = 20;
        for (int shell = 0; shell < 3; shell++) {
            double low = inner * (1 - shell * 0.24);
            double high = low * (1.2 + 0.4 * activity);
            double top = crater.y + (4 + mesh.crater * 1.8) * (0.5 + 1.2 * activity) * (1 - shell * 0.2);
            int alpha = (int) (34 * strength) + 4;
            for (int i = 0; i < segments; i++) {
                double a = Math.PI * 2 * i / segments;
                double b = Math.PI * 2 * (i + 1) / segments;
                vertex(pose, out, crater.x + Math.cos(a) * low, crater.y, crater.z + Math.sin(a) * low, alpha << 24 | 0xFF6A1C);
                vertex(pose, out, crater.x + Math.cos(b) * low, crater.y, crater.z + Math.sin(b) * low, alpha << 24 | 0xFF6A1C);
                vertex(pose, out, crater.x + Math.cos(b) * high, top, crater.z + Math.sin(b) * high, 0xFF3A08);
                vertex(pose, out, crater.x + Math.cos(a) * high, top, crater.z + Math.sin(a) * high, 0xFF3A08);
            }
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, double x, double y, double z, int argb) {
        out.addVertex(pose, (float) x, (float) y, (float) z).setColor(argb);
    }

    private static float rand(int i, int salt) {
        int h = i * 374761393 + salt * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65536f;
    }

    // ---------------------------------------------------------------- Sichtbarkeit

    @Override
    public boolean shouldRenderOffScreen(CoreBlockEntity core) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(CoreBlockEntity core) {
        VolcanoView view = VolcanoView.of(core);
        BlockPos pos = core.getBlockPos();
        Vec3 center = view.base(1).add(pos.getX(), pos.getY(), pos.getZ());
        double reach = view.mesh().size * 1.6 + 10;
        AABB mountain = new AABB(center, center).inflate(reach, reach, reach).expandTowards(0, view.plumeHeight() * 1.6, 0);
        return mountain.minmax(new AABB(pos).inflate(RANGE_WITH_ARC));
    }
}
