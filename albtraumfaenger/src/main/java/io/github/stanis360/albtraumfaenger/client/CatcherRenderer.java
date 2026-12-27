package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.albtraumfaenger.block.CatcherBlockEntity;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Der schwebende Reifen mit Netz, Perlen und Federn. Je besser das Netz, desto größer und prächtiger. */
final class CatcherRenderer implements BlockEntityRenderer<CatcherBlockEntity> {
    private static final int[] WOOD = {0x9A6A42, 0x7C5238, 0x5C3A2C, 0x3C2C48, 0x2A1F3C};
    private static final int[] TRIM = {0xD8B98A, 0xDDE3EC, 0xFFD25C, 0x7CF0E6, 0xD9A2FF};
    private static final int THREAD = 0xE6DAFF;
    private static final int[] BEADS = {0xFFB3D9, 0xA6F4FF, 0xD5B8FF};

    @Override
    public void render(CatcherBlockEntity catcher, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = catcher.getLevel();
        int tier = catcher.tier();
        float time = level == null ? 0 : level.getGameTime() % 240000 + partialTick;
        Nightmare dream = catcher.dream();
        List<Fear> fears = dream != null ? dream.fears() : catcher.fears();
        Pen pen = new Pen(pose, buffers, LightTexture.pack(Math.max(ShaderPacks.active() ? NightmareRenderer.SHADER_LIGHT : 13, LightTexture.block(light)), LightTexture.sky(light)));
        pen.push();
        pen.move(0.5f, CatcherBlockEntity.ringHeight(tier) + 0.05f * Mth.sin(time * 0.04f), 0.5f);
        pen.turnY(-catcher.facing().toYRot());
        pen.turnZ(1.2f * Mth.sin(time * 0.031f));
        draw(pen, tier, fears, time, dream != null && !catcher.beaten());
        pen.pop();
    }

    /** @param caught im Netz zappelt gerade etwas */
    static void draw(Pen pen, int tier, List<Fear> fears, float time, boolean caught) {
        float radius = DreamMath.ringRadius(tier);
        float thick = 0.1f + radius * 0.045f;
        int mood = fears.isEmpty() ? 0x6A55C8 : fears.getFirst().color;
        // Im Reifen ist immer Nacht, so leuchtet das Netz auch am hellen Tag.
        pen.pane(-0.2f * radius, radius, Pen.argb(0.62f, Pen.mix(mood, 0x140C30, 0.6f)), Pen.argb(0.85f, 0x140C30));
        ring(pen, tier, radius, thick);
        web(pen, tier, radius - thick * 0.6f, fears, time, caught);
        feathers(pen, tier, radius, fears, time);
        moon(pen, tier, radius + thick * 0.4f, time);
        if (tier == DreamMath.MAX_TIER) {
            phases(pen, radius + 0.95f, time);
        }
        pen.halo(0, 0, -0.1f, radius * 1.3f, mood, caught ? 0.3f : 0.15f);
    }

    /** Gebogenes Holz, mit Band umwickelt. */
    private static void ring(Pen pen, int tier, float radius, float thick) {
        int parts = 40 + tier * 8;
        float length = Mth.TWO_PI * radius / parts * 1.06f;
        for (int i = 0; i < parts; i++) {
            pen.push();
            pen.turnZ(360f * i / parts);
            pen.move(radius, 0, 0);
            boolean wrap = i % 8 == 0;
            float size = wrap ? thick * 1.28f : thick * (1 + 0.05f * (i % 3));
            pen.box(wrap ? "wrap" : "branch", 0, 0, 0, size, length, size, wrap ? TRIM[tier - 1] : WOOD[tier - 1]);
            pen.pop();
        }
    }

    /** Das Netz: jede Reihe hängt zwischen den Knoten der vorigen. */
    private static void web(Pen pen, int tier, float radius, List<Fear> fears, float time, boolean caught) {
        int points = 8 + tier * 2;
        int rows = 3 + tier;
        float width = 0.022f + radius * 0.008f;
        float hole = 0.16f;
        List<Vector3f> last = new ArrayList<>();
        for (int row = 0; row <= rows; row++) {
            float t = row / (float) rows;
            float far = radius * Mth.lerp((float) Math.pow(t, 0.8), 1, hole);
            List<Vector3f> now = new ArrayList<>();
            for (int i = 0; i < points; i++) {
                float angle = Mth.TWO_PI * (i + (row % 2) * 0.5f) / points;
                // Zappelt ein Albtraum darin, beult sich das Netz aus.
                float shake = caught ? 0.06f * radius * t * Mth.sin(time * 0.5f + i * 2.1f + row) : 0;
                float bulge = caught ? -0.16f * radius * t : 0;
                now.add(new Vector3f(Mth.cos(angle) * far, Mth.sin(angle) * far, bulge + shake));
            }
            for (int i = 0; i < last.size(); i++) {
                Vector3f knot = last.get(i);
                Vector3f next = last.get((i + 1) % points);
                Vector3f middle = now.get(row % 2 == 1 ? i : (i + 1) % points);
                float pulse = Math.max(0, Mth.sin(time * 0.06f - row * 0.9f));
                int color = Pen.mix(THREAD, fears.isEmpty() ? 0xFFFFFF : fears.get(i % fears.size()).glow, fears.isEmpty() ? pulse * 0.6f : 0.35f + pulse * 0.5f);
                pen.rod("thread", knot, middle, width, color, true);
                pen.rod("thread", next, middle, width, color, true);
            }
            if (row > 0 && row < rows) {
                beads(pen, now, row, radius, fears, time);
            }
            last = now;
        }
        for (int i = 0; i < points; i++) {
            pen.rod("thread", last.get(i), last.get((i + 1) % points), width, THREAD, true);
        }
    }

