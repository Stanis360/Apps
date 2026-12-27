package io.github.stanis360.schleichrohre.part;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.pipe.PipeBlock;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import io.github.stanis360.schleichrohre.pipe.PipeLook.Box;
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

/** Öffnet Rohre, nimmt sie mit Schleichen ab und verbindet Funkstücke. In der Hand leuchten versteckte Rohre durch die Wand. */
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
        if (level.getBlockEntity(pos) instanceof RelayBlockEntity relay) {
            if (player instanceof ServerPlayer server) {
                relay(context.getItemInHand(), relay, server);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        PipeBlockEntity pipe = PipeBlock.at(level, pos);
        if (pipe == null) {
            return InteractionResult.PASS;
        }
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, context.isInside());
        if (!context.isSecondaryUseActive()) {
            return PipeBlock.open(level, pos, player, hit, true) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
        }
        if (!player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            Box part = pipe.cover() == null ? pipe.hit(context.getClickLocation()) : null;
            int lane = part != null ? part.lane() : Integer.numberOfTrailingZeros(pipe.look().inside());
            for (ItemStack drop : pipe.remove(lane, part == null ? null : part.face())) {
                if (!player.isCreative() || !drop.is(Content.PIPE_ITEM.get())) {
                    player.getInventory().placeItemBackInInventory(drop);
                }
            }
        }
        level.playSound(player, pos, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 0.7f, 1.3f);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void relay(ItemStack wrench, RelayBlockEntity relay, ServerPlayer player) {
        GlobalPos here = GlobalPos.of(relay.getLevel().dimension(), relay.getBlockPos());
        GlobalPos first = wrench.get(Content.FIRST_RELAY.get());
        if (first == null || first.equals(here)) {
            if (first == null) {
                wrench.set(Content.FIRST_RELAY.get(), here);
            } else {
                wrench.remove(Content.FIRST_RELAY.get());
            }
            player.displayClientMessage(Component.translatable(first == null ? "message.schleichrohre.relay.first" : "message.schleichrohre.relay.cancel"), true);
            return;
        }
        wrench.remove(Content.FIRST_RELAY.get());
        boolean ok = relay.link(first);
        player.displayClientMessage(Component.translatable(ok ? "message.schleichrohre.relay.linked" : "message.schleichrohre.relay.gone"), true);
        if (ok) {
            Content.award(player, "linked");
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        for (int i = 1; i <= 3; i++) {
            lines.add(Component.translatable("tooltip.schleichrohre.wrench." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
