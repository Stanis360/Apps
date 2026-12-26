package io.github.stanis360.lagerkrake.item;

import io.github.stanis360.lagerkrake.KrakenContent;
import io.github.stanis360.lagerkrake.block.KrakenBlockEntity;
import io.github.stanis360.lagerkrake.block.Krakens;
import io.github.stanis360.lagerkrake.store.Chests;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Damit zeigst du der Krake, in welche Kiste sie greifen soll. */
public final class PointerItem extends Item {
    public PointerItem(Properties properties) {
        super(properties);
    }

    /** Vor dem Block dran, sonst ginge die Kiste auf. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null || level.getBlockEntity(pos) == null) {
            return InteractionResult.PASS;
        }
        boolean kraken = level.getBlockEntity(pos) instanceof KrakenBlockEntity;
        if (!kraken && Chests.open(level, pos) == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (kraken) {
                stack.set(KrakenContent.BOUND, GlobalPos.of(level.dimension(), pos));
                player.displayClientMessage(Component.translatable("message.lagerkrake.bound"), true);
            } else {
                KrakenBlockEntity target = find(stack, level, pos);
                player.displayClientMessage(target == null ? Component.translatable("message.lagerkrake.no_kraken") : target.point(pos), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    private static KrakenBlockEntity find(ItemStack stack, Level level, BlockPos pos) {
        GlobalPos bound = stack.get(KrakenContent.BOUND);
        if (bound != null && bound.dimension() == level.dimension() && level.isLoaded(bound.pos())
                && level.getBlockEntity(bound.pos()) instanceof KrakenBlockEntity kraken && kraken.reaches(pos)) {
            return kraken;
        }
        return Krakens.nearest(level, pos);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.lagerkrake.pointer").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.lagerkrake.pointer.again").withStyle(ChatFormatting.GRAY));
    }
}
