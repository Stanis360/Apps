package io.github.stanis360.wurmloch.item;

import io.github.stanis360.wurmloch.data.Worlds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Bestimmt, in welche Welt der Bagger greift. */
public final class LensItem extends HintItem {
    public final Worlds.Lens lens;

    public LensItem(Worlds.Lens lens, Properties properties) {
        super(properties);
        this.lens = lens;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        for (Worlds.Find find : lens.available()) {
            lines.add(Component.literal(" ").append(find.goods().stack().getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
