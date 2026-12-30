package io.github.stanis360.stahlhimmel.item;

import io.github.stanis360.stahlhimmel.block.Machine;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/** Weltchip: einmal in eine Maschine gesteckt, bleibt er darin. */
public final class ChipItem extends HintItem {
    public ChipItem(Properties properties) {
        super(properties);
    }

    /** Vor dem Block an der Reihe, sonst ginge das Menü auf. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Machine machine = context.getLevel().isClientSide ? null : Machine.at(context.getLevel(), context.getClickedPos());
        if (context.getLevel().isClientSide) {
            return context.getLevel().getBlockEntity(context.getClickedPos()) instanceof Machine ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (machine == null) {
            return InteractionResult.PASS;
        }
        boolean fits = machine.chip();
        if (fits && context.getPlayer() != null && !context.getPlayer().isCreative()) {
            stack.shrink(1);
        }
        if (context.getPlayer() != null) {
            context.getPlayer().displayClientMessage(Component.translatable(fits ? "message.stahlhimmel.chip" : "message.stahlhimmel.chip.no", machine.getDisplayName()), true);
        }
        return InteractionResult.CONSUME;
    }
}
