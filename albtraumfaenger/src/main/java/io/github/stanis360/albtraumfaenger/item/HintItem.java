package io.github.stanis360.albtraumfaenger.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Gegenstand mit einer Zeile, die sagt, wofür er gut ist. */
public final class HintItem extends Item {
    @Nullable
    private final String hint;
    private final Object[] args;

    public HintItem(Properties properties) {
        this(null, properties);
    }

    /** @param hint Übersetzungsschlüssel, {@code null} für den eigenen Namen mit „.hint“ */
    public HintItem(@Nullable String hint, Properties properties, Object... args) {
        super(properties);
        this.hint = hint;
        this.args = args;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(hint == null ? getDescriptionId() + ".hint" : hint, args).withStyle(ChatFormatting.GRAY));
    }
}
