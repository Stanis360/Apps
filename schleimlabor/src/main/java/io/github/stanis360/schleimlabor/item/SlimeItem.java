package io.github.stanis360.schleimlabor.item;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.Species;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Ein Schleim zum Mitnehmen. */
public final class SlimeItem extends Item {
    public final Species species;

    public SlimeItem(Species species, Properties properties) {
        super(properties.stacksTo(1));
        this.species = species;
    }

    @Nullable
    public static Species species(ItemStack stack) {
        return stack.getItem() instanceof SlimeItem item ? item.species : null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return Content.genes(stack).pure();
    }

    /** Ein Schleim ist ein Lebewesen und kein Werkzeug, auch wenn andere Mods Verzauberungen für alles mitbringen. */
    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Genes genes = Content.genes(stack);
        lines.add(Component.translatable("species.schleimlabor." + species.id() + ".job").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.schleimlabor.size", Component.translatable("size.schleimlabor." + genes.size())).withStyle(ChatFormatting.AQUA));
        if (genes.pure()) {
            lines.add(Component.translatable("tooltip.schleimlabor.pure").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            lines.add(Component.translatable("tooltip.schleimlabor.genes", genes.tempo(), genes.yield(), genes.thrift()).withStyle(ChatFormatting.GREEN));
        }
    }
}
