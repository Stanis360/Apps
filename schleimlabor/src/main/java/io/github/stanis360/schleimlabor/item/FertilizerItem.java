package io.github.stanis360.schleimlabor.item;

import io.github.stanis360.schleimlabor.block.Gardening;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Dünger wirkt auf 3 x 3 Blöcke zugleich. */
public final class FertilizerItem extends Item {
    public FertilizerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        // Ein Klick auf den Acker meint die Pflanze darüber.
        BlockPos center = context.getClickedPos();
        boolean grown = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 1, 1))) {
            grown |= Gardening.grow(level, pos.immutable());
        }
        if (!grown) {
            return InteractionResult.PASS;
        }
        context.getItemInHand().consume(1, context.getPlayer());
        level.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1, 1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.schleimlabor.fertilizer.hint").withStyle(ChatFormatting.GRAY));
    }
}
