package io.github.stanis360.waldriese.item;

import io.github.stanis360.waldriese.Upgrade;
import io.github.stanis360.waldriese.logic.GiantMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class UpgradeItem extends Item {
    public final Upgrade upgrade;

    public UpgradeItem(Upgrade upgrade, Properties properties) {
        super(properties);
        this.upgrade = upgrade;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.waldriese.upgrade", GiantMath.MAX_UPGRADE).withStyle(ChatFormatting.DARK_GRAY));
    }
}
