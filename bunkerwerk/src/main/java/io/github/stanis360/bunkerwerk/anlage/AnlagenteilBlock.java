package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.item.AusbauItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Einer der 26 unsichtbaren Blöcke rund um den Kern einer großen Anlage. Er kennt nur seinen Platz und reicht alles an den Kern weiter. */
public final class AnlagenteilBlock extends Block {
    private static final IntegerProperty X = IntegerProperty.create("x", 0, 2);
    private static final IntegerProperty Y = IntegerProperty.create("y", 0, 2);
    private static final IntegerProperty Z = IntegerProperty.create("z", 0, 2);

    public AnlagenteilBlock(Properties p) {
        super(p);
        registerDefaultState(defaultBlockState().setValue(X, 1).setValue(Y, 0).setValue(Z, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(X, Y, Z);
    }

    /** Vom Kern zu diesem Teil. */
    public static Vec3i versatz(BlockState s) {
        return new Vec3i(s.getValue(X) - 1, s.getValue(Y) - 1, s.getValue(Z) - 1);
    }

    static BlockState zustand(Vec3i v) {
        return AnlagenRegister.TEIL.get().defaultBlockState().setValue(X, v.getX() + 1).setValue(Y, v.getY() + 1).setValue(Z, v.getZ() + 1);
    }

    private static BlockState kern(BlockGetter l, BlockPos p, BlockState s) {
        BlockPos k = p.subtract(versatz(s));
        return l instanceof LevelReader r && !r.hasChunkAt(k) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : l.getBlockState(k);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        BlockState k = kern(l, p, s);
        return k.getBlock() instanceof AnlagenBlock a ? a.form(k, versatz(s)) : Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(BlockState s) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected float getShadeBrightness(BlockState s, BlockGetter l, BlockPos p) {
        return 1;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
        return true;
    }

    @Override
    protected float getDestroyProgress(BlockState s, Player p, BlockGetter l, BlockPos pos) {
        BlockState k = kern(l, pos, s);
        return k.getBlock() instanceof AnlagenBlock a && a.defaultDestroyTime() < 0 ? 0 : super.getDestroyProgress(s, p, l, pos);
    }

    @Override
    public float getExplosionResistance(BlockState s, BlockGetter l, BlockPos p, Explosion e) {
        BlockState k = kern(l, p, s);
        return k.getBlock() instanceof AnlagenBlock a ? a.getExplosionResistance() : super.getExplosionResistance(s, l, p, e);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack i, BlockState s, Level l, BlockPos p, Player wer, InteractionHand h, BlockHitResult hit) {
        if (i.getItem() instanceof AusbauItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return Anlagen.kern(l, p) instanceof AnlagenBE be ? AnlagenBlock.benutzen(i, l, be, wer, h) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player wer, BlockHitResult hit) {
        return Anlagen.kern(l, p) instanceof AnlagenBE be ? AnlagenBlock.oeffnen(l, be, wer) : InteractionResult.PASS;
    }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player wer) {
        // Im Kreativmodus fällt nichts heraus. Sonst räumt onRemove ab, dann mit Beute.
        if (!l.isClientSide && wer.isCreative() && kern(l, p, s).getBlock() instanceof AnlagenBlock) {
            l.setBlock(p.subtract(versatz(s)), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), UPDATE_ALL);
        }
        return super.playerWillDestroy(l, p, s, wer);
    }

    @Override
    protected void onPlace(BlockState s, Level l, BlockPos p, BlockState alt, boolean m) {
        super.onPlace(s, l, p, alt, m);
        l.invalidateCapabilities(p);
    }

    @Override
    protected void onRemove(BlockState s, Level l, BlockPos p, BlockState neu, boolean m) {
        super.onRemove(s, l, p, neu, m);
        l.invalidateCapabilities(p);
        if (!l.isClientSide && !neu.is(this) && kern(l, p, s).getBlock() instanceof AnlagenBlock) {
            l.destroyBlock(p.subtract(versatz(s)), true);
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockState s, HitResult h, LevelReader l, BlockPos p, Player wer) {
        BlockState k = kern(l, p, s);
        return k.getBlock() instanceof AnlagenBlock ? new ItemStack(k.getBlock()) : ItemStack.EMPTY;
    }
}
