package io.github.stanis360.wetterwerkstatt.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Nachschlagewerk mit allen Wettern. */
public final class AlmanacItem extends HintItem {
    /** Von der Spielerseite gesetzt, damit hier kein Bildschirm vorkommt. */
    public static Runnable open = () -> { };

    public AlmanacItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            open.run();
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}
