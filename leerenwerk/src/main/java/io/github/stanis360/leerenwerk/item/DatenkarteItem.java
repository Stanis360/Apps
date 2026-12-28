package io.github.stanis360.leerenwerk.item;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Schleichen und klicken kopiert die Einstellungen einer Maschine, klicken überträgt sie. */
public final class DatenkarteItem extends Item {
    public DatenkarteItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof MaschinenBE be)) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (ctx.isSecondaryUseActive()) {
            stack.set(Register.EINSTELLUNGEN.get(), be.einstellungen());
            ctx.getPlayer().displayClientMessage(Component.translatable("leerenwerk.karte.kopiert", be.getDisplayName()), true);
        } else {
            CompoundTag t = stack.get(Register.EINSTELLUNGEN.get());
            if (t == null) {
                ctx.getPlayer().displayClientMessage(Component.translatable("leerenwerk.karte.leer"), true);
                return InteractionResult.FAIL;
            }
            be.einstellen(t);
            ctx.getPlayer().displayClientMessage(Component.translatable(t.getString("maschine").equals(be.art().id()) ? "leerenwerk.karte.alles" : "leerenwerk.karte.seiten"), true);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        CompoundTag t = stack.get(Register.EINSTELLUNGEN.get());
        text.add((t == null ? Component.translatable("leerenwerk.karte.leer") : Component.translatable("leerenwerk.karte.von", Component.translatable("block.leerenwerk." + t.getString("maschine")))).withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("leerenwerk.karte.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
