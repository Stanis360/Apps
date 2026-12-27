package io.github.stanis360.schleichrohre.pipe;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.line.End;
import io.github.stanis360.schleichrohre.line.Lines;
import io.github.stanis360.schleichrohre.line.Node;
import io.github.stanis360.schleichrohre.part.FunnelBlock;
import io.github.stanis360.schleichrohre.part.RelayBlock;
import io.github.stanis360.schleichrohre.pipe.PipeLook.Box;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

public final class PipeBlockEntity extends BlockEntity {
    /** Was das Modell braucht. Unveränderlich, nach jeder Änderung neu. */
    public record View(PipeLook look, @Nullable BlockState cover) {}

    public static final ModelProperty<View> VIEW = new ModelProperty<>();
    /** Geladene Rohre im Client, zum Durchleuchten. */
    public static final Set<PipeBlockEntity> SEEN = new HashSet<>();

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int LANES = Lane.ALL.length;

    private PipeLook look = PipeLook.empty();
    @Nullable
    private BlockState cover;
    private final End[][] ends = new End[LANES][6];
    /** Verbundene Rohre und Funkstücke je Farbe, nur auf dem Server. */
    private final List<List<BlockPos>> links = new ArrayList<>();

    @Nullable
    private List<Box> boxes;
    @Nullable
    private VoxelShape shape;

    public PipeBlockEntity(BlockPos pos, BlockState state) {
        super(Content.PIPE_ENTITY.get(), pos, state);
        for (int i = 0; i < LANES; i++) {
            links.add(List.of());
        }
    }

    // ------------------------------------------------------------------ Abfragen

    public PipeLook look() {
        return look;
    }

    @Nullable
    public BlockState cover() {
        return cover;
    }

    public boolean has(int lane) {
        return look.faces()[lane] != 0 || (look.inside() >> lane & 1) != 0;
    }

    public boolean has(int lane, Direction face) {
        return PipeLook.has(look.faces()[lane], face);
    }

    public int parts() {
        int n = Integer.bitCount(look.inside());
        for (int mask : look.faces()) {
            n += Integer.bitCount(mask);
        }
        return n;
    }

    public List<BlockPos> links(int lane) {
        return links.get(lane);
    }

    public List<End> ends(int lane) {
        List<End> out = new ArrayList<>();
        for (Direction d : DIRECTIONS) {
            if (PipeLook.has(look.ends()[lane], d)) {
                out.add(end(lane, d));
            }
        }
        return out;
    }

    @Nullable
    public End endAt(int lane, Direction d) {
        return PipeLook.has(look.ends()[lane], d) ? end(lane, d) : null;
    }

    private End end(int lane, Direction d) {
        End end = ends[lane][d.ordinal()];
        if (end == null) {
            end = new End(this, lane, d);
            if (level != null && level.getBlockState(worldPosition.relative(d)).getBlock() instanceof FunnelBlock) {
                end.config.mode = EndConfig.Mode.TAKE;
            }
            ends[lane][d.ordinal()] = end;
        }
        return end;
    }

    public List<Box> boxes() {
        if (boxes == null) {
            boxes = cover == null ? look.boxes() : look.hidden();
        }
        return boxes;
    }

    public VoxelShape shape() {
        if (shape == null) {
            shape = PipeLook.shape(look.boxes());
        }
        return shape;
    }

