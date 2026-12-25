package io.github.stanis360.wetterwerkstatt.client;

import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/**
 * Wie ein Wetter aussieht.
 *
 * @param cover  Anteil des Himmels mit Wolken
 * @param drift  Tempo der Wolken in Blöcken pro Tick
 * @param fall   was herunterkommt, oder {@code null}
 * @param dense  Dichte des Niederschlags
 * @param slant  wie schräg er fällt
 * @param air    Farbe der Luft
 * @param mist   wie kräftig die Luft gefärbt ist
 * @param sight  Sichtweite in Blöcken, 0 heißt unverändert
 */
record Look(float cover, int cloud, int shade, float drift, @Nullable Fall fall, float dense, float slant, int air, float mist, float sight) {
    /** Speed ist negativ, wenn etwas aufsteigt. */
    enum Fall {
        RAIN("rain", 0.075f, 0xBFD4FF, false),
        SNOW("snow", 0.012f, 0xFFFFFF, false),
        GOLD("gold", 0.045f, 0xFFFFFF, true),
        SPARK("spark", -0.016f, 0xFFFFFF, true);

        final ResourceLocation texture;
        final float speed;
        final int tint;
        final boolean glowing;

        Fall(String name, float speed, int tint, boolean glowing) {
            texture = Wetterwerkstatt.id("textures/environment/" + name + ".png");
            this.speed = speed;
            this.tint = tint;
            this.glowing = glowing;
        }
    }

    private static final Map<Weather, Look> LOOKS = new EnumMap<>(Weather.class);

    static {
        LOOKS.put(Weather.SUN, new Look(0.14f, 0xFFFFFF, 0xF3E3C0, 0.01f, null, 0, 0, 0xFFE2A0, 0.18f, 0));
        LOOKS.put(Weather.RAIN, new Look(0.74f, 0x9FAEC6, 0x5E6C86, 0.02f, Fall.RAIN, 0.8f, 0.04f, 0x8797B0, 0.45f, 110));
        LOOKS.put(Weather.WIND, new Look(0.32f, 0xF4FFFC, 0xB7D8D4, 0.22f, null, 0, 0, 0xCFEFE8, 0.15f, 0));
        LOOKS.put(Weather.SNOW, new Look(0.68f, 0xF1F6FC, 0xB6C6DA, 0.015f, Fall.SNOW, 0.8f, 0.05f, 0xDDE8F4, 0.5f, 90));
        LOOKS.put(Weather.FOG, new Look(0.3f, 0xD6DAE2, 0xA9AFBD, 0.01f, null, 0, 0, 0xC2C8D2, 0.9f, 30));
        LOOKS.put(Weather.THUNDER, new Look(0.86f, 0x5F6180, 0x34344E, 0.04f, Fall.RAIN, 1, 0.12f, 0x4B4D66, 0.6f, 90));
        LOOKS.put(Weather.RAINBOW, new Look(0.34f, 0xFFFFFF, 0xCFE0F4, 0.015f, Fall.RAIN, 0.35f, 0.03f, 0xCDE8FF, 0.25f, 0));
        LOOKS.put(Weather.MONSOON, new Look(0.88f, 0x5D938F, 0x2F5963, 0.12f, Fall.RAIN, 1.3f, 0.3f, 0x4F8586, 0.65f, 70));
        LOOKS.put(Weather.BLIZZARD, new Look(0.9f, 0xE4F0FF, 0x93AFD2, 0.2f, Fall.SNOW, 1.4f, 0.55f, 0xDCEBFB, 0.85f, 34));
        LOOKS.put(Weather.AURORA, new Look(0.06f, 0xBFD8F0, 0x7F93C4, 0.01f, Fall.SNOW, 0.25f, 0.02f, 0x2C5A78, 0.4f, 0));
        LOOKS.put(Weather.GHOST, new Look(0.82f, 0x6B5890, 0x37284F, 0.03f, Fall.RAIN, 0.6f, 0.08f, 0x594478, 0.8f, 44));
        LOOKS.put(Weather.EMBER, new Look(0.5f, 0xB0563C, 0x5C2420, 0.03f, Fall.SPARK, 0.8f, 0.05f, 0xE07A3E, 0.5f, 100));
        LOOKS.put(Weather.GOLD, new Look(0.52f, 0xFFE9A8, 0xD9A548, 0.03f, Fall.GOLD, 0.9f, 0.05f, 0xFFDC8A, 0.4f, 0));
        LOOKS.put(Weather.METEOR, new Look(0.05f, 0x9FA8E0, 0x59609E, 0.01f, null, 0, 0, 0x232A5E, 0.5f, 0));
        LOOKS.put(Weather.SOLAR, new Look(0.2f, 0xE07A6A, 0x7A2A4A, 0.06f, Fall.SPARK, 1.1f, 0.12f, 0x8E2A4E, 0.5f, 0));
    }

    static Look of(Weather weather) {
        return LOOKS.get(weather);
    }
}
