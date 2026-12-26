package io.github.stanis360.lebendeswerk.item;

import io.github.stanis360.lebendeswerk.logic.Graft;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Ein Modul. Rechtsklick setzt es in den getragenen Anzug ein. */
public final class GraftItem extends Item {
    public final Graft graft;

    public GraftItem(Graft graft, Properties properties) {
        super(properties.stacksTo(16));
        this.graft = graft;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack target = player.getItemBySlot(slot);
            if (target != held && Living.is(target) && graft.fits(Living.part(target)) && Living.installed(target, graft) < graft.max) {
                if (!level.isClientSide) {
                    Living.install(target, graft, player);
                    player.displayClientMessage(Component.translatable("gui.lebendeswerk.installed", Living.name(graft, Living.installed(target, graft)), target.getHoverName()), true);
                    held.shrink(1);
                }
                return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
            }
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("gui.lebendeswerk.no_fit").withStyle(ChatFormatting.RED), true);
        }
        return InteractionResultHolder.fail(held);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("graft.lebendeswerk." + graft.id()).withStyle(ChatFormatting.GRAY));
        MutableComponent fits = Component.empty();
        for (Graft.Part part : Graft.Part.values()) {
            if (graft.fits(part)) {
                fits.append(fits.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("part.lebendeswerk." + part.name().toLowerCase(java.util.Locale.ROOT)));
            }
        }
        lines.add(Component.translatable("gui.lebendeswerk.fits", fits, graft.max).withStyle(ChatFormatting.GOLD));
    }
}
