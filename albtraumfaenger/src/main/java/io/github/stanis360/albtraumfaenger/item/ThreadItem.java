package io.github.stanis360.albtraumfaenger.item;

import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.block.CushionBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;

/** Traumfaden: erst das Ziel anklicken, dann das Kissen mit dem Träger. */
public final class ThreadItem extends Item {
    public ThreadItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.getBlockEntity(pos) instanceof CushionBlockEntity cushion) {
            GlobalPos target = stack.get(ModContent.TARGET.get());
            if (!level.isClientSide) {
                boolean same = target != null && target.dimension() == level.dimension();
                cushion.setTarget(same ? target.pos() : null);
                player.displayClientMessage(same ? Component.translatable("message.albtraumfaenger.linked", target.pos().toShortString())
                        : Component.translatable("message.albtraumfaenger.no_target"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getCapability(Capabilities.ItemHandler.BLOCK, pos, context.getClickedFace()) == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            stack.set(ModContent.TARGET.get(), GlobalPos.of(level.dimension(), pos));
            player.displayClientMessage(Component.translatable("message.albtraumfaenger.target", pos.toShortString()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        GlobalPos target = stack.get(ModContent.TARGET.get());
        if (target != null) {
            lines.add(Component.translatable("message.albtraumfaenger.target", target.pos().toShortString()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
