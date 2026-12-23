package io.github.stanis360.weltenbaum.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.Mth;

/** Leuchtender Punkt, der langsam umherschwebt und dabei auf- und abglimmt wie ein Glühwürmchen. */
public final class GlimmerParticle extends TextureSheetParticle {
    private final float phase;
    private final float speed;
    private final float size;
    /** Zuschlag aus der Ferne. Aus der Nähe wäre ein so großer Punkt klobig. */
    private final float extraSize;

    private GlimmerParticle(ClientLevel level, double x, double y, double z, double extraSize, double lift, ColorParticleOption color, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
        setColor(Mth.lerp(0.35f, color.getRed(), 1), Mth.lerp(0.35f, color.getGreen(), 1), Mth.lerp(0.35f, color.getBlue(), 1));
        phase = random.nextFloat() * 6.28f;
        speed = 0.006f + random.nextFloat() * 0.01f;
        size = 0.05f + random.nextFloat() * 0.05f;
        this.extraSize = (float) extraSize;
        quadSize = size;
        lifetime = 70 + random.nextInt(70);
        hasPhysics = false;
        yd = lift;
        alpha = 0;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        float t = age * 0.07f + phase;
        move(Math.sin(t) * speed, yd + Math.sin(t * 1.7f) * speed * 0.6, Math.cos(t * 1.3f) * speed);
        float fade = Math.min(1, Math.min(age, lifetime - age) / 18f);
        alpha = fade * (0.6f + 0.4f * Mth.sin(age * 0.22f + phase));
    }

    @Override
    public float getQuadSize(float partialTick) {
        float far = 0;
        if (extraSize > 0) {
            double distance = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(getPos());
            far = extraSize * (float) Mth.clamp((distance - 6) / 50, 0, 1);
        }
        return size * (1 + far) * (0.8f + 0.4f * alpha);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    record Provider(SpriteSet sprites) implements ParticleProvider<ColorParticleOption> {
        @Override
        public Particle createParticle(ColorParticleOption option, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new GlimmerParticle(level, x, y, z, dx, dy, option, sprites);
        }
    }
}
