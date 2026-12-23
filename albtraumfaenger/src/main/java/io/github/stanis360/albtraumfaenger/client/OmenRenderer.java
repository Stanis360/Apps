package io.github.stanis360.albtraumfaenger.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.stanis360.albtraumfaenger.entity.OmenEntity;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Zeichen am Boden: Welle, Glut, Zuflucht und Maul. */
final class OmenRenderer extends EntityRenderer<OmenEntity> {
    private static final float ABOVE_GROUND = 0.06f;
    private static final int DANGER = 0xFF3A2A;
    private static final int SAFE = 0xBFF0FF;

    OmenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(OmenEntity omen, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Pen pen = new Pen(pose, buffers, LightTexture.FULL_BRIGHT);
        float time = omen.tickCount + partialTick;
        pen.push();
        pen.move(0, ABOVE_GROUND, 0);
        switch (omen.kind()) {
            case WAVE -> wave(pen, omen, time, (float) omen.waveRadius(partialTick));
            case EMBER -> ember(pen, omen, time);
            case REFUGE -> refuge(pen, omen, time);
            case MAW -> maw(pen, omen, time);
        }
        pen.pop();
    }

    private static void wave(Pen pen, OmenEntity omen, float time, float radius) {
        int foam = Fear.DEEP.glow;
        int water = Fear.DEEP.color;
        if (radius <= 0) {
            float near = Mth.clamp(time / omen.fuse(), 0, 1);
            pen.band(GlowTypes.HAZE, 0, 0, 1.6f * near, Pen.argb(0.6f, water), Pen.argb(0.1f, water));
            pen.wall(GlowTypes.LIGHT, 1.6f * near, 0, 0.5f, Pen.argb(0.7f, foam), Pen.argb(0, foam));
            return;
        }
        float fade = Mth.clamp((omen.radius() - radius) / 4, 0, 1);
        int parts = Mth.clamp((int) (radius * 7), 16, 96);
        for (int i = 0; i < parts; i++) {
            float angle = Mth.TWO_PI * i / parts;
            float height = (0.42f + 0.16f * Mth.sin(i * 1.7f + time * 0.5f)) * fade;
            pen.push();
            pen.move(Mth.cos(angle) * radius, 0, Mth.sin(angle) * radius);
            pen.turnY(-angle * Mth.RAD_TO_DEG);
            pen.glow("fin", 0, height / 2, 0, 0.3f, height, Mth.TWO_PI * radius / parts * 1.02f, Pen.mix(water, foam, 0.15f + 0.2f * (i % 3)));
            pen.glow("plain", 0.05f, height + 0.04f, 0, 0.36f, 0.09f, Mth.TWO_PI * radius / parts * 0.9f, 0xE8FFFB);
            pen.pop();
        }
        pen.band(GlowTypes.HAZE, 0, Math.max(0, radius - 1.8f), radius, Pen.argb(0, water), Pen.argb(0.5f * fade, water));
        pen.wall(GlowTypes.LIGHT, radius, 0, 1.1f, Pen.argb(0.45f * fade, foam), Pen.argb(0, foam));
    }

    private static void ember(Pen pen, OmenEntity omen, float time) {
        float share = time / omen.fuse();
        float radius = omen.radius();
        if (share < 1) {
            pen.band(GlowTypes.HAZE, 0, 0, radius * share, Pen.argb(0.55f, 0xFF7A1E), Pen.argb(0.35f, DANGER));
            pen.band(GlowTypes.LIGHT, 0.01f, radius - 0.14f, radius, Pen.argb(0.5f, DANGER), Pen.argb(1, 0xFFB347));
            // Die Glut fällt so, dass sie genau zum Ende ankommt.
            float height = 16 * (1 - share) * (1.2f - share * 0.2f);
            if (share > 0.35f) {
                pen.push();
                pen.move(0, height, 0);
                pen.turnY(time * 20);
                pen.turnX(time * 14);
                pen.box("slag", 0, 0, 0, 0.7f, 0.7f, 0.7f, 0xFFFFFF);
                pen.glow("cracks", 0, 0, 0, 0.72f, 0.72f, 0.72f, 0xFFFFFF);
                pen.pop();
                for (int i = 1; i < 6; i++) {
                    float size = 0.5f - i * 0.07f;
                    pen.glow("ember", Mth.sin(time + i) * 0.1f, height + i * 0.5f, Mth.cos(time + i) * 0.1f, size, size, size, Pen.mix(0xFFE9A0, 0xF2602A, i / 6f));
                }
                pen.halo(0, height, 0, 2, 0xFF7A2A, 0.6f);
            }
            return;
        }
        float after = Mth.clamp((time - omen.fuse()) / OmenEntity.AFTER, 0, 1);
        for (int i = 0; i < 18; i++) {
            float angle = i * 2.4f;
            float far = radius * Mth.sqrt((i + 0.5f) / 18);
            float height = (1.9f - far * 0.5f) * Mth.sin(after * Mth.PI) * (0.7f + 0.3f * Mth.sin(i * 3f + time));
            float x = Mth.cos(angle) * far;
            float z = Mth.sin(angle) * far;
            pen.glow("ember", x, height * 0.3f, z, 0.34f, height * 0.6f, 0.34f, 0xFFE9A0);
            pen.glow("ember", x, height * 0.8f, z, 0.22f, height * 0.5f, 0.22f, 0xF2602A);
        }
        pen.band(GlowTypes.LIGHT, 0, 0, radius * (1 + after), Pen.argb(0.9f * (1 - after), 0xFFB347), Pen.argb(0, DANGER));
    }

