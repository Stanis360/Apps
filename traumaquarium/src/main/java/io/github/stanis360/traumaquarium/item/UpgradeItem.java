package io.github.stanis360.traumaquarium.item;

import io.github.stanis360.traumaquarium.logic.ReefMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Herzmuschel: hebt ein Riffherz auf die nächste Stufe. */
public final class UpgradeItem extends Item {
    public final int tier;

    public UpgradeItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.traumaquarium.heart_shell.hint", tier - 1).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.traumaquarium.heart_shell.gain", ReefMath.maxPlaces(tier), ReefMath.reach(tier, 0)).withStyle(ChatFormatting.AQUA));
    }
}
