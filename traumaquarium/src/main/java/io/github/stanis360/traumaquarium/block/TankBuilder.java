package io.github.stanis360.traumaquarium.block;

import io.github.stanis360.traumaquarium.ModContent;
import io.github.stanis360.traumaquarium.logic.ReefMath;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Baut ein rechteckiges Becken rund um das Riffherz, mit Glas aus dem Inventar. */
public final class TankBuilder {
    /**
     * {@code floor} und {@code walls} sind die fehlenden Blöcke, {@code old} ist Glas, das im Inneren im Weg steht.
     * {@code dirt} ist Erde unter dem Wasser, die schöner aussieht, wenn übriger Traumsand sie ersetzt.
     */
    public record Plan(List<BlockPos> floor, List<BlockPos> walls, List<BlockPos> old, List<BlockPos> dirt, boolean blocked) {
        public int needed() {
            return floor.size() + walls.size();
        }
    }

    private TankBuilder() {}

    private static boolean isGlass(BlockState state) {
        return state.is(Tags.Blocks.GLASS_BLOCKS);
    }

    private static boolean isGlass(ItemStack stack) {
        return stack.getItem() instanceof BlockItem && stack.is(Tags.Items.GLASS_BLOCKS);
    }

    public static Plan plan(Level level, BlockPos heart, int size) {
        int half = ReefMath.tankSize(size) / 2;
        int top = ReefMath.tankHeight(size) - 2;
        List<BlockPos> floor = new ArrayList<>();
        List<BlockPos> walls = new ArrayList<>();
        List<BlockPos> old = new ArrayList<>();
        List<BlockPos> dirt = new ArrayList<>();
        boolean blocked = level.isOutsideBuildHeight(heart.getY() + top) || level.isOutsideBuildHeight(heart.getY() - 1);
        for (BlockPos cursor : BlockPos.betweenClosed(heart.offset(-half, -1, -half), heart.offset(half, top, half))) {
            BlockPos pos = cursor.immutable();
            boolean bottom = pos.getY() < heart.getY();
            boolean wall = Math.abs(pos.getX() - heart.getX()) == half || Math.abs(pos.getZ() - heart.getZ()) == half;
            BlockState state = level.getBlockState(pos);
            if (bottom || wall) {
                if (state.canBeReplaced()) {
                    (bottom ? floor : walls).add(pos);
                } else if (!state.isCollisionShapeFullBlock(level, pos)) {
                    blocked = true;
                } else if (bottom && !wall && state.is(BlockTags.DIRT)) {
                    dirt.add(pos);
                }
            } else if (isGlass(state)) {
                old.add(pos);
            }
        }
        return new Plan(floor, walls, old, dirt, blocked);
    }

    /** So viel Glas hat der Spieler, das alte Becken zählt mit. */
    public static int available(Player player, Plan plan) {
        return player.hasInfiniteMaterials() ? Integer.MAX_VALUE : count(player, TankBuilder::isGlass) + plan.old.size();
    }

    private static int count(Player player, Predicate<ItemStack> wanted) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            count += wanted.test(stack) ? stack.getCount() : 0;
        }
        return count;
    }

    public static Component build(ServerLevel level, HeartBlockEntity heart, Player player, int size) {
        Plan plan = plan(level, heart.getBlockPos(), size);
        if (plan.blocked) {
            return Component.translatable("message.traumaquarium.blocked", ReefMath.tankSize(size), ReefMath.tankHeight(size));
        }
        if (!player.mayBuild()) {
            return Component.translatable("message.traumaquarium.not_allowed");
        }
        int sand = player.hasInfiniteMaterials() ? Integer.MAX_VALUE : count(player, s -> s.is(ModContent.SAND_ITEM));
        int glass = available(player, plan);
        int missing = plan.needed() - Math.min(plan.floor.size(), sand) - glass;
        if (missing > 0) {
            return Component.translatable("message.traumaquarium.no_glass", missing);
        }
        for (BlockPos pos : plan.old) {
            if (!level.mayInteract(player, pos)) {
                return Component.translatable("message.traumaquarium.not_allowed");
            }
        }
        for (BlockPos pos : plan.old) {
            ItemStack back = new ItemStack(level.getBlockState(pos).getBlock());
            level.removeBlock(pos, false);
            if (!player.hasInfiniteMaterials()) {
                ItemHandlerHelper.giveItemToPlayer(player, back);
            }
        }
        for (BlockPos pos : plan.floor) {
            if (sand-- > 0) {
                place(level, player, pos, take(player, s -> s.is(ModContent.SAND_ITEM), ModContent.SAND_ITEM.toStack()));
            } else {
                place(level, player, pos, takeGlass(player));
            }
        }
        for (BlockPos pos : plan.dirt) {
            if (sand-- > 0 && level.mayInteract(player, pos)) {
                ItemStack back = new ItemStack(Items.DIRT);
                place(level, player, pos, take(player, s -> s.is(ModContent.SAND_ITEM), ModContent.SAND_ITEM.toStack()));
                if (!player.hasInfiniteMaterials() && level.getBlockState(pos).is(ModContent.SAND)) {
                    ItemHandlerHelper.giveItemToPlayer(player, back);
                }
            }
        }
        for (BlockPos pos : plan.walls) {
            place(level, player, pos, takeGlass(player));
        }
        level.playSound(null, heart.getBlockPos(), SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        return heart.startFilling();
    }

    /** Riffglas zuerst, denn nur dahinter bleibt das Wasser klar. */
    private static ItemStack takeGlass(Player player) {
        ItemStack reef = take(player, s -> s.is(ModContent.GLASS_ITEM), ModContent.GLASS_ITEM.toStack());
        return reef.isEmpty() ? take(player, TankBuilder::isGlass, ItemStack.EMPTY) : reef;
    }

    private static ItemStack take(Player player, Predicate<ItemStack> wanted, ItemStack free) {
        if (player.hasInfiniteMaterials()) {
            return free;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (wanted.test(player.getInventory().getItem(i))) {
                return player.getInventory().removeItem(i, 1);
            }
        }
        return ItemStack.EMPTY;
    }

    private static void place(ServerLevel level, Player player, BlockPos pos, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return;
        }
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, Block.updateFromNeighbourShapes(item.getBlock().defaultBlockState(), level, pos), Block.UPDATE_CLIENTS);
        // Geschützte Gebiete dürfen den Block ablehnen.
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore(Block.UPDATE_CLIENTS);
            if (!player.hasInfiniteMaterials()) {
                ItemHandlerHelper.giveItemToPlayer(player, stack);
            }
        }
    }
}
