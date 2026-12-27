package io.github.stanis360.lebendeswerk.item;

import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.Style;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

/** Der Grundstein. Ein abgebauter behält alles, was im Werk steckt, und braucht beim Aufstellen wieder so viel Platz. */
public final class NestItem extends BlockItem {
    public NestItem(Block block, Properties properties) {
        super(block, properties);
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.BLOCK_ENTITY_DATA, CustomData.EMPTY).copyTag();
    }

    /** Wo das Werk stünde, wenn man das Nest hier hinstellt. */
    public static Body body(BlockPlaceContext context) {
        CompoundTag tag = data(context.getItemInHand());
        return new Body(context.getClickedPos(), context.getHorizontalDirection(), Plan.of(Math.clamp(tag.getInt("stage"), 1, WorkMath.MAX_STAGE), Style.of(tag.getString("style")), Map.of(), tag.getBoolean("wing"), true));
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Body body = body(context);
        BlockPos wall = context.canPlace() ? NestBlockEntity.blocked(context.getLevel(), body, null) : null;
        if (wall != null) {
            if (context.getPlayer() != null && !context.getLevel().isClientSide) {
                context.getPlayer().displayClientMessage(NestBlockEntity.needsRoom(context.getLevel(), body, wall), true);
            }
            return InteractionResult.FAIL;
        }
        return super.place(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        CompoundTag tag = data(stack);
        if (tag.contains("stage")) {
            lines.add(Component.translatable("gui.lebendeswerk.stage", tag.getInt("stage"), Component.translatable("stage.lebendeswerk." + tag.getInt("stage")))
                    .withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("gui.lebendeswerk.kept").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("block.lebendeswerk.nest.tip").withStyle(ChatFormatting.GRAY));
        }
    }
}
