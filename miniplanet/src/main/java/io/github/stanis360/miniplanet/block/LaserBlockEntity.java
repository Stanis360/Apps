package io.github.stanis360.miniplanet.block;

import io.github.stanis360.miniplanet.ModContent;
import io.github.stanis360.miniplanet.PlanetConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Schießt Blöcke aus dem nächsten Planeten und legt die Beute in angrenzende Kisten. Strom kommt vom Anker. */
public final class LaserBlockEntity extends BlockEntity {
    public static final int RANGE = 16;
    public static final int MAX_FORTUNE = 3;
    private static final int BUFFER_SLOTS = 18;
    private static final int SEARCH_INTERVAL = 40;
    private static final int PUSH_INTERVAL = 8;
    private static final int BEAM_SYNC_INTERVAL = 10;

    public enum Status { NO_PLANET, WORKING, NO_ENERGY, FULL, WAITING }

    private final ItemStackHandler buffer = new ItemStackHandler(BUFFER_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final IItemHandler output = new IItemHandler() {
        @Override
        public int getSlots() {
            return BUFFER_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return buffer.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return buffer.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return buffer.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    };

    @Nullable
    private BlockPos anchorPos;
    @Nullable
    private BlockPos target;
    private double progress;
    private int fortune;
    private boolean melt;
    private Status status = Status.NO_PLANET;
    private boolean dirtyForClient;
    private long lastBeamSync;

    public LaserBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.LASER_ENTITY.get(), pos, state);
    }

