package io.github.stanis360.sternengiesserei.item;

import io.github.stanis360.sternengiesserei.logic.Metal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Die Gaben der Legierungen: Glut schmilzt, Sternenstahl heilt nachts, Kometengold gräbt breit, Nova kann mehr als alle. */
public final class Gifts {
    private static boolean digging;

    private Gifts() {}

    /** Glutkupfer: Abgebautes kommt schon geschmolzen heraus. Holz bleibt Holz. */
    public static void smeltDrops(BlockDropsEvent event) {
        if (!(event.getTool().getItem() instanceof AlloyTools.Alloyed tool) || tool.metal() != Metal.EMBER_COPPER || event.getState().is(BlockTags.LOGS)) {
            return;
        }
        ServerLevel level = event.getLevel();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            var input = new SingleRecipeInput(stack);
            level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).ifPresent(recipe -> {
                ItemStack result = recipe.value().assemble(input, level.registryAccess());
                if (!result.isEmpty()) {
                    drop.setItem(result.copyWithCount(Math.min(result.getMaxStackSize(), result.getCount() * stack.getCount())));
                    BlockPos pos = event.getPos();
                    level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.01);
                }
            });
        }
    }

    /** Kometengold und Nova: 3 x 3 auf einmal, beim Schleichen nur ein Block. */
    public static void digWide(BlockEvent.BreakEvent event) {
        if (digging || !(event.getPlayer() instanceof ServerPlayer player) || player.isShiftKeyDown() || player.isCreative()) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof AlloyTools.Alloyed tool) || tool instanceof AlloyTools.Sword
                || tool.metal() != Metal.COMET_GOLD && tool.metal() != Metal.NOVA || !held.isCorrectToolForDrops(event.getState())) {
            return;
        }
        Level level = player.level();
        BlockPos center = event.getPos();
        HitResult hit = player.pick(player.blockInteractionRange() + 1, 1, false);
        Direction face = hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK ? block.getDirection() : Direction.getNearest(player.getLookAngle());
        float hardness = event.getState().getDestroySpeed(level, center);
        digging = true;
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    BlockPos pos = switch (face.getAxis()) {
                        case X -> center.offset(0, a, b);
                        case Y -> center.offset(a, 0, b);
                        case Z -> center.offset(a, b, 0);
                    };
                    BlockState state = level.getBlockState(pos);
                    float speed = state.getDestroySpeed(level, pos);
                    // Maschinen und deutlich Härteres daneben bleiben stehen.
                    if (!pos.equals(center) && !state.isAir() && !state.hasBlockEntity() && speed >= 0 && speed <= hardness + 2 && held.isCorrectToolForDrops(state)
                            && player.getMainHandItem() == held) {
                        player.gameMode.destroyBlock(pos);
                    }
                }
            }
        } finally {
            digging = false;
        }
    }

    /** Sternenstahl: heilt unter freiem Nachthimmel. */
    static void mend(Metal metal, ItemStack stack, Level level, Entity holder) {
        if (metal == Metal.STAR_STEEL && !level.isClientSide && stack.isDamaged() && level.getGameTime() % 20 == 0 && isNight(level)
                && level.canSeeSky(holder.blockPosition())) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 4));
        }
    }

    private static boolean isNight(Level level) {
        long time = level.getDayTime() % 24000;
        return time > 13000 && time < 23000;
    }

    static float nightBonus(Metal metal, Level level) {
        return (metal == Metal.STAR_STEEL || metal == Metal.NOVA) && isNight(level) ? 4 : 0;
    }

    static void strike(Metal metal, LivingEntity target, LivingEntity attacker) {
        if (metal == Metal.EMBER_COPPER || metal == Metal.NOVA) {
            target.igniteForSeconds(5);
        }
        if ((metal == Metal.COMET_GOLD || metal == Metal.NOVA) && attacker instanceof Player player && target.level() instanceof ServerLevel level) {
            // Einschlag: trifft auch alle Monster daneben.
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2.5))) {
                if (near != target && near instanceof Enemy && near.isAlive()) {
                    near.hurt(level.damageSources().playerAttack(player), metal == Metal.NOVA ? 9 : 6);
                }
            }
            level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.5), target.getZ(), 14, 0.6, 0.3, 0.6, 0.08);
            level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.8f, 1.5f);
        }
    }
}
