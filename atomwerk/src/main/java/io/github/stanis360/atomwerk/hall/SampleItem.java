package io.github.stanis360.atomwerk.hall;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Probe eines Elements, das nicht im Ring fließt. */
public final class SampleItem extends Item {
    public final Cell cell;

    public SampleItem(Properties properties, Cell cell) {
        super(properties);
        this.cell = cell;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.atomwerk.probe", cell.label());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("jei.atomwerk.element", cell.symbol, cell.number).withColor(0x9FB4C0));
        tooltip.add(Component.translatable("tooltip.atomwerk.probe", cell.bonus.text(1)).withColor(0x26BEB4));
    }
}
