package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.Config;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Die Sternbilder als Zauber aus dem Stab. */
public final class Casting {
    private static final double REACH = 48;
    /** So weit weg entsteht eine Insel, wenn der Spieler ins Leere schaut. */
    private static final double ISLET_DISTANCE = 24;
    private static final int BLESSING_TICKS = 6000;
    private static final double CHAIN_JUMP = 9;

    private Casting() {}

    public static int cooldown(Shape shape) {
        return shape == Shape.CHAIN ? 6 : 20;
    }

    /** @return null wenn der Zauber gewirkt hat, sonst der Name der Meldung */
    @Nullable
    public static String cast(ServerLevel level, Player player, Constellation constellation, int spellLevel) {
        StarColor color = constellation.color();
        BlockHitResult block = block(level, player);
        boolean hitBlock = block.getType() != HitResult.Type.MISS;
        String problem = switch (constellation.shape()) {
            case TRIANGLE -> bless(level, player, color, spellLevel);
            case RING -> hitBlock ? weave(level, block.getLocation(), color, spellLevel) : "no_target";
            case CROWN -> hitBlock ? meteors(level, player, block.getLocation(), color, spellLevel) : "no_target";
            case HOURGLASS -> hitBlock ? hurry(level, block.getBlockPos(), color, spellLevel) : "no_target";
            case CHAIN -> lightning(level, player, block, color, spellLevel, constellation.stars().size());
            case KITE -> islet(level, player, block, color, spellLevel);
        };
        if (problem == null) {
            level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.PLAYERS, 0.7f, 1.3f);
        }
        return problem;
    }

    private static BlockHitResult block(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        return level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    private static Vec3 wandTip(Player player) {
        return player.getEyePosition().add(player.getLookAngle().scale(0.8)).add(0, -0.25, 0);
    }

    private static String bless(ServerLevel level, Player player, StarColor color, int spellLevel) {
        Blessing.give(player, color, spellLevel, BLESSING_TICKS);
        for (Player other : level.getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(8), p -> p != player)) {
            Blessing.give(other, color, spellLevel, BLESSING_TICKS);
        }
        FxPayload.send(level, FxPayload.Kind.NOVA, color, player.position(), player.position().add(0, 0.2, 0), 20);
        return null;
    }

    private static String weave(ServerLevel level, Vec3 at, StarColor color, int spellLevel) {
        int left = (int) Math.min(4096, 16 * Math.pow(1.6, spellLevel - 1));
        boolean any = false;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(4))) {
            Weaving.Result result = Weaving.find(level, entity.getItem(), color, spellLevel);
            int times = result == null ? 0 : Math.min(Math.max(1, left / result.effort()), entity.getItem().getCount() / result.count());
            if (times == 0 || left <= 0) {
                continue;
            }
            any = true;
            left -= times * result.effort();
            entity.setItem(entity.getItem().copyWithCount(entity.getItem().getCount() - times * result.count()));
            drop(level, entity.position(), result.stack(), times * result.stack().getCount());
        }
        if (!any) {
            return "no_items";
        }
        FxPayload.send(level, FxPayload.Kind.NOVA, color, at, at.add(0, 0.2, 0), 20);
        return null;
    }

    private static void drop(ServerLevel level, Vec3 at, ItemStack stack, int count) {
        while (count > 0) {
            int part = Math.min(count, stack.getMaxStackSize());
            level.addFreshEntity(new ItemEntity(level, at.x, at.y + 0.2, at.z, stack.copyWithCount(part)));
            count -= part;
        }
    }

    private static String meteors(ServerLevel level, Player player, Vec3 at, StarColor color, int spellLevel) {
        int meteors = 6 + spellLevel;
        int fall = 14;
        Tasks.run(meteors * 4, tick -> {
            if (tick % 4 != 0) {
                return;
            }
            Vec3 target = at.add(level.random.nextGaussian() * 2.5, 0, level.random.nextGaussian() * 2.5);
            Vec3 from = target.add(level.random.nextGaussian() * 5 - 10, 32, level.random.nextGaussian() * 5);
            FxPayload.send(level, FxPayload.Kind.STAR, color, from, target, fall);
            Tasks.later(fall, () -> impact(level, player, target, color, spellLevel));
        });
        return null;
    }

    private static void impact(ServerLevel level, Player player, Vec3 at, StarColor color, int spellLevel) {
        FxPayload.send(level, FxPayload.Kind.NOVA, color, at, at.add(0, 0.2, 0), 10);
        level.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2f, 0.7f + level.random.nextFloat() * 0.4f);
        for (LivingEntity enemy : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(3), Zap::isEnemy)) {
            enemy.hurt(level.damageSources().indirectMagic(player, player), StarMath.zapDamage(spellLevel) * 1.5f);
        }
        for (ItemStack stack : Rain.roll(level, color, spellLevel)) {
            drop(level, at, stack, stack.getCount() * (1 + spellLevel / 2));
        }
    }

    private static String hurry(ServerLevel level, BlockPos at, StarColor color, int spellLevel) {
        Accelerator accelerator = new Accelerator(color, at, 3).scanAll(level);
        if (color != StarColor.BLUE && accelerator.targets() == 0) {
            return "nothing_to_speed_up";
        }
        double extra = Config.MAX_EXTRA_TICKS.get() == 0 ? 0 : 10 + spellLevel * 4;
        // Zehn Sekunden Zeitraffer. Pflanzen und Kristalle brauchen mehr Schub als Maschinen.
        boolean machines = color == StarColor.RED || color == StarColor.GOLD || color == StarColor.VIOLET;
        Tasks.run(200, tick -> {
            accelerator.run(level, machines ? extra : extra * 3, 1);
            if (tick % 20 == 0) {
                FxPayload.send(level, FxPayload.Kind.NOVA, color, Vec3.atCenterOf(at), Vec3.atCenterOf(at), 18);
            }
        });
        return null;
    }

    private static String lightning(ServerLevel level, Player player, BlockHitResult block, StarColor color, int spellLevel, int jumps) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = block.getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(1.5),
                e -> e instanceof LivingEntity living && living.isAlive() && !e.isSpectator() && !(e instanceof Player), 0.6f);
        Vec3 from = wandTip(player);
        if (hit == null || !(hit.getEntity() instanceof LivingEntity first)) {
            FxPayload.send(level, FxPayload.Kind.BOLT, color, from, end, 6);
            return null;
        }
        List<Entity> done = new ArrayList<>();
        LivingEntity target = first;
        for (int i = 0; i < jumps && target != null; i++) {
            done.add(target);
            Zap.hit(level, from, target, color, spellLevel, player, stack -> {
                ItemStack rest = stack.copy();
                player.getInventory().add(rest);
                return rest;
            });
            from = target.position().add(0, target.getBbHeight() * 0.6, 0);
            Vec3 center = from;
            target = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(CHAIN_JUMP), e -> Zap.isEnemy(e) && !done.contains(e))
                    .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(center))).orElse(null);
        }
        return null;
    }

    private static String islet(ServerLevel level, Player player, BlockHitResult block, StarColor color, int spellLevel) {
        int radius = Math.min(Config.MAX_ISLET_RADIUS.get(), 3 + spellLevel);
        BlockPos top = block.getType() == HitResult.Type.MISS
                ? BlockPos.containing(player.getEyePosition().add(player.getLookAngle().scale(ISLET_DISTANCE)))
                : block.getBlockPos();
        FxPayload.send(level, FxPayload.Kind.BOLT, color, wandTip(player), Vec3.atCenterOf(top), 12);
        Islet.raise(level, player, top, color, radius);
        return null;
    }
}
