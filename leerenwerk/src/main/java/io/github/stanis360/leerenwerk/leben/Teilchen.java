package io.github.stanis360.leerenwerk.leben;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;

/** Ein Partikel für alles. Wie er sich bewegt, legt seine Art fest. Er stößt nirgends an, das spart Rechenzeit. */
final class Teilchen extends TextureSheetParticle {
    /** gleiten: wie viel Schwung je Tick bleibt. gross, klein: Größe am Anfang und am Ende. film: Bilder laufen nacheinander ab. */
    private record Form(int dauer, float schwere, float gleiten, float gross, float klein, float deckt, boolean hell, boolean film) {}

    private static Form form(Leben.Art a) {
        return switch (a) {
            case DAMPF -> new Form(34, -0.012f, 0.95f, 0.07f, 0.24f, 0.42f, false, true);
            case NEBEL -> new Form(44, 0.02f, 0.93f, 0.09f, 0.26f, 0.4f, false, true);
            case ABGAS -> new Form(26, -0.03f, 0.92f, 0.08f, 0.26f, 0.34f, false, true);
            case FUNKE -> new Form(14, 0.7f, 0.96f, 0.045f, 0.015f, 1, true, false);
            case STAUB -> new Form(22, 0.06f, 0.9f, 0.04f, 0.03f, 0.9f, false, false);
            case BLITZ -> new Form(4, 0, 0.8f, 0.17f, 0.13f, 1, true, false);
            case BLASE -> new Form(20, 0, 0.98f, 0.03f, 0.055f, 0.9f, false, true);
            case BLATT -> new Form(46, 0.025f, 0.94f, 0.055f, 0.055f, 1, false, false);
            case SCHIMMER -> new Form(18, 0, 0.94f, 0.075f, 0.02f, 1, true, false);
            case SOG -> new Form(24, 0, 1, 0.08f, 0.02f, 1, true, false);
        };
    }

    private final Leben.Art art;
    private final Form form;
    private final SpriteSet bilder;
    private final double zielX;
    private final double zielY;
    private final double zielZ;
    private final double wegX;
    private final double wegY;
    private final double wegZ;
    private final float dreht;
    /** animateTick kommt selten vorbei und legt dann mehrere auf einmal an. Sie starten versetzt, so sieht es stetig aus. */
    private int warten;

    private Teilchen(Leben.Art art, SpriteSet bilder, ColorParticleOption o, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
        super(level, x, y, z);
        this.art = art;
        this.bilder = bilder;
        form = form(art);
        zielX = x;
        zielY = y;
        zielZ = z;
        wegX = dx;
        wegY = dy;
        wegZ = dz;
        hasPhysics = false;
        lifetime = Math.max(3, (int) (form.dauer * (0.75f + 0.5f * random.nextFloat())));
        gravity = form.schwere;
        friction = form.gleiten;
        warten = art == Leben.Art.BLITZ ? random.nextInt(12) : random.nextInt(40);
        // Kleine Unterschiede in Helligkeit, damit eine Wolke nicht flach aussieht
        float h = form.hell ? 1 : 0.88f + 0.12f * random.nextFloat();
        setColor(o.getRed() * h, o.getGreen() * h, o.getBlue() * h);
        dreht = switch (art) {
            case BLATT -> (random.nextFloat() - 0.5f) * 0.25f;
            case DAMPF, NEBEL, ABGAS -> (random.nextFloat() - 0.5f) * 0.04f;
            default -> 0;
        };
        roll = switch (art) {
            case BLASE, SCHIMMER -> 0;
            case BLITZ -> random.nextInt(8) * Mth.HALF_PI / 2;
            default -> random.nextFloat() * Mth.TWO_PI;
        };
        oRoll = roll;
        if (art == Leben.Art.SOG) {
            setPos(x + dx, y + dy, z + dz);
            xo = this.x;
            yo = this.y;
            zo = this.z;
        } else {
            setParticleSpeed(dx, dy, dz);
        }
        if (form.film) {
            setSpriteFromAge(bilder);
        } else {
            pickSprite(bilder);
        }
        aussehen(0);
    }

    private void aussehen(float t) {
        float g = Mth.lerp(t, form.gross, form.klein);
        quadSize = art == Leben.Art.SCHIMMER ? form.gross * Mth.sin(Mth.PI * Math.min(1, t * 0.9f + 0.1f)) : g;
        // Weich herein und hinaus
        alpha = form.deckt >= 1 ? 1 : form.deckt * Math.min(1, Math.min(t * 6 + 0.1f, (1 - t) * 1.8f));
    }

    @Override
    public void tick() {
        if (warten > 0) {
            warten--;
            return;
        }
        oRoll = roll;
        roll += dreht;
        if (art == Leben.Art.SOG) {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) {
                remove();
                return;
            }
            // Auf einer Spirale zum Ziel, am Ende immer schneller
            float t = (float) age / lifetime;
            float nah = 1 - t * t;
            float w = t * 3.2f;
            setPos(zielX + (wegX * Mth.cos(w) - wegZ * Mth.sin(w)) * nah, zielY + wegY * nah, zielZ + (wegZ * Mth.cos(w) + wegX * Mth.sin(w)) * nah);
        } else {
            super.tick();
            if (art == Leben.Art.BLATT) {
                xd += Math.sin(age * 0.25 + zielX * 9) * 0.0012;
                zd += Math.cos(age * 0.21 + zielZ * 9) * 0.0012;
            }
        }
        if (!removed) {
            aussehen((float) age / lifetime);
            if (form.film) {
                setSpriteFromAge(bilder);
            }
        }
    }

    @Override
    public void render(VertexConsumer v, Camera k, float teil) {
        if (warten == 0) {
            super.render(v, k, teil);
        }
    }

    @Override
    protected int getLightColor(float teil) {
        return form.hell ? LightTexture.FULL_BRIGHT : super.getLightColor(teil);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return form.deckt < 1 ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    static ParticleProvider<ColorParticleOption> macher(Leben.Art art, SpriteSet bilder) {
        return (o, level, x, y, z, dx, dy, dz) -> new Teilchen(art, bilder, o, level, x, y, z, dx, dy, dz);
    }
}
