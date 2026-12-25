package io.github.stanis360.wetterwerkstatt.client;

import com.mojang.blaze3d.shaders.FogShape;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.world.WeatherCell;
import io.github.stanis360.wetterwerkstatt.world.Weathers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Färbt die Luft und verkürzt die Sicht, sobald man unter einem Wetter steht. Der Übergang ist weich. */
final class Air {
    private static final float STEP = 0.03f;
    private static final int CLEAR_SIGHT = 256;
    private static float strength;
    private static float oldStrength;
    private static int color = 0xFFFFFF;
    private static float sight = CLEAR_SIGHT;

    private Air() {}

    static void tick(ClientLevel level, Vec3 eye) {
        oldStrength = strength;
        WeatherCell cell = Weathers.at(Weathers.all(level), eye.x, eye.z);
        if (cell == null || !WeatherConfig.FOG.get()) {
            strength = Math.max(0, strength - STEP);
            return;
        }
        Look look = Look.of(cell.weather());
        float wanted = SkyView.strength(cell, level, 0);
        if (strength <= STEP) {
            color = look.air();
            sight = sight(look);
        }
        color = SkyView.mix(color, look.air(), 0.12f);
        sight += (sight(look) - sight) * 0.06f;
        strength += Mth.clamp(wanted - strength, -STEP, STEP);
        mist = Mth.lerp(0.1f, mist, look.mist());
    }

    private static float mist;

    private static float sight(Look look) {
        return look.sight() <= 0 ? CLEAR_SIGHT : look.sight();
    }

    private static float at(float partialTick) {
        return Mth.lerp(partialTick, oldStrength, strength);
    }

    static void color(ViewportEvent.ComputeFogColor event) {
        float t = at((float) event.getPartialTick()) * mist;
        ClientLevel level = Minecraft.getInstance().level;
        if (t <= 0 || level == null || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        // Nachts darf Nebel nicht leuchten.
        float bright = 0.12f + 0.88f * Mth.clamp((level.getSkyDarken((float) event.getPartialTick()) - 0.2f) / 0.8f, 0, 1);
        event.setRed(Mth.lerp(t, event.getRed(), (color >> 16 & 255) / 255f * bright));
        event.setGreen(Mth.lerp(t, event.getGreen(), (color >> 8 & 255) / 255f * bright));
        event.setBlue(Mth.lerp(t, event.getBlue(), (color & 255) / 255f * bright));
    }

    static void distance(ViewportEvent.RenderFog event) {
        float t = at((float) event.getPartialTick());
        if (t <= 0 || sight >= CLEAR_SIGHT - 8 || event.getType() != FogType.NONE) {
            return;
        }
        float far = Mth.lerp(t, event.getFarPlaneDistance(), Math.min(sight, event.getFarPlaneDistance()));
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0 : Mth.lerp(t, event.getNearPlaneDistance(), Math.min(event.getNearPlaneDistance(), far * 0.08f)));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }
}
