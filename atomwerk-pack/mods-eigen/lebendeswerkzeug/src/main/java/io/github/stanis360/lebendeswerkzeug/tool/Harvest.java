package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;

/** Rechtsklick auf reife Pflanzen erntet und pflanzt gleich nach. */
public final class Harvest {
    private Harvest() {}

    static boolean harvest(ServerPlayer player, ItemStack tool, BlockPos center) {
        Life life = Life.of(tool);
        int radius = life.reach(Talent.HARVEST);
        ServerLevel level = player.serverLevel();
        int count = 0;
        for (BlockPos near : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            BlockPos pos = near.immutable();
            BlockState state = level.getBlockState(pos);
            if (!Digging.isRipe(state) || !level.mayInteract(player, pos)
                    || CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state).isCanceled()) {
                continue;
            }
            List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null, player, tool));
            replanted(state, drops, level, pos);
            for (ItemStack stack : Drops.handle(level, player, life, state, drops)) {
                Block.popResource(level, pos, stack);
            }
            level.levelEvent(2001, pos, Block.getId(state));
            count++;
        }
        if (count > 0) {
            level.playSound(null, center, SoundEvents.CROP_BREAK, SoundSource.PLAYERS, 1, 0.9f);
            Growth.use(tool, player, Talent.HARVEST, count, count);
        }
        return count > 0;
    }

    /** Setzt die Pflanze auf Anfang und nimmt dafür einen Samen aus der Ernte. */
    public static void replanted(BlockState state, List<ItemStack> drops, ServerLevel level, BlockPos pos) {
        ItemStack seed = state.getBlock().getCloneItemStack(level, pos, state);
        for (ItemStack stack : drops) {
            if (stack.is(seed.getItem())) {
                stack.shrink(1);
                break;
            }
        }
        BlockState young = switch (state.getBlock()) {
            case CropBlock crop -> crop.getStateForAge(0);
            case NetherWartBlock wart -> state.setValue(NetherWartBlock.AGE, 0);
            case CocoaBlock cocoa -> state.setValue(CocoaBlock.AGE, 0);
            default -> state;
        };
        level.setBlockAndUpdate(pos, young);
    }
}
