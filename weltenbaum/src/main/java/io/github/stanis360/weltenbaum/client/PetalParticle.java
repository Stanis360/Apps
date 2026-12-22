package io.github.stanis360.weltenbaum.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;

/** Blütenblatt, das pendelnd herabsegelt. */
public final class PetalParticle extends TextureSheetParticle {
    private final float swing;
    private final float phase;
    private final float spin;

    private PetalParticle(ClientLevel level, double x, double y, double z, ColorParticleOption color, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        float shade = 0.85f + random.nextFloat() * 0.3f;
        setColor(Math.min(1, color.getRed() * shade), Math.min(1, color.getGreen() * shade), Math.min(1, color.getBlue() * shade));
        quadSize = 0.07f + random.nextFloat() * 0.06f;
        lifetime = 140 + random.nextInt(120);
        gravity = 0;
        friction = 1;
        swing = 0.012f + random.nextFloat() * 0.018f;
        phase = random.nextFloat() * 6.28f;
        spin = (random.nextFloat() - 0.5f) * 0.12f;
        setSize(0.05f, 0.05f);
        yd = -0.02 - random.nextFloat() * 0.02;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        if (onGround) {
            alpha = Math.min(alpha, (lifetime - age) / 20f);
            lifetime = Math.min(lifetime, age + 30);
            return;
        }
        float t = age * 0.08f + phase;
        xd = Math.sin(t) * swing + 0.006;
        zd = Math.cos(t * 0.8f) * swing;
        roll += spin + (float) Math.sin(t) * 0.03f;
        alpha = Math.max(0, Math.min(1, (lifetime - age) / 20f));
        move(xd, yd, zd);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption option, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new PetalParticle(level, x, y, z, option, sprites);
        }
    }
}
