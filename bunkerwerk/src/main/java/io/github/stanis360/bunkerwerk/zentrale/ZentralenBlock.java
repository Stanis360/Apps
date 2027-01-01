package io.github.stanis360.bunkerwerk.zentrale;

import io.github.stanis360.bunkerwerk.me.WerksBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Was Kommandopult und Großbildschirm gemeinsam haben: Blickrichtung und ob sie am Netz hängen. */
public abstract class ZentralenBlock extends Block implements EntityBlock {
    public static final DirectionProperty SEITE = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty AN = BooleanProperty.create("an");

    protected ZentralenBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(SEITE, Direction.NORTH).setValue(AN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(SEITE, AN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(SEITE, c.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        return s.setValue(SEITE, r.rotate(s.getValue(SEITE)));
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        return rotate(s, m.getRotation(s.getValue(SEITE)));
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return l.isClientSide ? null : (level, pos, state, be) -> ((WerksBE) be).arbeiten();
    }

    @Override
    public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity wer, ItemStack stapel) {
        if (!l.isClientSide && wer instanceof Player p && l.getBlockEntity(pos) instanceof WerksBE be) {
            be.besitzer(p);
        }
    }

    static void anzeigen(WerksBE be, boolean an) {
        BlockState s = be.getBlockState();
        if (s.getValue(AN) != an) {
            be.getLevel().setBlock(be.getBlockPos(), s.setValue(AN, an), Block.UPDATE_CLIENTS);
        }
    }
}