    public LaserTier tier() {
        return ((LaserBlock) getBlockState().getBlock()).tier;
    }

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        // Versatz je Position, damit viele Laser nicht alle im selben Tick suchen und auswerfen.
        long time = server.getGameTime() + (worldPosition.asLong() & 63);
        if (time % PUSH_INTERVAL == 0) {
            pushToNeighbours(server);
        }
        AnchorBlockEntity anchor = anchor(server, time);
        if (anchor == null) {
            setStatus(Status.NO_PLANET);
        } else {
            double rate = tier().blocksPerTick * PlanetConfig.LASER_SPEED.get();
            progress = Math.min(progress + rate, Math.max(1, rate * 2));
            while (progress >= 1 && harvest(server, anchor)) {
                progress -= 1;
            }
        }
        if (dirtyForClient && server.getGameTime() - lastBeamSync >= BEAM_SYNC_INTERVAL) {
            dirtyForClient = false;
            lastBeamSync = server.getGameTime();
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Nullable
    private AnchorBlockEntity anchor(ServerLevel server, long time) {
        if (anchorPos != null && server.isLoaded(anchorPos)
                && server.getBlockEntity(anchorPos) instanceof AnchorBlockEntity anchor) {
            return anchor;
        }
        anchorPos = null;
        if (time % SEARCH_INTERVAL != 0) {
            return null;
        }
        AnchorBlockEntity nearest = null;
        double best = RANGE * RANGE + 0.5;
        int chunkX = worldPosition.getX() >> 4;
        int chunkZ = worldPosition.getZ() >> 4;
        for (int x = chunkX - 1; x <= chunkX + 1; x++) {
            for (int z = chunkZ - 1; z <= chunkZ + 1; z++) {
                LevelChunk chunk = server.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof AnchorBlockEntity anchor) {
                        double distance = anchor.getBlockPos().distSqr(worldPosition);
                        if (distance < best) {
                            best = distance;
                            nearest = anchor;
                        }
                    }
                }
            }
        }
        anchorPos = nearest == null ? null : nearest.getBlockPos();
        return nearest;
    }

    private boolean harvest(ServerLevel server, AnchorBlockEntity anchor) {
        BlockPos pos = anchor.findHarvestTarget(server);
        if (pos == null) {
            setStatus(Status.WAITING);
            return false;
        }
        BlockState state = server.getBlockState(pos);
        boolean melting = melt && state.is(ModContent.FILLER);
        List<ItemStack> drops = melting ? List.of() : Block.getDrops(state, server, pos, null, null, tool(server));
        if (!canStore(drops)) {
            setStatus(Status.FULL);
            return false;
        }
        if (!anchor.useEnergy(tier().energyPerBlock)) {
            setStatus(Status.NO_ENERGY);
            return false;
        }
        if (server.getGameTime() % 20 < 2) {
            server.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        }
        server.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (melting) {
            anchor.addMass(1);
        }
        for (ItemStack drop : drops) {
            ItemHandlerHelper.insertItemStacked(buffer, drop, false);
        }
        target = pos;
        dirtyForClient = true;
        setStatus(Status.WORKING);
        return true;
    }

    private ItemStack tool(ServerLevel server) {
        ItemStack tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (fortune > 0) {
            tool.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), fortune);
        }
        return tool;
    }

    private boolean canStore(List<ItemStack> drops) {
        if (drops.isEmpty()) {
            return true;
        }
        if (drops.size() == 1) {
            return ItemHandlerHelper.insertItemStacked(buffer, drops.getFirst(), true).isEmpty();
        }
        // Mehrere Stapel könnten um denselben Platz streiten, darum so viele freie Plätze verlangen.
        int free = 0;
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            if (buffer.getStackInSlot(i).isEmpty()) {
                free++;
            }
        }
        return free >= drops.size();
    }

    private void pushToNeighbours(ServerLevel server) {
        for (Direction side : Direction.values()) {
            BlockPos pos = worldPosition.relative(side);
            if (!server.isLoaded(pos) || server.getBlockEntity(pos) instanceof AnchorBlockEntity) {
                continue;
            }
            IItemHandler handler = server.getCapability(Capabilities.ItemHandler.BLOCK, pos, side.getOpposite());
            if (handler == null) {
                continue;
            }
            for (int slot = 0; slot < BUFFER_SLOTS; slot++) {
                ItemStack stack = buffer.getStackInSlot(slot);
                if (!stack.isEmpty()) {
                    ItemStack rest = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
                    if (rest.getCount() != stack.getCount()) {
                        buffer.setStackInSlot(slot, rest);
                    }
                }
            }
        }
    }

    public boolean installLens(ItemStack stack) {
        if (stack.is(ModContent.FORTUNE_LENS) && fortune < MAX_FORTUNE) {
            fortune++;
        } else if (stack.is(ModContent.MELT_LENS) && !melt) {
            melt = true;
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    public List<ItemStack> removeLenses() {
        List<ItemStack> lenses = new ArrayList<>();
        if (fortune > 0) {
            lenses.add(ModContent.FORTUNE_LENS.toStack(fortune));
        }
        if (melt) {
            lenses.add(ModContent.MELT_LENS.toStack());
        }
        fortune = 0;
        melt = false;
        setChanged();
        return lenses;
    }

    public Component describe() {
        return Component.translatable("message.miniplanet.laser",
                Component.translatable("message.miniplanet.laser." + status.name().toLowerCase(java.util.Locale.ROOT)),
                fortune, MAX_FORTUNE,
                Component.translatable(melt ? "gui.yes" : "gui.no"));
    }

    public void dropContents() {
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            drop(buffer.getStackInSlot(i));
        }
        removeLenses().forEach(this::drop);
    }

    private void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    private void setStatus(Status newStatus) {
        if (status != newStatus) {
            // Kurzes Warten auf Nachwuchs soll den Strahl nicht flackern lassen, der Client blendet ihn selbst aus.
            status = newStatus;
            dirtyForClient = true;
        }
    }

    /** Ziel des Strahls, nur auf dem Client befüllt. {@code null} heißt kein Strahl. */
    @Nullable
    public BlockPos beamTarget() {
        return status == Status.WORKING || status == Status.WAITING ? target : null;
    }

    public Status status() {
        return status;
    }

    public IItemHandler automationItems() {
        return output;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("buffer", buffer.serializeNBT(registries));
        tag.putInt("fortune", fortune);
        tag.putBoolean("melt", melt);
        tag.putDouble("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("status")) {
            status = Status.values()[tag.getInt("status")];
            target = NbtUtils.readBlockPos(tag, "target").orElse(null);
            return;
        }
        buffer.deserializeNBT(registries, tag.getCompound("buffer"));
        fortune = tag.getInt("fortune");
        melt = tag.getBoolean("melt");
        progress = tag.getDouble("progress");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("status", status.ordinal());
        if (target != null) {
            tag.put("target", NbtUtils.writeBlockPos(target));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
