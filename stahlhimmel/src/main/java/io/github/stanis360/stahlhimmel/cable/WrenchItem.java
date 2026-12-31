package io.github.stanis360.stahlhimmel.cable;

import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.cable.CableBlock;
import io.github.stanis360.stahlhimmel.cable.CableBlockEntity;
import io.github.stanis360.stahlhimmel.cable.CableLook.Box;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Öffnet Kabel und nimmt sie mit Schleichen ab. In der Hand leuchten versteckte Rohre durch die Wand. */
public final class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        CableBlockEntity pipe = CableBlock.at(level, pos);
        if (pipe == null) {
            return InteractionResult.PASS;
        }
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, context.isInside());
        if (!context.isSecondaryUseActive()) {
            return CableBlock.open(level, pos, player, hit, true) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
        }
        if (!player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            Box part = pipe.cover() == null ? pipe.hit(context.getClickLocation()) : null;
            int lane = part != null ? part.lane() : Integer.numberOfTrailingZeros(pipe.look().inside());
            for (ItemStack drop : pipe.remove(lane, part == null ? null : part.face())) {
                if (!player.isCreative() || !(drop.getItem() instanceof CableItem)) {
                    player.getInventory().placeItemBackInInventory(drop);
                }
            }
        }
        level.playSound(player, pos, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 0.7f, 1.3f);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 3; i++) {
            lines.add(Component.translatable("tooltip.stahlhimmel.wrench." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
