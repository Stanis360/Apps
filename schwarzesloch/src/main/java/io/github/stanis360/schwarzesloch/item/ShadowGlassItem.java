package io.github.stanis360.schwarzesloch.item;

import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.block.MobLoot;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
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
import org.jetbrains.annotations.Nullable;

/** Rechtsklick auf einen Mob nimmt seinen Schatten mit. Der Mob selbst bleibt am Leben. */
public final class ShadowGlassItem extends HintItem {
    /** Stärkere Mobs müssen erst auf ein Viertel ihres Lebens herunter. */
    private static final double FREE_CATCH_HEALTH = 100;

    public ShadowGlassItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Mob) || !target.isAlive()) {
            return InteractionResult.PASS;
        }
        if (!(player.level() instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        String problem = problem(server, target);
        if (problem != null) {
            player.displayClientMessage(Component.translatable("message.schwarzesloch.catch." + problem, target.getType().getDescription())
                    .withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        ItemStack shadow = ShadowItem.of(BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()), 0);
        player.displayClientMessage(Component.translatable("message.schwarzesloch.catch.done", shadow.getHoverName()), true);
        server.sendParticles(ParticleTypes.SQUID_INK, target.getX(), target.getY(0.5), target.getZ(), 25,
                target.getBbWidth() / 3, target.getBbHeight() / 3, target.getBbWidth() / 3, 0.02);
        server.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 0.5f);
        // Im Kreativmodus ist der Gegenstand in der Hand nur eine Kopie, darum hier nicht hineinschreiben.
        player.getItemInHand(hand).consume(1, player);
        player.getInventory().placeItemBackInInventory(shadow);
        return InteractionResult.CONSUME;
    }

    @Nullable
    private static String problem(ServerLevel server, LivingEntity target) {
        if (target.getType().is(ModContent.NO_SHADOW) || !MobLoot.hasLoot(server, target.getType())) {
            return "no_loot";
        }
        return target.getMaxHealth() > FREE_CATCH_HEALTH && target.getHealth() > target.getMaxHealth() / 4 ? "too_strong" : null;
    }
}
