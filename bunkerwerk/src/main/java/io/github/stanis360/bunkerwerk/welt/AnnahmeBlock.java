package io.github.stanis360.bunkerwerk.welt;

import io.github.stanis360.bunkerwerk.me.WerksBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Tür oder Tor aus vielen Blöcken in einer Ebene. Jeder Block kennt seinen Platz (von links nach rechts, von unten nach oben, von vorn gesehen).
 * Der Kern sitzt im Rahmen und bleibt, wenn sich die Öffnung in der Mitte auflöst.
 */
public abstract class AnnahmeBlock extends Block implements EntityBlock {
    public static final DirectionProperty SEITE = BlockStateProperties.HORIZONTAL_FACING;
    final IntegerProperty spalte;
    final IntegerProperty zeile;
    final int kernX;
    final int kernY;

    protected AnnahmeBlock(Properties p, IntegerProperty spalte, IntegerProperty zeile, int kernX, int kernY) {
        super(p);
        this.spalte = spalte;
        this.zeile = zeile;
        this.kernX = kernX;
        this.kernY = kernY;
        registerDefaultState(defaultBlockState().setValue(SEITE, Direction.NORTH).setValue(spalte, kernX).setValue(zeile, kernY));
    }

    /** Ob hier der Durchgang ist, sonst ist es Rahmen. */
    abstract boolean durchgang(int x, int y);

    abstract int breite();

    abstract int hoehe();

    static BlockPos stelle(BlockPos kern, Direction vorn, int dx, int dy) {
        return kern.relative(vorn.getCounterClockWise(), dx).above(dy);
    }

    public BlockPos kern(BlockState s, BlockPos p) {
        return stelle(p, s.getValue(SEITE), kernX - s.getValue(spalte), kernY - s.getValue(zeile));
    }

    boolean istKern(BlockState s) {
        return s.getValue(spalte) == kernX && s.getValue(zeile) == kernY;
    }

    @Nullable
    AnnahmeBE be(BlockGetter l, BlockPos p, BlockState s) {
        BlockPos k = kern(s, p);
        return l instanceof Level w && !w.isLoaded(k) ? null : l.getBlockEntity(k) instanceof AnnahmeBE be ? be : null;
    }

    /** Setzt alle Blöcke rund um den Kern. */
    AnnahmeBE setzen(ServerLevel l, BlockPos kern, Direction vorn) {
        for (int x = 0; x < breite(); x++) {
            for (int y = 0; y < hoehe(); y++) {
                l.setBlock(stelle(kern, vorn, x - kernX, y - kernY), defaultBlockState().setValue(SEITE, vorn).setValue(spalte, x).setValue(zeile, y),
                        UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            }
        }
        return (AnnahmeBE) l.getBlockEntity(kern);
    }

    void durchgangFrei(Level l, BlockPos kern, Direction vorn) {
        for (int x = 0; x < breite(); x++) {
            for (int y = 0; y < hoehe(); y++) {
                BlockPos p = stelle(kern, vorn, x - kernX, y - kernY);
                if (durchgang(x, y) && l.getBlockState(p).is(this)) {
                    l.setBlock(p, Blocks.AIR.defaultBlockState(), UPDATE_ALL);
                }
            }
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : (level, pos, state, be) -> ((WerksBE) be).arbeiten();
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return durchgang(s.getValue(spalte), s.getValue(zeile)) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack i, BlockState s, Level l, BlockPos pos, Player p, InteractionHand h, BlockHitResult hit) {
        AnnahmeBE be = be(l, pos, s);
        if (be == null || i.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(p instanceof ServerPlayer sp)) {
            return be.kennt(i) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return be.ausDerHand(sp, i) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
        if (p instanceof ServerPlayer sp && be(l, pos, s) instanceof AnnahmeBE be) {
            be.oeffnen(sp);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    @Override
    protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) {
        return durchgang(s.getValue(spalte), s.getValue(zeile)) ? 1 : 0.2f;
    }
}
