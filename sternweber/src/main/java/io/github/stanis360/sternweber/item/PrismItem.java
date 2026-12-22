package io.github.stanis360.sternweber.item;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.StarMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Das Sternenprisma stärkt einen Webstuhl für immer. */
public final class PrismItem extends Item {
    public PrismItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof LoomBlockEntity loom)) {
            return InteractionResult.PASS;
        }
        if (!context.getLevel().isClientSide && context.getPlayer() != null) {
            boolean added = loom.addPrism();
            if (added) {
                stack.consume(1, context.getPlayer());
                context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 0.8f, 1.5f);
            }
            context.getPlayer().displayClientMessage(Component.translatable(added ? "message.sternweber.prism" : "message.sternweber.prism_full",
                    loom.prisms(), StarMath.MAX_PRISMS).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.sternweber.star_prism.hint", StarMath.MAX_PRISMS).withStyle(ChatFormatting.GRAY));
    }
}
