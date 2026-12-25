package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.WeatherConfig;
import io.github.stanis360.wetterwerkstatt.block.TrayBlockEntity;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.net.MeteorPayload;
import io.github.stanis360.wetterwerkstatt.net.Send;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Sternschnuppen, die mit Erz im Gepäck auf die Insel fallen. Steht eine Wetterschale im Freien, landen sie darin. */
public final class Meteors {
    public static final int FALL_TICKS = 26;

    private record Falling(BlockPos target, boolean tray, long lands) {}

    private final List<Falling> falling = new ArrayList<>();
    private int wait;

    void tick(ServerLevel level, WeatherCell cell, List<BlockPos> trays) {
        long now = level.getGameTime();
        falling.removeIf(meteor -> {
            if (meteor.lands > now) {
                return false;
            }
            land(level, meteor);
            return true;
        });
        if (--wait > 0) {
            return;
        }
        wait = Math.max(1, (int) (WeatherMath.meteorInterval(cell.grade()) / WeatherConfig.METEORS.get() * (0.7 + level.random.nextDouble() * 0.6)));
        List<BlockPos> open = trays.stream().filter(pos -> level.shouldTickBlocksAt(pos) && level.canSeeSky(pos.above())).toList();
        BlockPos target = open.isEmpty() ? CellEngine.ground(level, cell, 12) : open.get(level.random.nextInt(open.size()));
        if (target != null) {
            falling.add(new Falling(target, !open.isEmpty(), now + FALL_TICKS));
            Vec3 to = Vec3.atBottomCenterOf(target).add(0, open.isEmpty() ? 0 : 0.5, 0);
            Send.to(level.getPlayers(p -> p.distanceToSqr(to) < 160 * 160), new MeteorPayload(to, level.random.nextFloat()));
        }
    }

    private static void land(ServerLevel level, Falling meteor) {
        Vec3 at = Vec3.atBottomCenterOf(meteor.target).add(0, 0.4, 0);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).create(LootContextParamSets.CHEST);
        List<ItemStack> loot = level.getServer().reloadableRegistries().getLootTable(ModContent.METEOR_LOOT).getRandomItems(params);
        for (ItemStack stack : loot) {
            ItemStack rest = meteor.tray && level.getBlockEntity(meteor.target) instanceof TrayBlockEntity tray ? tray.store(stack) : stack;
            if (!rest.isEmpty()) {
                ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, rest);
                item.setDefaultPickUpDelay();
                level.addFreshEntity(item);
            }
        }
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 14, 0.2, 0.1, 0.2, 0.06);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 6, 0.2, 0.1, 0.2, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.WEATHER, 0.9f, 0.7f + level.random.nextFloat() * 0.3f);
        Milestones.reach(level, meteor.target, "meteor");
    }
}
