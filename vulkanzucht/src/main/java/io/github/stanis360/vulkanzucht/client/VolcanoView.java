package io.github.stanis360.vulkanzucht.client;

import io.github.stanis360.vulkanzucht.VolcanoConfig;
import io.github.stanis360.vulkanzucht.block.CoreBlockEntity;
import io.github.stanis360.vulkanzucht.block.Site;
import io.github.stanis360.vulkanzucht.logic.Layer;
import io.github.stanis360.vulkanzucht.logic.VolcanoMath;
import io.github.stanis360.vulkanzucht.net.EruptionPayload.Bomb;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Was der Spieler von einem Vulkan sieht: Bild, weiche Bewegungen, Geräusche und Teilchen. Alle Orte sind vom Kern aus gemessen. */
final class VolcanoView {
    static final int ERUPTION_TICKS = 280;
    private static final int KEEP_TICKS = 200;
    private static final int COLLAPSE_TICKS = 120;
    private static final Map<CoreBlockEntity, VolcanoView> VIEWS = new HashMap<>();
    private static long ticks;

    private final CoreBlockEntity core;
    private VolcanoMesh mesh;
    private List<Layer> shownLayers = List.of();
    private boolean shownCold;
    private long lastUsed;
    /** Fuß des Berges in der Mitte. */
    private Vec3 base = Vec3.ZERO;
    private Vec3 lastBase = Vec3.ZERO;
    /** Neues Bild in alter Größe, das auf 1 zuläuft. So wächst der Berg weich. */
    private float scale = 1;
    private float lastScale = 1;
    private float activity;
    private float lastActivity;
    private long heardEruption = -1;
    private boolean placed;

    private VolcanoView(CoreBlockEntity core) {
        this.core = core;
        rebuild();
    }

    static VolcanoView of(CoreBlockEntity core) {
        VolcanoView view = VIEWS.computeIfAbsent(core, VolcanoView::new);
        view.lastUsed = ticks;
        return view;
    }

    /** Neue Texturen liegen an anderen Stellen, darum alles neu bauen. */
    static void forgetAll() {
        VIEWS.clear();
    }

    static void tickAll() {
        ticks++;
        Level level = Minecraft.getInstance().level;
        VIEWS.entrySet().removeIf(e -> e.getKey().isRemoved() || e.getKey().getLevel() != level || ticks - e.getValue().lastUsed > KEEP_TICKS);
        if (level != null && !Minecraft.getInstance().isPaused()) {
            VIEWS.values().forEach(view -> view.tick(level));
        }
    }

    private void rebuild() {
        shownLayers = List.copyOf(core.layers());
        shownCold = core.status() == CoreBlockEntity.Status.HUNGRY;
        mesh = new VolcanoMesh(shownLayers, shownCold, (int) (core.getBlockPos().asLong() * 31 & 0xFFFF));
    }

    private void tick(Level level) {
        boolean cold = core.status() == CoreBlockEntity.Status.HUNGRY;
        if (!shownLayers.equals(core.layers()) || cold != shownCold) {
            double before = mesh.height * scale;
            rebuild();
            scale = (float) (before / mesh.height);
        }
        lastScale = scale;
        boolean falling = scale > 1.01f;
        scale += Mth.clamp((1 - scale) * 0.08f, falling ? -1f / COLLAPSE_TICKS : -0.05f, 0.05f);
        lastBase = base;
        Vec3 target = targetBase();
        base = placed ? base.lerp(target, 0.06) : target;
        if (!placed) {
            lastBase = base;
            placed = true;
        }
        lastActivity = activity;
        activity = Mth.lerp(0.08f, activity, targetActivity(level));
        sounds(level);
        particles(level);
    }

    private Vec3 targetBase() {
        Site site = core.site();
        double y = core.summit() - core.getBlockPos().getY() - mesh.height * scale;
        if (site.side == null) {
            return new Vec3(0.5, y, 0.5);
        }
        double distance = core.gap() + mesh.foot * scale * 1.1;
        return new Vec3(0.5 + site.side.getStepX() * distance, y, 0.5 + site.side.getStepZ() * distance);
    }

    /** 0 schläft, um 0,3 raucht er, ab 0,5 bebt er, 1 ist ein Ausbruch. */
    private float targetActivity(Level level) {
        CoreBlockEntity.Eruption eruption = core.eruption();
        if (eruption != null) {
            long age = level.getGameTime() - eruption.start();
            if (age >= 0 && age < ERUPTION_TICKS * 0.6) {
                return 1;
            }
        }
        if (shownCold) {
            return 0.04f;
        }
        double pressure = core.pressureShare();
        return (float) (0.15 + 0.2 * pressure + (pressure > 0.85 ? (pressure - 0.85) * 2 : 0));
    }

    // ---------------------------------------------------------------- Geräusche und Teilchen

