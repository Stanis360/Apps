package io.github.stanis360.weltenbaum.client;

import io.github.stanis360.weltenbaum.ModContent;
import io.github.stanis360.weltenbaum.block.TreeLeavesBlock;
import io.github.stanis360.weltenbaum.logic.Sort;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Frucht auf dem Flug zum Erntekorb, umschwirrt von Funken. */
public final class FruitFlightParticle extends TextureSheetParticle {
    private final Vec3 from;
    private final Vec3 via;
    private final Vec3 to;
    private final int color;

    private FruitFlightParticle(ClientLevel level, Vec3 from, Vec3 to, Sort sort) {
        super(level, from.x, from.y, from.z);
        this.from = from;
        this.to = to;
        color = sort.color;
        // Erst ein Stück vom Baum weg, dann im Bogen hinunter.
        double side = (random.nextDouble() - 0.5) * 6;
        via = new Vec3((from.x + to.x) / 2 + side, Math.max(from.y, to.y) + 1.5, (from.z + to.z) / 2 - side);
        setSprite(Minecraft.getInstance().getItemRenderer().getItemModelShaper()
                .getItemModel(ModContent.FRUIT_ITEMS.get(sort).toStack()).getParticleIcon());
        quadSize = 0.22f;
        lifetime = (int) Math.max(24, from.distanceTo(to) * 1.6);
        hasPhysics = false;
    }

    public static void spawn(BlockPos from, BlockPos to, Sort sort) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            Minecraft.getInstance().particleEngine.add(new FruitFlightParticle(level, Vec3.atCenterOf(from), Vec3.atCenterOf(to).add(0, 0.3, 0), sort));
        }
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
        double t = age / (double) lifetime;
        t = t * t * (3 - 2 * t);
        Vec3 pos = from.scale((1 - t) * (1 - t)).add(via.scale(2 * t * (1 - t))).add(to.scale(t * t));
        setPos(pos.x, pos.y + Math.sin(age * 0.5) * 0.08, pos.z);
        if (age % 3 == 0) {
            level.addParticle(TreeLeavesBlock.glimmer(color), x + (random.nextDouble() - 0.5) * 0.5, y + (random.nextDouble() - 0.5) * 0.5,
                    z + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
        }
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.TERRAIN_SHEET;
    }
}
