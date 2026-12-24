package io.github.stanis360.himmelsherz.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import io.github.stanis360.himmelsherz.data.Goal;
import io.github.stanis360.himmelsherz.logic.HeartMath;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Das wachsende Herz über dem Sockel, das Ritual und am Ende der Stern über der Insel. */
final class HeartRenderer implements BlockEntityRenderer<PedestalBlockEntity> {
    private static final float YOUNG_HEIGHT = 2.9f;
    private static final float RITUAL_HEIGHT = 14;
    static final float STAR_HEIGHT = 46;
    private static final float STAR_SIZE = 5;
    private static final int RISE_TICKS = 160;
    private static final int[] FALLBACK = {0x4FC9D8, 0x6FD08C, 0x7FA8FF, 0xC79BFF, 0xFFD23F, 0xFF7A3C};

    @Override
    public void render(PedestalBlockEntity pedestal, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (pedestal.getLevel() == null) {
            return;
        }
        long now = pedestal.getLevel().getGameTime();
        double time = now % 1_728_000 + partialTick;
        LateGlow.draw(pose, buffers, (at, out) -> scene(pedestal, at, out, now, time, partialTick));
    }

    private static void scene(PedestalBlockEntity pedestal, PoseStack pose, MultiBufferSource buffers, long now, double time, float partialTick) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        switch (pedestal.phase()) {
            case ALIGHT -> {
                float age = pedestal.ignitedAt() == Long.MIN_VALUE ? RISE_TICKS * 2 : Math.max(0, now - pedestal.ignitedAt() + partialTick);
                star(pedestal, pose, buffers, time, age);
            }
            case DARK -> { }
            default -> growing(pedestal, pose, buffers, time, partialTick);
        }
        pose.popPose();
    }

    static int[] rayColors(List<Goal.Active> goals) {
        int[] colors = FALLBACK.clone();
        int i = 0;
        for (Goal.Active goal : goals) {
            if (goal.goal().kind() == Goal.Kind.RAY && i < colors.length) {
                colors[i++] = goal.goal().color();
            }
        }
        return colors;
    }

    // ---------------------------------------------------------------- Vor der Zündung

    private static void growing(PedestalBlockEntity pedestal, PoseStack pose, MultiBufferSource buffers, double time, float partialTick) {
        double ritual = pedestal.ritual();
        boolean running = ritual >= 0;
        float rise = running ? Mth.sqrt((float) ritual) : 0;
        float total = (float) pedestal.totalProgress();
        float beat = beat(time, running ? HeartMath.beatTicks(ritual) : 50);
        float size = (0.2f + 0.45f * total + 1.5f * rise) * (1 + beat * (0.05f + 0.08f * rise));
        float height = Mth.lerp(rise, YOUNG_HEIGHT, RITUAL_HEIGHT);
        float heat = running && !pedestal.powered() ? 0.25f : 0.15f + 0.65f * total + 0.2f * rise;
        int[] colors = rayColors(pedestal.goals());

        if (!running && pedestal.pillars().size() > 0) {
            // Vor dem Ritual zeigt ein schwacher Strahl, welche Säulen zählen.
            pillarBeams(pedestal, pose, buffers, colors, height, time, 0.16f + 0.2f * total, partialTick);
        } else if (running) {
            pillarBeams(pedestal, pose, buffers, colors, height, time, pedestal.powered() ? 0.9f : 0.3f, partialTick);
        }

        pose.pushPose();
        pose.translate(0, height, 0);
        body(pose, buffers, size, heat, time);
        float shell = 0;
        int shells = 0;
        int rays = 0;
        int gems = 0;
        for (Goal.Active goal : pedestal.goals()) {
            float progress = (float) pedestal.progress(goal);
            switch (goal.goal().kind()) {
                case SHELL -> {
                    shell += progress;
                    shells++;
                }
                case RAY -> ray(pose, buffers, goal.goal().color(), progress, size, rays++, time);
                case GEM -> gem(pose, buffers, goal, progress, size, gems++, time, pedestal);
            }
        }
        if (shells > 0) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees((float) (-time * 0.3 % 360)));
            Crystal.shell(pose, buffers, size * 1.45f + 0.08f, shell / shells, 0, time, 1);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Zwei schnelle Stöße und eine Pause, wie ein echtes Herz. */
    static float beat(double time, int ticks) {
        double t = time % ticks / ticks;
        return (float) (Math.exp(-Math.pow((t - 0.12) * 14, 2)) + 0.6 * Math.exp(-Math.pow((t - 0.34) * 14, 2)));
    }

    private static void body(PoseStack pose, MultiBufferSource buffers, float size, float heat, double time) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.7 % 360)));
        pose.mulPose(Axis.XP.rotationDegrees(18));
        Crystal.core(pose, buffers, size, heat, time);
        pose.popPose();
        Glow.halo(pose, buffers, GlowTypes.HAZE, size, size * 2.6f, Crystal.mix(0x4A6BE0, 0xFF9A3A, heat), 0.25f + 0.35f * heat);
        Glow.halo(pose, buffers, GlowTypes.LIGHT, size, size * 1.7f, Crystal.mix(0x7FA8FF, 0xFFE3B0, heat), 0.3f + 0.4f * heat);
    }

    /** Ein Weg: Der Lichtpunkt kreist um das Herz. Ist die Aufgabe fertig, fließt sein Licht hinein. */
    private static void ray(PoseStack pose, MultiBufferSource buffers, int color, float progress, float size, int index, double time) {
        float distance = size + 1.05f;
        double angle = time * 0.012 + Math.PI * 2 * index / HeartMath.PILLARS;
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(12));
        if (progress >= 1) {
            int parts = 14;
            Vector3f[] points = new Vector3f[parts + 1];
            float[] widths = new float[parts + 1];
            int[] shades = new int[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float t = i / (float) parts;
                float r = Mth.lerp(t, distance, size * 0.8f);
                double a = angle - t * 1.5;
                points[i] = new Vector3f((float) Math.cos(a) * r, 0.1f * Mth.sin((float) (time * 0.08 + t * 6)) * (1 - t), (float) Math.sin(a) * r);
                widths[i] = 0.05f + 0.06f * t;
                shades[i] = Glow.argb(0.25f + 0.65f * t, color);
            }
            Glow.ribbon(pose, buffers, GlowTypes.HAZE, points, widths, shades);
        }
        pose.translate(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        float orb = 0.05f + 0.1f * progress;
        pose.pushPose();
        Glow.halo(pose, buffers, GlowTypes.HAZE, 0, orb * 3, color, 0.35f + 0.6f * progress);
        Glow.spark(pose, buffers, orb * 1.6f, 0xFFFFFF, 0.3f + 0.7f * progress);
        pose.popPose();
        pose.popPose();
    }

    /** Ein Meisterstück: Sein Bild schwebt auf einer schrägen Bahn, klein und blass, bis es ganz da ist. */
    private static void gem(PoseStack pose, MultiBufferSource buffers, Goal.Active goal, float progress, float size, int index, double time, PedestalBlockEntity pedestal) {
        if (progress <= 0) {
            return;
        }
        double angle = -time * 0.008 + Math.PI * 2 * index / 7;
        float distance = size + 1.75f;
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(-14));
        pose.translate(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
        if (progress >= 1) {
            Glow.halo(pose, buffers, GlowTypes.HAZE, 0, 0.42f, goal.goal().color(), 0.6f);
        }
        if (LateGlow.onlyLight()) {
            pose.popPose();
            return;
        }
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 2 % 360)));
        float scale = 0.35f + 0.4f * progress;
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(goal.icon(), ItemDisplayContext.GROUND, LightTexture.pack(10, 15), OverlayTexture.NO_OVERLAY,
                pose, buffers, pedestal.getLevel(), 0);
        pose.popPose();
    }

    private static void pillarBeams(PedestalBlockEntity pedestal, PoseStack pose, MultiBufferSource buffers, int[] colors, float height, double time, float strength, float partialTick) {
        BlockPos base = pedestal.getBlockPos();
        List<BlockPos> pillars = pedestal.pillars();
        for (int i = 0; i < pillars.size(); i++) {
            BlockPos at = pillars.get(i);
            Vector3f from = new Vector3f(at.getX() - base.getX(), at.getY() - base.getY() + 1.35f, at.getZ() - base.getZ());
            Vector3f to = new Vector3f(0, height, 0);
            boolean wild = pedestal.flicker(i) > 0;
            int color = wild && Mth.sin((float) time * 0.9f) > 0 ? 0xFFFFFF : colors[i];
            // Eine flackernde Säule verliert ihren Strahl und lodert dafür selbst auf.
            float power = wild ? strength * (0.15f + 0.2f * (float) Math.abs(Math.sin(time * 0.7))) : strength;
            beam(pose, buffers, from, to, color, power, time + i * 7);
            pose.pushPose();
            pose.translate(from.x, from.y, from.z);
            float orb = wild ? 0.9f + 0.3f * Mth.sin((float) time * 0.6f) : 0.22f + 0.2f * strength;
            Glow.halo(pose, buffers, GlowTypes.HAZE, 0, orb, color, wild ? 0.95f : 0.4f + 0.5f * strength);
            Glow.spark(pose, buffers, orb * 0.55f, 0xFFFFFF, wild ? 1 : 0.3f + 0.6f * strength);
            pose.popPose();
            if (wild) {
                // Weithin sichtbare Säule aus Licht, damit man sie auch von der anderen Seite findet.
                int c = Glow.argb(0.75f, colors[i]);
                Glow.line(pose, buffers, GlowTypes.HAZE, from, new Vector3f(from).add(0, 9, 0), 0.3f, c, colors[i] & 0xFFFFFF);
            }
        }
    }

    private static void beam(PoseStack pose, MultiBufferSource buffers, Vector3f from, Vector3f to, int color, float power, double time) {
        int wide = Glow.argb(0.5f * power, color);
        Glow.line(pose, buffers, GlowTypes.HAZE, from, to, 0.3f, wide, wide);
        int core = Glow.argb(0.9f * power, Crystal.mix(color, 0xFFFFFF, 0.6f));
        Glow.line(pose, buffers, GlowTypes.LIGHT, from, to, 0.1f, core, core);
        // Lichtpakete, die zum Herz hinauflaufen
        for (int i = 0; i < 4; i++) {
            float t = (float) ((time * 0.02 + i / 4.0) % 1);
            pose.pushPose();
            pose.translate(Mth.lerp(t, from.x, to.x), Mth.lerp(t, from.y, to.y), Mth.lerp(t, from.z, to.z));
            Glow.spark(pose, buffers, 0.35f, color, 0.8f * power);
            pose.popPose();
        }
    }

    // ---------------------------------------------------------------- Der fertige Stern

    private static void star(PedestalBlockEntity pedestal, PoseStack pose, MultiBufferSource buffers, double time, float age) {
        int[] colors = rayColors(pedestal.goals());
        float t = Mth.clamp(age / RISE_TICKS, 0, 1);
        float eased = t * t * (3 - 2 * t);
        float height = Mth.lerp(eased, RITUAL_HEIGHT, STAR_HEIGHT);
        float size = Mth.lerp(eased, 2.2f, STAR_SIZE) * (1 + 0.025f * beat(time, 60));

        // Im Sockel bleibt ein kleines Abbild, von dem ein feiner Faden zum Stern führt.
        pose.pushPose();
        pose.translate(0, 1.25, 0);
        body(pose, buffers, 0.2f, 1, time);
        pose.popPose();
        int thread = Glow.argb(0.35f, 0xFFE3B0);
        Glow.line(pose, buffers, GlowTypes.HAZE, new Vector3f(0, 1.4f, 0), new Vector3f(0, height - size, 0), 0.07f, thread, Glow.argb(0.05f, 0xFFE3B0));

        pose.pushPose();
        pose.translate(0, height, 0);
        glory(pose, buffers, size, colors, time);
        if (age < RISE_TICKS) {
            Glow.bubble(pose, buffers, 3 + age * 0.7f, 3, 0xFFE3B0, 1 - age / RISE_TICKS);
        }
        pose.popPose();
    }

    /** Stern mit Lichthof, sechs farbigen Armen und den Scherben der Schale. */
    static void glory(PoseStack pose, MultiBufferSource buffers, float size, int[] colors, double time) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(16));
        arms(pose, buffers, size, colors, time);
        pose.popPose();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (time * 0.2 % 360)));
        pose.mulPose(Axis.XP.rotationDegrees(18));
        Crystal.core(pose, buffers, size, 1, time * 0.6);
        pose.popPose();
        Glow.halo(pose, buffers, GlowTypes.HAZE, size, size * 3.2f, 0xFFA94D, 0.55f);
        Glow.halo(pose, buffers, GlowTypes.LIGHT, size, size * 2.3f, 0xFFD79A, 0.7f, angle -> rays(angle, time));
        Glow.halo(pose, buffers, GlowTypes.LIGHT, size, size * 1.4f, 0xFFF6DF, 0.8f);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (-time * 0.15 % 360)));
        Crystal.shell(pose, buffers, size * 1.35f, 1, 0.22f, time, 1);
        pose.popPose();
    }

    private static double rays(double angle, double time) {
        return 0.6 + 0.2 * Math.sin(angle * 6 + time * 0.009) + 0.12 * Math.sin(angle * 11 - time * 0.015) + 0.08 * Math.sin(angle * 17 + time * 0.027);
    }

    /** Jeder Weg ist ein Spiralarm in seiner Farbe. */
    private static void arms(PoseStack pose, MultiBufferSource buffers, float size, int[] colors, double time) {
        int parts = 26;
        for (int arm = 0; arm < colors.length; arm++) {
            double start = -time * 0.004 + Math.PI * 2 * arm / colors.length;
            Vector3f[] points = new Vector3f[parts + 1];
            float[] wide = new float[parts + 1];
            float[] thin = new float[parts + 1];
            int[] haze = new int[parts + 1];
            int[] light = new int[parts + 1];
            for (int i = 0; i <= parts; i++) {
                float t = i / (float) parts;
                float r = size * Mth.lerp(t, 1.05f, 3.9f);
                double a = start + t * 2.1;
                // Innen weich aus dem Stern heraus, nach außen verblassend
                float fade = Math.min(1, t * parts / 2) * (1 - t) * (1 - t);
                points[i] = new Vector3f((float) Math.cos(a) * r, size * 0.12f * Mth.sin((float) (time * 0.02 + t * 7 + arm)), (float) Math.sin(a) * r);
                wide[i] = size * (0.34f - 0.2f * t);
                thin[i] = size * (0.1f - 0.06f * t);
                haze[i] = Glow.argb(0.42f * fade, colors[arm]);
                light[i] = Glow.argb(0.9f * fade, colors[arm]);
            }
            Glow.ribbon(pose, buffers, GlowTypes.HAZE, points, wide, haze);
            Glow.ribbon(pose, buffers, GlowTypes.LIGHT, points, thin, light);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(PedestalBlockEntity pedestal) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(PedestalBlockEntity pedestal) {
        float reach = STAR_SIZE * 4;
        return pedestal.phase() == PedestalBlockEntity.Phase.ALIGHT
                ? new AABB(pedestal.getBlockPos()).expandTowards(0, STAR_HEIGHT + reach, 0).inflate(reach * 3, 0, reach * 3)
                : new AABB(pedestal.getBlockPos()).expandTowards(0, RITUAL_HEIGHT + 4, 0).inflate(HeartMath.PILLAR_RANGE + 2, 6, HeartMath.PILLAR_RANGE + 2);
    }
}
