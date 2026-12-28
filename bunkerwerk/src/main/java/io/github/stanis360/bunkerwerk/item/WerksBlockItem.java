package io.github.stanis360.bunkerwerk.item;

import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.Stufe;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** Zeigt, was das Gerät tut, und seine Ausbaustufe. */
public class WerksBlockItem extends BlockItem {
    public WerksBlockItem(Block b, Properties p) {
        super(b, p);
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.translatable(getDescriptionId() + ".text").withStyle(ChatFormatting.GRAY));
        int n = s.getOrDefault(Register.STUFE.get(), 1);
        if (n > 1) {
            l.add(Component.translatable("text.bunkerwerk.stufe", n, Stufe.gleichzeitig(n)).withColor(Stufe.farbe(n)));
        }
    }
}