    /** Welches Rohrstück an dieser Stelle in der Welt liegt. Anschlüsse gehen vor. */
    @Nullable
    public Box hit(Vec3 at) {
        double x = (at.x - worldPosition.getX()) * 16;
        double y = (at.y - worldPosition.getY()) * 16;
        double z = (at.z - worldPosition.getZ()) * 16;
        Box best = null;
        double nearest = Double.MAX_VALUE;
        for (Box b : boxes()) {
            double dx = Math.max(0, Math.max(b.x0() - x, x - b.x1()));
            double dy = Math.max(0, Math.max(b.y0() - y, y - b.y1()));
            double dz = Math.max(0, Math.max(b.z0() - z, z - b.z1()));
            // Um ein Ende herum darf man ein gutes Stück danebenklicken.
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz) - (b.dir() == null ? 0 : 2.5);
            if (distance < nearest) {
                nearest = distance;
                best = b;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ Bauen

    public boolean add(Lane lane, Direction face) {
        int i = lane.ordinal();
        if (cover != null || has(i, face)) {
            return false;
        }
        look.faces()[i] |= PipeLook.bit(face);
        rebuilt();
        return true;
    }

    /** Rohr in den Block legen. {@code block} ist beim ersten Rohr der Wandblock, der vorher hier stand. */
    public boolean hide(Lane lane, @Nullable BlockState block) {
        if (block != null) {
            cover = block;
        }
        if (cover == null || has(lane.ordinal())) {
            return false;
        }
        look = new PipeLook(look.faces(), look.inside() | 1 << lane.ordinal(), look.arms(), look.corners(), look.exits(), look.ends(), look.modes());
        rebuilt();
        return true;
    }

    /** Nimmt ein Rohr weg und gibt zurück, was dabei herausfällt. War es das letzte, verschwindet der Block oder wird wieder zur Wand. */
    public List<ItemStack> remove(int lane, @Nullable Direction face) {
        List<ItemStack> drops = new ArrayList<>();
        if (!has(lane)) {
            return drops;
        }
        drops.add(new ItemStack(Content.PIPE_ITEM.get()));
        int inside = look.inside();
        if (cover != null) {
            inside &= ~(1 << lane);
        } else if (face != null) {
            look.faces()[lane] &= ~PipeLook.bit(face);
        }
        look = new PipeLook(look.faces(), inside, look.arms(), look.corners(), look.exits(), look.ends(), look.modes());
        if (!has(lane)) {
            for (int d = 0; d < 6; d++) {
                spill(ends[lane][d], drops);
                ends[lane][d] = null;
            }
            Lines.of(level).changed(new Node(level.dimension(), worldPosition, lane));
        }
        if (parts() == 0) {
            BlockState left = cover == null ? level.getFluidState(worldPosition).createLegacyBlock() : cover;
            level.setBlock(worldPosition, left, Block.UPDATE_ALL);
        } else {
            rebuilt();
        }
        return drops;
    }

    private static void spill(@Nullable End end, List<ItemStack> drops) {
        if (end != null) {
            if (!end.config.pump.isEmpty()) {
                drops.add(end.config.pump);
            }
            drops.addAll(end.stuck);
        }
    }

    public void drops(List<ItemStack> drops) {
        int parts = parts();
        if (parts > 0) {
            drops.add(new ItemStack(Content.PIPE_ITEM.get(), parts));
        }
        for (End[] lane : ends) {
            for (End end : lane) {
                spill(end, drops);
            }
        }
    }

    private void rebuilt() {
        setChanged();
        if (level != null && !level.isClientSide) {
            refresh();
            sync();
            around(level, worldPosition);
        }
    }

    /** Alle Rohre, deren Form von diesem Block abhängen kann, auch um Ecken herum. */
    public static void around(Level level, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (at.distManhattan(pos) <= 2 && !at.equals(pos) && level.isLoaded(at) && level.getBlockEntity(at) instanceof PipeBlockEntity pipe) {
                pipe.refreshLater();
            }
        }
    }

    // ------------------------------------------------------------------ Verbindungen

    public void refreshLater() {
        if (level != null && !level.isClientSide) {
            Lines.of(level).refreshLater(this);
        }
    }

    /** Sieht sich um und stellt fest, wohin jedes Rohr führt. Wo nichts geladen ist, bleibt alles, wie es war. */
    public void refresh() {
        if (level == null || level.isClientSide) {
            return;
        }
        PipeLook old = look;
        PipeLook next = PipeLook.empty();
        System.arraycopy(old.faces(), 0, next.faces(), 0, LANES);
        next = new PipeLook(next.faces(), old.inside(), next.arms(), next.corners(), next.exits(), next.ends(), next.modes());
        boolean relinked = false;
        look = next;
        for (int lane = 0; lane < LANES; lane++) {
            if (!has(lane)) {
                links.set(lane, List.of());
                continue;
            }
            Set<BlockPos> found = new LinkedHashSet<>();
            for (Direction d : DIRECTIONS) {
                side(lane, d, old, next, found);
            }
            if (cover == null) {
                corners(lane, old, next, found);
            }
            List<BlockPos> now = List.copyOf(found);
            if (!now.equals(links.get(lane)) || old.ends()[lane] != next.ends()[lane]) {
                links.set(lane, now);
                relinked = true;
                Lines.of(level).changed(new Node(level.dimension(), worldPosition, lane));
            }
        }
        modes();
        if (relinked || !same(old, next)) {
            setChanged();
            sync();
        }
    }

    private void side(int lane, Direction d, PipeLook old, PipeLook next, Set<BlockPos> found) {
        BlockPos pos = worldPosition.relative(d);
        int bit = PipeLook.bit(d);
        if (!level.isLoaded(pos)) {
            next.exits()[lane] |= old.exits()[lane] & bit;
            next.ends()[lane] |= old.ends()[lane] & bit;
            for (Direction face : DIRECTIONS) {
                next.arms()[lane] |= old.arms()[lane] & PipeLook.arm(face, d);
            }
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PipeBlock) {
            if (!(level.getBlockEntity(pos) instanceof PipeBlockEntity other) || !other.has(lane)) {
                return;
            }
            if (cover != null || other.cover != null) {
                next.exits()[lane] |= bit;
                found.add(pos);
                return;
            }
            for (Direction face : DIRECTIONS) {
                if (face.getAxis() != d.getAxis() && has(lane, face) && other.has(lane, face)) {
                    next.arms()[lane] |= PipeLook.arm(face, d);
                    found.add(pos);
                }
            }
        } else if (state.getBlock() instanceof RelayBlock) {
            next.exits()[lane] |= bit;
            found.add(pos);
        } else if (connects(level, pos, state, d.getOpposite())) {
            next.ends()[lane] |= bit;
            if (end(lane, d).config.mode != EndConfig.Mode.OFF) {
                next.exits()[lane] |= bit;
            }
        }
    }

    private static boolean connects(Level level, BlockPos pos, BlockState state, Direction side) {
        if (state.isAir()) {
            return false;
        }
        BlockEntity entity = level.getBlockEntity(pos);
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, entity, side) != null
                || level.getCapability(Capabilities.FluidHandler.BLOCK, pos, state, entity, side) != null
                || level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, state, entity, side) != null;
    }

    private void corners(int lane, PipeLook old, PipeLook next, Set<BlockPos> found) {
        for (Direction face : DIRECTIONS) {
            if (!has(lane, face)) {
                continue;
            }
            for (Direction d : DIRECTIONS) {
                if (d.getAxis() == face.getAxis()) {
                    continue;
                }
                long bit = PipeLook.arm(face, d);
                if (has(lane, d)) {
                    // Innenecke, beide Rohre liegen in diesem Block.
                    next.arms()[lane] |= bit;
                    continue;
                }
                BlockPos beside = worldPosition.relative(d);
                BlockPos pos = beside.relative(face);
                if (!level.isLoaded(beside) || !level.isLoaded(pos)) {
                    next.arms()[lane] |= old.arms()[lane] & bit;
                    next.corners()[lane] |= old.corners()[lane] & bit;
                } else if (level.getBlockEntity(pos) instanceof PipeBlockEntity other && other.cover == null && other.has(lane, d.getOpposite())
                        && !level.getBlockState(beside).isCollisionShapeFullBlock(level, beside)) {
                    // Außenkante: Nur eines der beiden Rohre füllt das Eck.
                    next.arms()[lane] |= bit;
                    if (face.ordinal() < d.getOpposite().ordinal()) {
                        next.corners()[lane] |= bit;
                    }
                    found.add(pos);
                }
            }
        }
    }

    private static boolean same(PipeLook a, PipeLook b) {
        return a.inside() == b.inside() && Arrays.equals(a.faces(), b.faces()) && Arrays.equals(a.arms(), b.arms()) && Arrays.equals(a.corners(), b.corners())
                && Arrays.equals(a.exits(), b.exits()) && Arrays.equals(a.ends(), b.ends()) && Arrays.equals(a.modes(), b.modes());
    }

    private void modes() {
        for (int lane = 0; lane < LANES; lane++) {
            int bits = 0;
            for (Direction d : DIRECTIONS) {
                if (PipeLook.has(look.ends()[lane], d)) {
                    bits |= end(lane, d).config.mode.ordinal() << d.ordinal() * 2;
                }
            }
            look.modes()[lane] = bits;
        }
    }

    /** Nach einer Änderung im Menü. */
    public void settingsChanged() {
        setChanged();
        refresh();
        sync();
    }

    public void wake(@Nullable BlockPos neighbor) {
        for (End[] lane : ends) {
            for (End end : lane) {
                if (end != null && (neighbor == null || end.target().equals(neighbor))) {
                    end.wake();
                }
            }
        }
    }

    // ------------------------------------------------------------------ Laden, Speichern, Senden

    @Override
    public void onLoad() {
        super.onLoad();
        if (level.isClientSide) {
            SEEN.add(this);
            requestModelDataUpdate();
        } else {
            refreshLater();
            around(level, worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            SEEN.remove(this);
        } else {
            Lines lines = Lines.of(level);
            lines.forget(this);
            for (int lane = 0; lane < LANES; lane++) {
                if (has(lane)) {
                    lines.changed(new Node(level.dimension(), worldPosition, lane));
                }
            }
        }
    }

    private void sync() {
        boxes = null;
        shape = null;
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private CompoundTag shapeTag() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("faces", look.faces());
        tag.putInt("inside", look.inside());
        tag.putLongArray("arms", look.arms());
        tag.putLongArray("corners", look.corners());
        tag.putIntArray("exits", look.exits());
        tag.putIntArray("ends", look.ends());
        tag.putIntArray("modes", look.modes());
        if (cover != null) {
            tag.put("cover", NbtUtils.writeBlockState(cover));
        }
        return tag;
    }

    private void readShape(CompoundTag tag) {
        look = new PipeLook(Arrays.copyOf(tag.getIntArray("faces"), LANES), tag.getInt("inside"), Arrays.copyOf(tag.getLongArray("arms"), LANES),
                Arrays.copyOf(tag.getLongArray("corners"), LANES), Arrays.copyOf(tag.getIntArray("exits"), LANES),
                Arrays.copyOf(tag.getIntArray("ends"), LANES), Arrays.copyOf(tag.getIntArray("modes"), LANES));
        cover = tag.contains("cover") ? NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("cover")) : null;
        boxes = null;
        shape = null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.merge(shapeTag());
        ListTag list = new ListTag();
        for (int lane = 0; lane < LANES; lane++) {
            for (int d = 0; d < 6; d++) {
                End end = ends[lane][d];
                if (end != null) {
                    CompoundTag entry = end.config.save(registries);
                    entry.putByte("lane", (byte) lane);
                    entry.putByte("dir", (byte) d);
                    if (!end.stuck.isEmpty()) {
                        ListTag stuck = new ListTag();
                        end.stuck.forEach(stack -> stuck.add(stack.save(registries)));
                        entry.put("stuck", stuck);
                    }
                    list.add(entry);
                }
            }
        }
        tag.put("settings", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readShape(tag);
        for (Tag raw : tag.getList("settings", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            int lane = Math.clamp(entry.getByte("lane"), 0, LANES - 1);
            int d = Math.clamp(entry.getByte("dir"), 0, 5);
            End end = new End(this, lane, DIRECTIONS[d]);
            end.config.load(entry, registries);
            for (Tag stack : entry.getList("stuck", Tag.TAG_COMPOUND)) {
                ItemStack.parse(registries, stack).ifPresent(end.stuck::add);
            }
            ends[lane][d] = end;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return shapeTag();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        readShape(tag);
        requestModelDataUpdate();
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        readShape(packet.getTag());
        requestModelDataUpdate();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.of(VIEW, new View(look, cover));
    }
}
