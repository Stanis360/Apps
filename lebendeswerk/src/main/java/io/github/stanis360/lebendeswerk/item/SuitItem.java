package io.github.stanis360.lebendeswerk.item;

import io.github.stanis360.lebendeswerk.logic.Graft;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Ein Teil des lebenden Anzugs. Geht nie kaputt, ohne Strom ist es gewöhnliche Rüstung. */
public final class SuitItem extends ArmorItem implements Living {
    public SuitItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties.stacksTo(1).fireResistant());
    }

    @Override
    public Graft.Part part() {
        return switch (type) {
            case HELMET -> Graft.Part.HEAD;
            case CHESTPLATE, BODY -> Graft.Part.CHEST;
            case LEGGINGS -> Graft.Part.LEGS;
            case BOOTS -> Graft.Part.FEET;
        };
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
        return Living.click(stack, carried, slot, action, player);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Living.bar(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFF8038;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Living.describe(stack, lines);
    }
}
