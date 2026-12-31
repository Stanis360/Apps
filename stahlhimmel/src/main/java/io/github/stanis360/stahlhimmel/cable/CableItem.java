package io.github.stanis360.stahlhimmel.cable;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.cable.CableLook.Box;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Rechtsklick legt das Kabel an die Fläche, mit Schleichen in den Block hinein. Auf ein schwächeres Kabel derselben Sorte geklickt, rüstet es die Leitung auf. */
public final class CableItem extends BlockItem {
    public final Lane lane;
    public final int tier;

    public CableItem(Block block, Lane lane, int tier, Properties properties) {
        super(block, properties);
        this.lane = lane;
        this.tier = tier;
    }

    public static ItemStack of(Lane lane, int tier) {
        return new ItemStack(ModContent.CABLES.get(lane).get(tier - 1).get());
    }

    /** Alle Sorten teilen sich einen Block, darum hat jedes Kabel seinen eigenen Namen. */
    @Override
    public String getDescriptionId() {
        return getOrCreateDescriptionId();
    }

    public static Component colored(Lane lane) {
        return Component.translatable("lane.stahlhimmel." + lane.id).withStyle(style -> style.withColor(lane.color));
    }

    /** Nur schlichte, volle Blöcke. Was Inhalt, Menü, Licht oder Redstone hat, bleibt, wie es ist. */
    public static boolean canHide(Level level, BlockPos pos, BlockState state) {
        return state.isSolidRender(level, pos) && state.isCollisionShapeFullBlock(level, pos) && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0
                && state.getLightEmission(level, pos) == 0 && !state.isSignalSource() && state.getMenuProvider(level, pos) == null && !state.is(ModContent.NO_COVER);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        ItemStack stack = context.getItemInHand();
        CableBlockEntity pipe = CableBlock.at(level, pos);
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
        }
        if (pipe != null && pipe.has(lane.ordinal()) && pipe.tier(lane.ordinal()) < tier) {
            return upgrade(context, pipe);
        }
        if (context.isSecondaryUseActive()) {
            boolean inside = pipe != null && pipe.cover() != null;
            if (inside || canHide(level, pos, state)) {
                return hide(context, pos, state, lane, inside);
            }
        }
        if (pipe != null && pipe.cover() == null) {
            return onto(context, pipe, lane);
        }
        BlockPlaceContext place = new BlockPlaceContext(context);
        return lay(context, place.getClickedPos(), context.getClickedFace().getOpposite(), lane);
    }

    /** Rüstet von hier aus die Leitung auf, so weit die Kabel in der Hand reichen. Die alten kommen zurück. */
    private InteractionResult upgrade(UseOnContext context, CableBlockEntity start) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        boolean free = player != null && player.isCreative();
        int left = free ? Integer.MAX_VALUE : stack.getCount();
        int kind = lane.ordinal();
        Map<Integer, Integer> old = new TreeMap<>();
        Deque<BlockPos> open = new ArrayDeque<>(List.of(start.getBlockPos()));
        Set<BlockPos> seen = new HashSet<>(open);
        while (!open.isEmpty() && left > 0) {
            CableBlockEntity pipe = CableBlock.at(level, open.poll());
            if (pipe == null || !pipe.has(kind)) {
                continue;
            }
            int before = pipe.tier(kind);
            List<BlockPos> next = pipe.links(kind);
            if (before < tier) {
                if (pipe.parts(kind) > left) {
                    break;
                }
                int parts = pipe.upgrade(kind, tier);
                left -= parts;
                old.merge(before, parts, Integer::sum);
            }
            next.stream().filter(seen::add).forEach(open::add);
        }
        int used = old.values().stream().mapToInt(i -> i).sum();
        if (used == 0) {
            return InteractionResult.FAIL;
        }
        level.playSound(null, start.getBlockPos(), SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.8f, 1.5f);
        if (!free) {
            stack.shrink(used);
            old.forEach((was, count) -> {
                for (int rest = count; rest > 0; rest -= 64) {
                    ItemStack back = of(lane, was).copyWithCount(Math.min(64, rest));
                    if (player == null) {
                        Block.popResource(level, start.getBlockPos(), back);
                    } else {
                        player.getInventory().placeItemBackInInventory(back);
                    }
                }
            });
        }
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.stahlhimmel.cable.upgraded", used, tier), true);
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult hide(UseOnContext context, BlockPos pos, BlockState state, Lane lane, boolean inside) {
        Level level = context.getLevel();
        CableBlockEntity pipe = CableBlock.at(level, pos);
        if (inside && pipe.has(lane.ordinal())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            if (!inside) {
                level.setBlock(pos, getBlock().defaultBlockState().setValue(CableBlock.COVERED, true), Block.UPDATE_ALL);
                pipe = CableBlock.at(level, pos);
            }
            if (pipe == null || !pipe.hide(lane, tier, inside ? null : state)) {
                return InteractionResult.FAIL;
            }
        }
        return done(context, pos);
    }

    /** Klick auf ein Rohr: eine andere Farbe kommt daneben, die gleiche führt es in Blickrichtung weiter. */
    private InteractionResult onto(UseOnContext context, CableBlockEntity pipe, Lane lane) {
        Vec3 at = context.getClickLocation();
        Box box = pipe.hit(at);
        BlockPos pos = pipe.getBlockPos();
        if (box == null || box.face() == null) {
            return InteractionResult.FAIL;
        }
        Direction face = box.face();
        if (!pipe.has(lane.ordinal(), face)) {
            return lay(context, pos, face, lane);
        }
        Direction to = context.getClickedFace();
        if (to.getAxis() == face.getAxis()) {
            // Von oben getroffen: weiter zu der Seite, die dem Klick am nächsten liegt.
            Vec3 from = at.subtract(Vec3.atCenterOf(pos));
            to = null;
            double most = -1;
            for (Direction d : Direction.values()) {
                double far = from.x * d.getStepX() + from.y * d.getStepY() + from.z * d.getStepZ();
                if (d.getAxis() != face.getAxis() && far > most) {
                    most = far;
                    to = d;
                }
            }
        }
        BlockPos next = pos.relative(to);
        BlockState there = context.getLevel().getBlockState(next);
        boolean free = there.canBeReplaced() || CableBlock.at(context.getLevel(), next) instanceof CableBlockEntity other && other.cover() == null;
        // Steht dort eine Wand, geht es im selben Block an ihr weiter.
        return free ? lay(context, next, face, lane) : lay(context, pos, to, lane);
    }

    private InteractionResult lay(UseOnContext context, BlockPos pos, Direction face, Lane lane) {
        Level level = context.getLevel();
        CableBlockEntity pipe = CableBlock.at(level, pos);
        boolean fresh = pipe == null;
        if (fresh ? !level.getBlockState(pos).canBeReplaced() || !level.isInWorldBounds(pos) : pipe.cover() != null || pipe.has(lane.ordinal(), face)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            if (fresh) {
                level.setBlock(pos, getBlock().defaultBlockState(), Block.UPDATE_ALL);
                pipe = CableBlock.at(level, pos);
            }
            if (pipe == null || !pipe.add(lane, tier, face)) {
                return InteractionResult.FAIL;
            }
        }
        return done(context, pos);
    }

    private static InteractionResult done(UseOnContext context, BlockPos pos) {
        Level level = context.getLevel();
        level.playSound(context.getPlayer(), pos, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 0.7f, 1.3f);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(colored(lane));
        String amount = switch (lane) {
            case ITEM -> Config.itemsPerSecond(tier) + "";
            case FLUID -> Config.fluidPerTick(tier) + "";
            case POWER -> Config.energyPerTick(tier) + "";
        };
        lines.add(Component.translatable("tooltip.stahlhimmel.cable.rate." + lane.id, amount).withStyle(ChatFormatting.WHITE));
        for (int i = 1; i <= 3; i++) {
            lines.add(Component.translatable("tooltip.stahlhimmel.cable." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
