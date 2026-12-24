package io.github.stanis360.himmelsherz.item;

import io.github.stanis360.himmelsherz.world.Flight;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Das Ziel: ein kleiner Stern. Wer ihn berührt, fliegt für immer, und im Sockel gibt er endlos Strom und Rohstoffe. */
public final class HeartItem extends Item {
    public HeartItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            boolean fresh = Flight.grant(player);
            player.displayClientMessage(Component.translatable(fresh ? "message.himmelsherz.flight" : "message.himmelsherz.flight_known"), true);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8f, 1.4f);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        Treasure.protect(entity);
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.himmelsherz.himmelsherz.hint1").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.himmelsherz.himmelsherz.hint2").withStyle(ChatFormatting.GRAY));
    }
}
