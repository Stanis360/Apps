package io.github.stanis360.zeitriss.item;

import io.github.stanis360.zeitriss.ModContent;
import io.github.stanis360.zeitriss.logic.RiftMath;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Leer wartet die Spule auf eine Ernte, bespielt wiederholt sie diese im Anker immer wieder. */
public final class SpoolItem extends Item {
    private static final int LINES = 6;

    public SpoolItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        LoopData loop = stack.get(ModContent.LOOP.get());
        return loop == null ? super.getName(stack)
                : Component.translatable("item.zeitriss.loop_spool.recorded", Component.translatable(loop.epoch().toLanguageKey("epoch"))).withColor(loop.color());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        LoopData loop = stack.get(ModContent.LOOP.get());
        return loop != null && loop.layers() >= RiftMath.MAX_LAYERS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        LoopData loop = stack.get(ModContent.LOOP.get());
        if (loop == null) {
            lines.add(Component.translatable("item.zeitriss.loop_spool.hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(Component.translatable("item.zeitriss.loop_spool.layers", loop.layers(), RiftMath.MAX_LAYERS).withStyle(ChatFormatting.GOLD));
        double speed = RiftMath.LOOP_SPEED * 60;
        lines.add(Component.translatable("item.zeitriss.loop_spool.rate", amount(loop.rate() * speed)).withStyle(ChatFormatting.WHITE));
        loop.entries().stream().limit(LINES).forEach(e -> lines.add(Component.translatable("item.zeitriss.loop_spool.entry",
                amount(e.perSecond() * speed), e.item().getDescription()).withStyle(ChatFormatting.GRAY)));
        if (loop.entries().size() > LINES) {
            lines.add(Component.translatable("item.zeitriss.loop_spool.more", loop.entries().size() - LINES).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (loop.layers() < RiftMath.MAX_LAYERS) {
            lines.add(Component.translatable("item.zeitriss.loop_spool.stack").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static String amount(double value) {
        return String.format(Locale.GERMANY, value < 10 ? "%.1f" : "%,.0f", value);
    }
}
