package io.github.stanis360.himmelsfluegel.wings;

import io.github.stanis360.himmelsfluegel.Content;
import io.github.stanis360.himmelsfluegel.logic.WingMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Die Flügel als Gegenstand. Rechtsklick setzt sie auf den Rücken, dort liegen sie in keinem Rüstungsplatz. */
public final class WingItem extends Item {
    public WingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSpectator()) {
            return InteractionResultHolder.pass(held);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.success(held);
        }
        Content.freeOldJetpack(held);
        Wings before = Wings.of(player);
        Growth.wear(player, Wings.of(held));
        return InteractionResultHolder.consume(before.worn() ? before.toStack() : ItemStack.EMPTY);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide) {
            Content.freeOldJetpack(stack);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Wings wings = Wings.of(stack);
        lines.add(Component.translatable("tooltip.himmelsfluegel.stage", wings.stage(), Component.translatable("gui.himmelsfluegel.stage." + wings.stage())).withStyle(ChatFormatting.GOLD));
        if (wings.stage() < WingMath.STAGES) {
            lines.add(Component.translatable("tooltip.himmelsfluegel.flown", Growth.length(wings.metres()), Growth.length(WingMath.metresNeeded(wings.stage()))).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("tooltip.himmelsfluegel.wear").withStyle(ChatFormatting.GRAY));
    }
}
