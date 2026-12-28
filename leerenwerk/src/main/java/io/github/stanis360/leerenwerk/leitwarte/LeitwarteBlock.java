package io.github.stanis360.leerenwerk.leitwarte;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Flacher Bildschirm. Nebeneinander und übereinander wird daraus ein großer. */
public final class LeitwarteBlock extends BaseEntityBlock {
    public static final MapCodec<LeitwarteBlock> CODEC = simpleCodec(LeitwarteBlock::new);
    /** Die Seite, auf der das Bild ist. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Wo der Bildschirm endet, sitzt ein Rahmen. Links und rechts so, wie man davorsteht. */
    public static final BooleanProperty OBEN = BooleanProperty.create("oben");
    public static final BooleanProperty UNTEN = BooleanProperty.create("unten");
    public static final BooleanProperty LINKS = BooleanProperty.create("links");
    public static final BooleanProperty RECHTS = BooleanProperty.create("rechts");
    /** Dicke in Sechzehnteln, ohne den Rahmen. */
    public static final int DICKE = 3;

    private static final VoxelShape NORD = box(0, 0, 16 - DICKE, 16, 16, 16);
    private static final VoxelShape SUED = box(0, 0, 0, 16, 16, DICKE);
    private static final VoxelShape WEST = box(16 - DICKE, 0, 0, 16, 16, 16);
    private static final VoxelShape OST = box(0, 0, 0, DICKE, 16, 16);

    public LeitwarteBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OBEN, true).setValue(UNTEN, true).setValue(LINKS, true).setValue(RECHTS, true));
    }

    @Override
    protected MapCodec<LeitwarteBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, OBEN, UNTEN, LINKS, RECHTS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction seite = ctx.getClickedFace();
        // Wer einen Bildschirm an einen anderen setzt, will ihn fortführen.
        BlockState daran = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(seite.getOpposite()));
        Direction vorne = daran.is(this) && daran.getValue(FACING).getAxis() != seite.getAxis() ? daran.getValue(FACING)
                : seite.getAxis().isHorizontal() ? seite : ctx.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, vorne);
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(FACING, r.rotate(s.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return s.setValue(FACING, m.mirror(s.getValue(FACING))).setValue(LINKS, s.getValue(RECHTS)).setValue(RECHTS, s.getValue(LINKS));
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (s.getValue(FACING)) {
            case SOUTH -> SUED;
            case WEST -> WEST;
            case EAST -> OST;
            default -> NORD;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new LeitwarteBE(pos, s);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState s, BlockEntityType<T> typ) {
        return level.isClientSide ? null : createTickerHelper(typ, Leitwarten.BE.get(), (l, p, z, be) -> be.tick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState s, @Nullable LivingEntity wer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof LeitwarteBE be && wer instanceof Player p) {
            be.me.besitzer(p);
        }
    }

    @Override
    protected void onPlace(BlockState s, Level level, BlockPos pos, BlockState alt, boolean geschoben) {
        super.onPlace(s, level, pos, alt, geschoben);
        if (!level.isClientSide && (!alt.is(this) || alt.getValue(FACING) != s.getValue(FACING))) {
            Verbund.bilden(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState s, Level level, BlockPos pos, BlockState neu, boolean geschoben) {
        boolean weg = !neu.is(this);
        super.onRemove(s, level, pos, neu, geschoben);
        if (!level.isClientSide && (weg || neu.getValue(FACING) != s.getValue(FACING))) {
            if (weg) {
                Zentrale.vergessen(GlobalPos.of(level.dimension(), pos));
            }
            Verbund.ohne(level, pos, s.getValue(FACING));
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState s, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        // Mit weiteren Bildschirmen in der Hand wird gebaut, nicht geöffnet.
        return stack.is(asItem()) ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (p instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof LeitwarteBE be && be.steuerung() != null) {
            LeitwarteMenu.oeffnen(sp, be.steuerung(), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isSignalSource(BlockState s) {
        return true;
    }

    @Override
    protected int getSignal(BlockState s, BlockGetter level, BlockPos pos, Direction seite) {
        return level.getBlockEntity(pos) instanceof LeitwarteBE be && be.alarm() ? 15 : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("block.leerenwerk.leitwarte.info").withStyle(ChatFormatting.GRAY));
    }
}
