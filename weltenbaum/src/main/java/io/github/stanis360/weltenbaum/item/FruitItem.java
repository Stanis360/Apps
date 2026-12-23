package io.github.stanis360.weltenbaum.item;

import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.logic.Sort;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Reife Frucht. Rechtsklick öffnet eine, Schleichen und Rechtsklick den ganzen Stapel. */
public final class FruitItem extends Item {
    public final Sort sort;

    public FruitItem(Sort sort, Properties properties) {
        super(properties);
        this.sort = sort;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int count = player.isSecondaryUseActive() ? stack.getCount() : 1;
            List<ItemStack> loot = FruitLoot.INSTANCE.open(sort, count, level.random);
            stack.consume(count, player);
            loot.forEach(drop -> ItemHandlerHelper.giveItemToPlayer(player, drop));
            level.playSound(null, player.blockPosition(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.PLAYERS, 0.8f, 0.8f + level.random.nextFloat() * 0.4f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.weltenbaum.fruit").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.weltenbaum.fruit.all").withStyle(ChatFormatting.DARK_GRAY));
    }
}
