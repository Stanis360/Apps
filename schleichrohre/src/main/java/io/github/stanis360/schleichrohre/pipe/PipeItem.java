package io.github.stanis360.schleichrohre.pipe;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.pipe.PipeLook.Box;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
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

/** Rechtsklick legt das Rohr an die Fläche, mit Schleichen in den Block hinein. Rechtsklick in die Luft wechselt die Farbe. */
public final class PipeItem extends BlockItem {
    public PipeItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static ItemStack of(Lane lane) {
        ItemStack stack = new ItemStack(Content.PIPE_ITEM.get());
        if (lane != Lane.ORANGE) {
            stack.set(Content.LANE.get(), lane);
        }
        return stack;
    }

    public static Lane lane(ItemStack stack) {
        return stack.getOrDefault(Content.LANE.get(), Lane.ORANGE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Lane next = lane(stack).next();
        if (next == Lane.ORANGE) {
            stack.remove(Content.LANE.get());
        } else {
            stack.set(Content.LANE.get(), next);
        }
        player.displayClientMessage(colored(next), true);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static Component colored(Lane lane) {
        return Component.translatable("lane.schleichrohre." + lane.id).withStyle(style -> style.withColor(lane.color));
    }

    /** Nur schlichte, volle Blöcke. Was Inhalt, Menü, Licht oder Redstone hat, bleibt, wie es ist. */
    public static boolean canHide(Level level, BlockPos pos, BlockState state) {
        return state.isSolidRender(level, pos) && state.isCollisionShapeFullBlock(level, pos) && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) >= 0
                && state.getLightEmission(level, pos) == 0 && !state.isSignalSource() && state.getMenuProvider(level, pos) == null && !state.is(Content.NO_COVER);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        ItemStack stack = context.getItemInHand();
        Lane lane = lane(stack);
        PipeBlockEntity pipe = PipeBlock.at(level, pos);
        if (player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.FAIL;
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

    private InteractionResult hide(UseOnContext context, BlockPos pos, BlockState state, Lane lane, boolean inside) {
        Level level = context.getLevel();
        PipeBlockEntity pipe = PipeBlock.at(level, pos);
        if (inside && pipe.has(lane.ordinal())) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            if (!inside) {
                level.setBlock(pos, getBlock().defaultBlockState().setValue(PipeBlock.COVERED, true), Block.UPDATE_ALL);
                pipe = PipeBlock.at(level, pos);
            }
            if (pipe == null || !pipe.hide(lane, inside ? null : state)) {
                return InteractionResult.FAIL;
            }
            if (context.getPlayer() instanceof ServerPlayer player) {
                Content.award(player, "hidden");
            }
        }
        return done(context, pos);
    }

    /** Klick auf ein Rohr: eine andere Farbe kommt daneben, die gleiche führt es in Blickrichtung weiter. */
    private InteractionResult onto(UseOnContext context, PipeBlockEntity pipe, Lane lane) {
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
        boolean free = there.canBeReplaced() || PipeBlock.at(context.getLevel(), next) instanceof PipeBlockEntity other && other.cover() == null;
        // Steht dort eine Wand, geht es im selben Block an ihr weiter.
        return free ? lay(context, next, face, lane) : lay(context, pos, to, lane);
    }

    private InteractionResult lay(UseOnContext context, BlockPos pos, Direction face, Lane lane) {
        Level level = context.getLevel();
        PipeBlockEntity pipe = PipeBlock.at(level, pos);
        boolean fresh = pipe == null;
        if (fresh ? !level.getBlockState(pos).canBeReplaced() || !level.isInWorldBounds(pos) : pipe.cover() != null || pipe.has(lane.ordinal(), face)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            if (fresh) {
                level.setBlock(pos, getBlock().defaultBlockState(), Block.UPDATE_ALL);
                pipe = PipeBlock.at(level, pos);
            }
            if (pipe == null || !pipe.add(lane, face)) {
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
        lines.add(colored(lane(stack)));
        for (int i = 1; i <= 3; i++) {
            lines.add(Component.translatable("tooltip.schleichrohre.pipe." + i).withStyle(ChatFormatting.GRAY));
        }
    }
}
