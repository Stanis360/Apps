package io.github.stanis360.weltenbaum.block;

import io.github.stanis360.weltenbaum.item.ScionItem;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Block, der von selbst am Baum gewachsen sein kann. Nur solche Blöcke ersetzt oder entfernt der Baum, was Spieler
 * gebaut haben, bleibt immer stehen.
 */
public interface TreePart {
    BooleanProperty NATURAL = BooleanProperty.create("natural");

    default boolean isNatural(BlockState state) {
        return state.getValue(NATURAL);
    }

    static boolean grown(BlockState state) {
        return state.getBlock() instanceof TreePart part && part.isNatural(state);
    }

    /** Leere Hand: Menü öffnen, beim Schleichen den Baum schütteln. */
    static InteractionResult use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!grown(state)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer serverPlayer) {
            HeartBlockEntity heart = TreeIndex.find(server, pos);
            if (heart == null) {
                return InteractionResult.PASS;
            }
            if (player.isSecondaryUseActive()) {
                heart.shake(serverPlayer);
            } else {
                serverPlayer.openMenu(heart, heart.getBlockPos());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Pfropfreis in der Hand: die angeklickte Krone veredeln. */
    static ItemInteractionResult useItem(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(stack.getItem() instanceof ScionItem) || !grown(state)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            HeartBlockEntity heart = TreeIndex.find(server, pos);
            int site = heart == null ? -1 : heart.siteAt(pos);
            if (site < 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            heart.graft(player, stack, site, player.isSecondaryUseActive() ? stack.getCount() : 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Was ein Spieler wegschlägt, wächst nicht von allein nach. So bleiben Türen und Zimmer im Stamm frei. */
    static void onPlayerBreak(Level level, BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server && grown(state)) {
            HeartBlockEntity heart = TreeIndex.find(server, pos);
            if (heart != null) {
                heart.cut(pos);
            }
        }
    }
}
