package io.github.stanis360.inselfang.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Zielt auf treibende Inseln. Welche getroffen ist, weiß nur der Client, darum schießt er selbst los. */
public final class HarpoonItem extends HintItem {
    /** Wird auf der Spielerseite gesetzt. */
    public static Runnable shoot = () -> { };

    public HarpoonItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            shoot.run();
        }
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.success(stack);
    }
}
