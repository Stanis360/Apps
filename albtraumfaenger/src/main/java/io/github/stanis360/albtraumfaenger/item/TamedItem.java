package io.github.stanis360.albtraumfaenger.item;

import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Ein gezähmter Albtraum zum Mitnehmen. */
public final class TamedItem extends Item {
    public TamedItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Nightmare nightmare = stack.get(ModContent.NIGHTMARE.get());
        return nightmare == null ? super.getName(stack) : Component.translatable("item.albtraumfaenger.tamed.named", nightmare.title());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Nightmare nightmare = stack.get(ModContent.NIGHTMARE.get());
        if (nightmare != null) {
            lines.add(Component.translatable("gui.albtraumfaenger.depth", nightmare.depth()).withStyle(ChatFormatting.LIGHT_PURPLE));
            for (Fear fear : nightmare.fears()) {
                lines.add(Component.translatable("job.albtraumfaenger." + fear.key()).withStyle(s -> s.withColor(fear.glow)));
            }
        }
        lines.add(Component.translatable("item.albtraumfaenger.tamed.hint").withStyle(ChatFormatting.GRAY));
    }
}
