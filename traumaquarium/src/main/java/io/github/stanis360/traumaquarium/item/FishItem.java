package io.github.stanis360.traumaquarium.item;

import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class FishItem extends Item {
    public final Species species;

    public FishItem(Species species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public static int quality(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(ModContent.QUALITY, 1), 1, ReefMath.MAX_QUALITY);
    }

    /** Ein Satz, der sagt, was die Art bewirkt, zum Beispiel "Feldfrüchte wachsen 40 % schneller". */
    public static Component describe(Species species, double value) {
        return Component.translatable("species.traumaquarium." + species.id() + ".effect", number(species, value));
    }

    /** Kurzfassung für die schmale Liste im Menü. */
    public static Component describeShort(Species species, double value) {
        return Component.translatable("species.traumaquarium." + species.id() + ".short", number(species, value));
    }

    private static String number(Species species, double value) {
        return switch (species) {
            case GREIFKRAKE -> decimal(value);
            case HERZQUALLE -> decimal(value / 2);
            case HONIGKARPFEN -> decimal(value);
            case SPARSEEPFERD -> percent(value / (1 + value));
            case LATERNENFISCH -> percent(Math.min(1, value));
            default -> percent(value);
        };
    }

    private static String percent(double value) {
        return String.valueOf(Math.round(value * 100));
    }

    private static String decimal(double value) {
        String text = String.format(Locale.GERMANY, "%.1f", value);
        return text.endsWith(",0") ? text.substring(0, text.length() - 2) : text;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int quality = quality(stack);
        lines.add(Component.translatable("tooltip.traumaquarium.quality", quality, ReefMath.MAX_QUALITY).withStyle(ChatFormatting.GOLD));
        lines.add(describe(species, ReefMath.effect(species, quality, 0, 0)).copy().withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.traumaquarium.space", species.space(),
                Component.translatable("coral.traumaquarium." + species.coral.id()).withColor(species.coral.rgb)).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return quality(stack) >= ReefMath.MAX_QUALITY || super.isFoil(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    /** Der Balken zeigt die Güte, damit man gute Fische im Inventar sofort erkennt. */
    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * quality(stack) / ReefMath.MAX_QUALITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return quality(stack) >= ReefMath.MAX_QUALITY ? 0xFFD84A : 0x5CD6FF;
    }
}
