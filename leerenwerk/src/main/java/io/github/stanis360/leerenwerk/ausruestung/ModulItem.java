package io.github.stanis360.leerenwerk.ausruestung;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class ModulItem extends Item {
    private final Modul modul;

    ModulItem(Modul modul, Properties p) {
        super(p);
        this.modul = modul;
    }

    public Modul modul() {
        return modul;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("leerenwerk.modul." + modul.wort()).withStyle(ChatFormatting.GRAY));
        MutableComponent teile = Component.empty();
        for (Modul.Teil t : modul.teile()) {
            teile.append(teile.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable(t.text()));
        }
        text.add(Component.translatable("leerenwerk.modul.passt", teile).withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("leerenwerk.modul.hinweis").withStyle(ChatFormatting.DARK_GRAY));
    }
}
