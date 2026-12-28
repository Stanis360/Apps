package io.github.stanis360.bunkerwerk.leitung;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jetbrains.annotations.Nullable;

/** Ein dünnes Rohr für Gegenstände, Flüssigkeit und Strom. Der Block kennt nur seine Form, die Arbeit macht {@link Leitungen}. */
public final class LeitungBlock extends Block implements EntityBlock {
    public enum Arm implements StringRepresentable {
        KEIN, ROHR, ENDE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Map<Direction, EnumProperty<Arm>> ARME = new EnumMap<>(Direction.class);

    static {
        for (Direction d : Direction.values()) {
            ARME.put(d, EnumProperty.create(d.getName(), Arm.class));
        }
    }

    private static final Map<BlockState, VoxelShape> FORM = new ConcurrentHashMap<>();

    public LeitungBlock(Properties p) {
        super(p);
        BlockState s = defaultBlockState();
        for (var a : ARME.values()) {
            s = s.setValue(a, Arm.KEIN);
        }
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        ARME.values().forEach(b::add);
    }

    @Override
    protected BlockState rotate(BlockState s, Rotation r) {
        BlockState n = s;
        for (Direction d : Direction.values()) {
            n = n.setValue(ARME.get(r.rotate(d)), s.getValue(ARME.get(d)));
        }
        return n;
    }

    @Override
    protected BlockState mirror(BlockState s, Mirror m) {
        BlockState n = s;
        for (Direction d : Direction.values()) {
            n = n.setValue(ARME.get(m.mirror(d)), s.getValue(ARME.get(d)));
        }
        return n;
    }

    private static VoxelShape kasten(Direction d, double breit, double von, double bis) {
        double a = 8 - breit / 2;
        double b = 8 + breit / 2;
        return switch (d) {
            case DOWN -> box(a, von, a, b, bis, b);
            case UP -> box(a, 16 - bis, a, b, 16 - von, b);
            case NORTH -> box(a, a, von, b, b, bis);
            case SOUTH -> box(a, a, 16 - bis, b, b, 16 - von);
            case WEST -> box(von, a, a, bis, b, b);
            case EAST -> box(16 - bis, a, a, 16 - von, b, b);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        return FORM.computeIfAbsent(s, k -> {
            VoxelShape f = box(5, 5, 5, 11, 11, 11);
            for (Direction d : Direction.values()) {
                Arm a = k.getValue(ARME.get(d));
                if (a != Arm.KEIN) {
                    f = Shapes.or(f, kasten(d, 6, 0, 5));
                }
                if (a == Arm.ENDE) {
                    f = Shapes.or(f, kasten(d, 10, 0, 3));
                }
            }
            return f.optimize();
        });
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) {
        return true;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState s) {
        return new LeitungBE(pos, s);
    }

    /** Was auf dieser Seite hingehört. */
    static Arm arm(Level l, LeitungBE be, Direction d) {
        BlockPos n = be.getBlockPos().relative(d);
        if (!l.isLoaded(n)) {
            return be.getBlockState().getValue(ARME.get(d));
        }
        if (l.getBlockEntity(n) instanceof LeitungBE r) {
            return be.modus(d) == Modus.ZU || r.modus(d.getOpposite()) == Modus.ZU ? Arm.KEIN : Arm.ROHR;
        }
        return anschluss(l, n, d.getOpposite()) ? Arm.ENDE : Arm.KEIN;
    }

    private static boolean anschluss(Level l, BlockPos p, Direction seite) {
        return !l.getBlockState(p).isAir() && (l.getCapability(Capabilities.ItemHandler.BLOCK, p, seite) != null || l.getCapability(Capabilities.FluidHandler.BLOCK, p, seite) != null
                || l.getCapability(Capabilities.EnergyStorage.BLOCK, p, seite) != null);
    }

    /** Passt die Form an die Nachbarn an. */
    static void anpassen(Level l, LeitungBE be) {
        BlockState alt = l.getBlockState(be.getBlockPos());
        if (!(alt.getBlock() instanceof LeitungBlock)) {
            return;
        }
        BlockState s = alt;
        for (Direction d : Direction.values()) {
            s = s.setValue(ARME.get(d), arm(l, be, d));
        }
        if (s != alt) {
            l.setBlock(be.getBlockPos(), s, UPDATE_CLIENTS);
        }
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block b, BlockPos von, boolean m) {
        super.neighborChanged(s, l, p, b, von, m);
        if (!l.isClientSide && l.getBlockEntity(p) instanceof LeitungBE be) {
            Leitungen.geaendert(be);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack i, BlockState s, Level l, BlockPos p, Player wer, InteractionHand h, BlockHitResult hit) {
        // Mit einem Block in der Hand will man bauen, nicht schalten
        return i.getItem() instanceof BlockItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player wer, BlockHitResult hit) {
        if (!(l.getBlockEntity(p) instanceof LeitungBE be)) {
            return InteractionResult.PASS;
        }
        Direction d = getroffen(p, hit);
        BlockEntity n = l.getBlockEntity(p.relative(d));
        if (n instanceof LeitungBE r) {
            if (!l.isClientSide) {
                boolean zu = s.getValue(ARME.get(d)) == Arm.ROHR;
                be.modus(d, zu ? Modus.ZU : Modus.AUTO);
                r.modus(d.getOpposite(), zu ? Modus.ZU : Modus.AUTO);
                wer.displayClientMessage(net.minecraft.network.chat.Component.translatable(zu ? "text.bunkerwerk.leitung.getrennt" : "text.bunkerwerk.leitung.verbunden"), true);
                klick(l, p);
            }
            return InteractionResult.sidedSuccess(l.isClientSide);
        }
        if (s.getValue(ARME.get(d)) != Arm.ENDE) {
            return InteractionResult.PASS;
        }
        if (!l.isClientSide) {
            be.modus(d, be.modus(d).weiter());
            wer.displayClientMessage(be.modus(d).text(), true);
            klick(l, p);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    private static void klick(Level l, BlockPos p) {
        l.playSound(null, p, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.7f, 1.2f);
    }

    /** Welcher Arm gemeint ist: der angeklickte, in der Mitte die angeklickte Seite. */
    static Direction getroffen(BlockPos p, BlockHitResult hit) {
        Vec3 v = hit.getLocation().subtract(Vec3.atCenterOf(p));
        double g = 0;
        Direction beste = hit.getDirection();
        for (Direction d : Direction.values()) {
            double w = v.x * d.getStepX() + v.y * d.getStepY() + v.z * d.getStepZ();
            if (w > 3.05 / 16 && w > g) {
                g = w;
                beste = d;
            }
        }
        return beste;
    }

    /** Für die Farbe der Enden. */
    public static int farbe(@Nullable BlockGetter l, @Nullable BlockPos p, int index) {
        return l != null && p != null && index >= 10 && index < 16 && l.getBlockEntity(p) instanceof LeitungBE be ? be.modus(Direction.from3DDataValue(index - 10)).farbe : -1;
    }
}
