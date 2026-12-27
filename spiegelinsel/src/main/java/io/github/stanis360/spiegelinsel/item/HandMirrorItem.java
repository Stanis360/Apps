package io.github.stanis360.spiegelinsel.item;

import io.github.stanis360.spiegelinsel.ModContent;
import io.github.stanis360.spiegelinsel.block.MirrorBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Merkt sich einen Spiegelkern und bringt einen von überall dorthin zurück. */
public final class HandMirrorItem extends Item {
    private static final int COOLDOWN = 200;

    public HandMirrorItem(Properties properties) {
        super(properties);
    }

    /** Vor dem Block selbst, sonst öffnet sich dessen Menü. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.getBlockState(context.getClickedPos()).is(ModContent.MIRROR)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && context.getPlayer() != null) {
            stack.set(ModContent.HOME.get(), GlobalPos.of(level.dimension(), context.getClickedPos()));
            level.playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.4f);
            context.getPlayer().displayClientMessage(Component.translatable("message.spiegelinsel.bound"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        GlobalPos home = stack.get(ModContent.HOME.get());
        if (home == null) {
            player.displayClientMessage(Component.translatable("message.spiegelinsel.unbound"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer traveller) {
            ServerLevel target = traveller.server.getLevel(home.dimension());
            // Lädt den Chunk, falls gerade niemand dort ist.
            boolean there = target != null && target.getBlockState(home.pos()).is(ModContent.MIRROR);
            Vec3 spot = there ? MirrorBlockEntity.safeSpot(target, home.pos()) : null;
            if (spot == null) {
                player.displayClientMessage(Component.translatable("message.spiegelinsel." + (there ? "blocked" : "gone")), true);
                return InteractionResultHolder.fail(stack);
            }
            traveller.stopRiding();
            traveller.changeDimension(new DimensionTransition(target, spot, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING));
            traveller.resetFallDistance();
            target.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1, spot.z, 40, 0.4, 0.8, 0.4, 0.05);
            target.playSound(null, home.pos(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 1);
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GlobalPos home = stack.get(ModContent.HOME.get());
        lines.add(home == null
                ? Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY)
                : Component.translatable(getDescriptionId() + ".bound", home.pos().toShortString()).withStyle(ChatFormatting.AQUA));
    }
}
