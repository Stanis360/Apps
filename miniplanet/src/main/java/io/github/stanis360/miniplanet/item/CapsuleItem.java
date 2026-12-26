package io.github.stanis360.miniplanet.item;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class CapsuleItem extends Item {
    public CapsuleItem(Properties properties) {
        super(properties);
    }

    public static boolean isFull(ItemStack stack) {
        return stack.has(ModContent.PLANET_DATA);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isFull(stack);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId() + (isFull(stack) ? ".full" : ""));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        PlanetData data = stack.get(ModContent.PLANET_DATA);
        if (data == null) {
            lines.add(Component.translatable(getDescriptionId() + (PlanetConfig.SPEC.isLoaded() && !PlanetConfig.CAPSULE_NEEDS_NOVA.get() ? ".hint_any" : ".hint")).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.miniplanet.capsule", data.heat(), data.pressure()).withStyle(ChatFormatting.AQUA));
            if (data.mixed()) {
                lines.add(Component.translatable("tooltip.miniplanet.capsule.mixed").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            lines.add(Component.translatable("tooltip.miniplanet.capsule.power", data.richness(), data.nova()).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(getDescriptionId() + ".full.hint").withStyle(ChatFormatting.GRAY));
        }
    }
}
