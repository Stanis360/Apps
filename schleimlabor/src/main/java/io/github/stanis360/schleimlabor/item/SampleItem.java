package io.github.stanis360.schleimlabor.item;

import io.github.stanis360.schleimlabor.logic.Species;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Eine Petrischale mit Probe. Im Schleimglas schlüpft daraus ein Schleim. */
public final class SampleItem extends Item {
    public final Species species;

    public SampleItem(Species species, Properties properties) {
        super(properties.stacksTo(16));
        this.species = species;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.schleimlabor.sample").withStyle(ChatFormatting.GRAY));
    }
}