    private void sounds(Level level) {
        CoreBlockEntity.Eruption eruption = core.eruption();
        RandomSource random = level.random;
        if (eruption != null && level.getGameTime() - eruption.start() < 20 && heardEruption != eruption.start()) {
            heardEruption = eruption.start();
            play(level, crater(1), SoundEvents.GENERIC_EXPLODE.value(), 6, 0.5f);
            play(level, crater(1), SoundEvents.LIGHTNING_BOLT_THUNDER, 4, 0.5f);
            if (eruption.collapse()) {
                play(level, crater(1), SoundEvents.DRAGON_FIREBALL_EXPLODE, 6, 0.5f);
            }
        }
        if (activity > 0.8f && random.nextInt(9) == 0) {
            play(level, crater(1), SoundEvents.GENERIC_EXPLODE.value(), 3, 0.5f + random.nextFloat() * 0.3f);
        } else if (activity > 0.42f && random.nextInt(24) == 0) {
            play(level, crater(1), SoundEvents.BASALT_BREAK, 4, 0.5f);
        } else if (activity > 0.1f && random.nextInt(90) == 0) {
            play(level, crater(1), SoundEvents.LAVA_POP, 3, 0.6f);
        }
    }

    private void play(Level level, Vec3 local, SoundEvent sound, float loudness, float pitch) {
        float volume = VolcanoConfig.VOLUME.get().floatValue() * loudness;
        if (volume > 0) {
            Vec3 at = local.add(Vec3.atLowerCornerOf(core.getBlockPos()));
            level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false);
        }
    }

    private void particles(Level level) {
        CoreBlockEntity.Eruption eruption = core.eruption();
        if (eruption == null) {
            return;
        }
        long age = level.getGameTime() - eruption.start();
        if (age < 0 || age > ERUPTION_TICKS) {
            return;
        }
        for (Bomb bomb : eruption.bombs()) {
            if (bomb.caught() && bomb.landing() == age) {
                splash(level, bomb.target());
            }
        }
        // Asche rieselt auf die Insel.
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        if (VolcanoConfig.SHOW_SMOKE.get() && eye.distanceToSqr(Vec3.atCenterOf(core.getBlockPos())) < 64 * 64) {
            RandomSource random = level.random;
            for (int i = 0; i < 6; i++) {
                level.addParticle(random.nextInt(4) == 0 ? ParticleTypes.FALLING_LAVA : ParticleTypes.WHITE_ASH, eye.x + random.nextGaussian() * 12,
                        eye.y + 4 + random.nextDouble() * 8, eye.z + random.nextGaussian() * 12, 0, 0, 0);
            }
        }
    }

    private void splash(Level level, BlockPos bowl) {
        RandomSource random = level.random;
        for (int i = 0; i < 10; i++) {
            level.addParticle(ParticleTypes.LAVA, bowl.getX() + 0.5, bowl.getY() + 0.9, bowl.getZ() + 0.5, 0, 0, 0);
            level.addParticle(ParticleTypes.FLAME, bowl.getX() + 0.5, bowl.getY() + 0.9, bowl.getZ() + 0.5, random.nextGaussian() * 0.06,
                    0.08 + random.nextDouble() * 0.12, random.nextGaussian() * 0.06);
        }
        float volume = VolcanoConfig.VOLUME.get().floatValue();
        if (volume > 0) {
            level.playLocalSound(bowl, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, volume, 0.8f + random.nextFloat() * 0.4f, false);
        }
    }

    /** Stärke des Bebens an dieser Stelle, 0 bis 1. */
    static float shakeAt(Vec3 eye) {
        float strongest = 0;
        for (VolcanoView view : VIEWS.values()) {
            float force = Mth.clamp((view.activity - 0.45f) * 1.8f, 0, 1);
            CoreBlockEntity.Eruption eruption = view.core.eruption();
            if (eruption != null && eruption.collapse()) {
                force *= 1.8f;
            }
            double distance = eye.distanceTo(Vec3.atCenterOf(view.core.getBlockPos()));
            strongest = Math.max(strongest, force * (float) Mth.clamp(1.4 - distance / 80, 0, 1));
        }
        return strongest;
    }

    // ---------------------------------------------------------------- Werte

    VolcanoMesh mesh() {
        return mesh;
    }

    boolean cold() {
        return shownCold;
    }

    float scale(float partialTick) {
        return Mth.lerp(partialTick, lastScale, scale);
    }

    float activity(float partialTick) {
        return Mth.lerp(partialTick, lastActivity, activity);
    }

    Vec3 base(float partialTick) {
        return lastBase.lerp(base, partialTick);
    }

    /** Mitte der Lava im Krater. */
    Vec3 crater(float partialTick) {
        return base(partialTick).add(0, mesh.lavaLevel * scale(partialTick), 0);
    }

    double layersShown() {
        return shownLayers.size();
    }

    double plumeHeight() {
        return 16 + VolcanoMath.height(shownLayers.size()) * 1.3;
    }
}
