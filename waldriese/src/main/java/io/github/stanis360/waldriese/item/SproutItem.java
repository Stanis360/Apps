package io.github.stanis360.waldriese.item;

import io.github.stanis360.waldriese.block.NestBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Setzling, aus dem ein Riese wird. Kommt per Rechtsklick ins Nest. */
public final class SproutItem extends Item {
    public SproutItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && !context.getLevel().isClientSide && !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof NestBlockEntity)) {
            context.getPlayer().displayClientMessage(Component.translatable("message.waldriese.needs_nest"), true);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.waldriese.giant_sprout.hint1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.waldriese.giant_sprout.hint2").withStyle(ChatFormatting.GRAY));
    }
}