    private static void beads(Pen pen, List<Vector3f> knots, int row, float radius, List<Fear> fears, float time) {
        for (int i = row % 3; i < knots.size(); i += 3) {
            Vector3f at = knots.get(i);
            float twinkle = 0.6f + 0.4f * Mth.sin(time * 0.09f + i * 2.3f + row * 1.7f);
            int color = fears.isEmpty() ? BEADS[(i + row) % BEADS.length] : fears.get((i + row) % fears.size()).glow;
            float size = 0.055f + radius * 0.018f;
            pen.push();
            pen.move(at.x, at.y, at.z);
            pen.turnZ(45);
            pen.glow("eye", 0, 0, 0, size, size, size, color);
            pen.pop();
            pen.halo(at.x, at.y, at.z, size * 4.5f, color, 0.65f * twinkle);
        }
    }

    private static void feathers(Pen pen, int tier, float radius, List<Fear> fears, float time) {
        int count = tier < 3 ? 3 : 5;
        for (int i = 0; i < count; i++) {
            float side = i - (count - 1) / 2f;
            float angle = side * (count == 3 ? 0.5f : 0.34f);
            float drop = 0.28f + radius * (0.22f - Math.abs(side) * 0.045f);
            float feather = 0.45f + radius * 0.17f;
            pen.push();
            pen.move(Mth.sin(angle) * radius, -Mth.cos(angle) * radius, 0);
            pen.turnZ(5 * Mth.sin(time * 0.045f + i * 1.3f));
            pen.turnX(4 * Mth.sin(time * 0.037f + i * 2.1f));
            pen.glow("thread", 0, -drop / 2, 0, 0.025f, drop, 0.025f, THREAD);
            int bead = fears.isEmpty() ? BEADS[i % BEADS.length] : fears.get(i % fears.size()).glow;
            float size = 0.09f + radius * 0.015f;
            pen.box("wrap", 0, -drop * 0.62f, 0, size, size * 0.8f, size, TRIM[tier - 1]);
            pen.glow("eye", 0, -drop, 0, size, size, size, bead);
            pen.move(0, -drop, 0);
            pen.turnY(22 * Mth.sin(time * 0.03f + i));
            // Zwei Federn leicht verdreht hintereinander wirken voller als eine.
            pen.card("feather", -feather / 2, -feather * 1.02f, feather, feather, 0xFFFFFF);
            pen.turnY(38);
            pen.turnZ(7);
            pen.card("feather", -feather * 0.4f, -feather * 0.86f, feather * 0.8f, feather * 0.8f, 0xDAD2F2);
            pen.pop();
        }
    }

    /** Mondsichel oben auf dem Reifen. */
    private static void moon(Pen pen, int tier, float top, float time) {
        float size = 0.36f + top * 0.13f;
        pen.push();
        pen.move(0, top + size * 0.42f, 0);
        crescent(pen, size, Pen.mix(TRIM[tier - 1], 0xFFF1B8, 0.5f), 1);
        pen.halo(0, 0, 0, size * 1.6f, 0xFFE9A8, 0.28f + 0.06f * Mth.sin(time * 0.05f));
        pen.pop();
    }

    /** @param full 1 für eine Sichel, höhere Werte füllen den Mond */
    private static void crescent(Pen pen, float size, int rgb, int full) {
        int parts = 11;
        for (int i = 0; i < parts; i++) {
            float angle = Mth.lerp(i / (parts - 1f), -140, 140);
            float width = size * 0.26f * full * Mth.cos(angle * 0.62f * Mth.DEG_TO_RAD) + size * 0.05f;
            pen.push();
            pen.turnZ(angle + 180);
            pen.move(size / 2 - width / 2, 0, 0);
            pen.glow("moon", 0, 0, 0, width, size * 0.24f, size * 0.14f, rgb);
            pen.pop();
        }
    }

    /** Um den größten Fänger kreisen acht Mondphasen. */
    private static void phases(Pen pen, float radius, float time) {
        for (int i = 0; i < 8; i++) {
            float angle = time * 0.12f + i * 45;
            pen.push();
            pen.turnZ(angle);
            pen.move(radius, 0, 0);
            pen.turnZ(-angle);
            float fill = 1 - Math.abs(i - 4) / 4f;
            float size = 0.5f;
            pen.push();
            pen.turnZ(45);
            pen.box("moon", 0, 0, -0.03f, size * 0.7f, size * 0.7f, 0.06f, 0x4A3F70);
            pen.pop();
            pen.box("moon", 0, 0, -0.03f, size * 0.7f, size * 0.7f, 0.06f, 0x4A3F70);
            float lit = size * 0.74f * fill;
            if (lit > 0) {
                pen.glow("moon", (i < 4 ? 1 : -1) * (size * 0.36f - lit / 2), 0, 0.02f, lit, size * 0.66f, 0.06f, 0xFFF1C8);
                pen.halo(0, 0, 0, size * 1.3f, 0xFFE9A8, 0.4f * fill);
            }
            pen.pop();
        }
    }

    @Override
    public AABB getRenderBoundingBox(CatcherBlockEntity catcher) {
        float reach = DreamMath.ringRadius(catcher.tier()) + 2;
        return AABB.ofSize(catcher.ringCenter(), reach * 2, reach * 2, reach * 2);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public boolean shouldRender(CatcherBlockEntity catcher, Vec3 camera) {
        return catcher.ringCenter().closerThan(camera, getViewDistance());
    }

    @Override
    public boolean shouldRenderOffScreen(CatcherBlockEntity catcher) {
        return true;
    }
}
