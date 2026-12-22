package io.github.stanis360.weltenbaum.item;

import io.github.stanis360.weltenbaum.data.Power;
import io.github.stanis360.weltenbaum.data.Powers;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class CrownFruitItem extends Item {
    public final Power power;

    public CrownFruitItem(Power power, Properties properties) {
        super(properties.stacksTo(16).rarity(Rarity.EPIC)
                .food(new FoodProperties.Builder().nutrition(8).saturationModifier(1.2f).alwaysEdible().build()));
        this.power = power;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (Powers.count(player, power) >= power.max) {
            player.displayClientMessage(Component.translatable("message.weltenbaum.power_max"), true);
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof Player player) {
            Powers.grant(player, power);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("power.weltenbaum." + power.id() + ".effect").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.weltenbaum.crown_fruit", power.max).withStyle(ChatFormatting.GRAY));
    }
}