    private static void refuge(Pen pen, OmenEntity omen, float time) {
        float share = Mth.clamp(time / omen.fuse(), 0, 1);
        float radius = omen.radius();
        float after = Mth.clamp((time - omen.fuse()) / OmenEntity.AFTER, 0, 1);
        float fade = 1 - after;
        float blink = 0.5f + 0.5f * Mth.sin(time * (0.3f + share * 0.5f));
        // Außen wird es gefährlich, innen bleibt es hell.
        pen.band(GlowTypes.HAZE, 0, radius, 14, Pen.argb((0.2f + 0.35f * share * blink) * fade, DANGER), Pen.argb(0, DANGER));
        pen.band(GlowTypes.HAZE, 0, 0, radius, Pen.argb(0.35f * fade, SAFE), Pen.argb(0.6f * fade, SAFE));
        pen.wall(GlowTypes.LIGHT, radius, 0, 3.4f, Pen.argb(0.75f * fade, SAFE), Pen.argb(0, SAFE));
        pen.wall(GlowTypes.LIGHT, radius * 0.96f, 0, 1.2f, Pen.argb(0.6f * fade, 0xFFFFFF), Pen.argb(0, 0xFFFFFF));
        // Ringe ziehen sich zur Zuflucht zusammen und zählen dabei herunter.
        float ring = Mth.lerp(share, 9, radius);
        pen.band(GlowTypes.LIGHT, 0.02f, ring - 0.1f, ring, Pen.argb(fade, 0xFFFFFF), Pen.argb(fade, SAFE));
        for (int i = 0; i < 8; i++) {
            float t = Mth.frac(time * 0.03f + i * 0.37f);
            float angle = i * 2.4f + time * 0.03f;
            pen.push();
            pen.move(Mth.cos(angle) * radius * 0.7f, t * 3, Mth.sin(angle) * radius * 0.7f);
            pen.turnY(time * 5 + i * 50);
            pen.glow("plume", 0, 0, 0, 0.14f, 0.4f * (1 - t) * fade, 0.04f, 0xFFFFFF);
            pen.pop();
        }
        if (after > 0) {
            pen.wall(GlowTypes.LIGHT, radius + after * 11, 0, 2.4f, Pen.argb(0.8f * fade, 0xFFFFFF), Pen.argb(0, SAFE));
        }
    }

    private static void maw(Pen pen, OmenEntity omen, float time) {
        float grow = Math.min(1, Math.min(time / 12, Math.max(0, omen.fuse() - time) / 8));
        float radius = omen.radius() * grow;
        pen.band(GlowTypes.HAZE, 0, 0, radius, Pen.argb(0.95f, 0x1A040A), Pen.argb(0.9f, 0x5B1526));
        pen.band(GlowTypes.HAZE, 0, radius, radius + 6, Pen.argb(0.45f * grow, Fear.HUNGER.color), Pen.argb(0, Fear.HUNGER.color));
        float bite = 0.5f + 0.5f * Mth.sin(time * 0.35f);
        for (int i = 0; i < 14; i++) {
            pen.push();
            pen.turnY(i * 360f / 14);
            pen.move(radius, 0, 0);
            pen.turnZ(20 + 45 * bite);
            pen.glow("plain", 0, 0.3f * grow, 0, 0.26f, 0.7f * grow, 0.34f, 0xF4E9D8);
            pen.glow("plain", 0, 0.75f * grow, 0, 0.15f, 0.35f * grow, 0.2f, 0xFFFFFF);
            pen.pop();
        }
        // Alles in der Nähe wird spiralförmig hineingezogen.
        for (int i = 0; i < 26; i++) {
            float t = Mth.frac(time * 0.022f + i * 0.173f);
            float far = Mth.lerp(t, 8, 0.3f);
            float angle = i * 2.4f + t * 5;
            float size = 0.16f * grow * (1 - t * 0.5f);
            pen.glow("flesh", Mth.cos(angle) * far, 0.15f + 0.5f * Mth.sin(t * Mth.PI) * (i % 4) * 0.5f, Mth.sin(angle) * far, size, size, size * 2, Pen.mix(Fear.HUNGER.glow, Fear.HUNGER.color, t));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(OmenEntity omen) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
