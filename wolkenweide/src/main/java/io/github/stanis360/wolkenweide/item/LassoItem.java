package io.github.stanis360.wolkenweide.item;

import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.animal.Species;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Packt ein Tier in ein Wölkchen, das man tragen kann. */
public final class LassoItem extends HintItem {
    public LassoItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        Species species = Species.of(target.getType());
        if (species == null || !target.isAlive()) {
            return InteractionResult.PASS;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        if (target.hasCustomName()) {
            player.displayClientMessage(Component.translatable("message.wolkenweide.named", target.getName()), true);
            return InteractionResult.CONSUME;
        }
        if (target instanceof Mob mob && mob.isLeashed()) {
            mob.dropLeash(true, true);
        }
        target.stopRiding();
        target.ejectPassengers();
        level.sendParticles(ParticleTypes.CLOUD, target.getX(), target.getY(0.5), target.getZ(), 14, 0.3, 0.3, 0.3, 0.03);
        level.playSound(null, target.blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 1, 1.4f);
        target.discard();
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        ItemHandlerHelper.giveItemToPlayer(player, ModContent.animal(species));
        return InteractionResult.CONSUME;
    }
}
