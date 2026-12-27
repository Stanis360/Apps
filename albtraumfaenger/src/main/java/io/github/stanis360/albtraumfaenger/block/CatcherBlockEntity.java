package io.github.stanis360.albtraumfaenger.block;

import io.github.stanis360.albtraumfaenger.DreamConfig;
import io.github.stanis360.albtraumfaenger.ModContent;
import io.github.stanis360.albtraumfaenger.entity.NightmareEntity;
import io.github.stanis360.albtraumfaenger.logic.DreamMath;
import io.github.stanis360.albtraumfaenger.logic.Fear;
import io.github.stanis360.albtraumfaenger.logic.Nightmare;
import io.github.stanis360.albtraumfaenger.menu.CatcherMenu;
import io.github.stanis360.albtraumfaenger.player.DreamEvents;
import io.github.stanis360.albtraumfaenger.player.Gifts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Hält die Ängste, den gefangenen Albtraum und die Nachtwache. */
public final class CatcherBlockEntity extends BlockEntity implements MenuProvider {
    public static final int NET_SLOT = DreamMath.MAX_FEARS;
    public static final int PLUSH_SLOT = NET_SLOT + 1;
    public static final int WATCH_SLOT = NET_SLOT + 2;
    public static final int FIRST_OUTPUT_SLOT = NET_SLOT + 3;
    public static final int SLOTS = FIRST_OUTPUT_SLOT + 4;
    /** So nah muss das Bett stehen. */
    public static final int BED_RANGE = 8;
    public static final Loaded<CatcherBlockEntity> ALL = new Loaded<>();

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < NET_SLOT) {
                Fear fear = ModContent.fearOf(stack);
                return fear != null && slot < DreamMath.fearSlots(tier()) && slotOf(fear, slot) < 0;
            }
            return switch (slot) {
                case NET_SLOT -> netTier(stack) > 0;
                case PLUSH_SLOT -> stack.is(ModContent.PLUSH.get());
                case WATCH_SLOT -> stack.has(ModContent.NIGHTMARE.get());
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == NET_SLOT) {
                depth = Math.min(depth, maxDepth());
            }
            if (slot == WATCH_SLOT) {
                watch = 0;
            }
            changed();
        }
    };

    private int depth = 1;
    private double watch;
    @Nullable
    private Nightmare dream;
    private boolean beaten;
    private double tired = 1;
    @Nullable
    private NightmareEntity body;

    public CatcherBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.CATCHER_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Zustand

    public ItemStackHandler items() {
        return items;
    }

    private static int netTier(ItemStack stack) {
        for (int i = 0; i < ModContent.NETS.size(); i++) {
            if (stack.is(ModContent.NETS.get(i).get())) {
                return i + 2;
            }
        }
        return 0;
    }

    public int tier() {
        return Math.max(1, netTier(items.getStackInSlot(NET_SLOT)));
    }

    public int maxDepth() {
        return DreamMath.maxDepth(tier());
    }

    public int depth() {
        return depth;
    }

    public void setDepth(int value) {
        depth = Mth.clamp(value, 1, maxDepth());
        changed();
    }

    public int courage() {
        return DreamMath.BASE_COURAGE + items.getStackInSlot(PLUSH_SLOT).getCount();
    }

    @Nullable
    public Nightmare dream() {
        return dream;
    }

    public boolean beaten() {
        return beaten;
    }

    public double tired() {
        return tired;
    }

    public double watchShare() {
        return watch / DreamMath.WATCH_TICKS;
    }

    @Nullable
    public Nightmare watcher() {
        return items.getStackInSlot(WATCH_SLOT).get(ModContent.NIGHTMARE.get());
    }

    private int slotOf(Fear fear, int except) {
        for (int i = 0; i < NET_SLOT; i++) {
            if (i != except && ModContent.fearOf(items.getStackInSlot(i)) == fear) {
                return i;
            }
        }
        return -1;
    }

    /** Alles, was gerade im Netz hängt, auch wenn es noch nicht für einen Traum reicht. */
    public List<Fear> fears() {
        List<Fear> fears = new ArrayList<>();
        for (int i = 0; i < DreamMath.fearSlots(tier()); i++) {
            Fear fear = ModContent.fearOf(items.getStackInSlot(i));
            if (fear != null) {
                fears.add(fear);
            }
        }
        return fears;
    }

    public boolean enoughFear() {
        int cost = DreamMath.fearCost(depth);
        for (int i = 0; i < DreamMath.fearSlots(tier()); i++) {
            int count = items.getStackInSlot(i).getCount();
            if (count > 0 && count < cost) {
                return false;
            }
        }
        return !fears().isEmpty();
    }

    public boolean canDream() {
        return dream == null && enoughFear();
    }

    public Direction facing() {
        return getBlockState().getValue(CatcherBlock.FACING);
    }

    /** Mitte des Reifens in der Welt. */
    public Vec3 ringCenter() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, ringHeight(tier()), 0);
    }

    /** Höhe der Reifenmitte über dem Boden des Blocks. Darunter hängen die Federn. */
    public static float ringHeight(int tier) {
        return DreamMath.ringRadius(tier) * 1.35f + 1.9f;
    }

    // ---------------------------------------------------------------- Träumen

    @Nullable
    public static CatcherBlockEntity nearBed(Player player, BlockPos bed) {
        CatcherBlockEntity best = null;
        double distance = BED_RANGE * BED_RANGE;
        for (CatcherBlockEntity catcher : ALL.in(player.level())) {
            double d = catcher.worldPosition.distSqr(bed);
            if (d <= distance && catcher.canDream()) {
                best = catcher;
                distance = d;
            }
        }
        return best;
    }

    public void beginDream(double tiredness) {
        if (!canDream()) {
            return;
        }
        List<Fear> fears = fears();
        int cost = DreamMath.fearCost(depth);
        for (int i = 0; i < DreamMath.fearSlots(tier()); i++) {
            items.extractItem(i, cost, false);
        }
        dream = new Nightmare(fears, depth);
        beaten = false;
        tired = tiredness;
        changed();
    }

    /** Weckt den Albtraum. Ab jetzt kämpft er gegen diesen Spieler. */
    public void wake(ServerPlayer player) {
        if (dream == null || beaten || body == null || body.isRemoved()) {
            return;
        }
        if (DreamConfig.FIGHTS.get()) {
            body.startFight(player, courage());
        } else {
            body.setBeaten();
            fightWon(player);
        }
    }

    public void fightWon(ServerPlayer player) {
        if (dream == null) {
            return;
        }
        beaten = true;
        DreamEvents.award(player, "first_win");
        if (dream.depth() >= DreamMath.GIFT_DEPTH) {
            dream.fears().forEach(fear -> Gifts.give(player, fear));
        }
        if (dream.depth() >= 50) {
            DreamEvents.award(player, "deep_50");
        }
        if (dream.depth() >= 100 && dream.fears().size() == DreamMath.MAX_FEARS) {
            DreamEvents.award(player, "deep_100");
        }
        changed();
    }

    /** Verloren: Der Albtraum entwischt, ein Splitter bleibt als Trost. */
    public void fightLost(ServerPlayer player) {
        if (dream != null) {
            ItemHandlerHelper.giveItemToPlayer(player, ModContent.SHARDS.get(dream.main()).toStack());
        }
        forget();
    }

    private void forget() {
        dream = null;
        beaten = false;
        body = null;
        changed();
    }

    /** Auflösen für Splitter oder zähmen. */
    public void claim(Player player, boolean tame) {
        if (dream == null || !beaten || level == null) {
            return;
        }
        List<ItemStack> loot = tame ? List.of(ModContent.tamed(dream)) : loot(dream, tired);
        NightmareEntity old = body;
        forget();
        if (old != null) {
            old.farewell(tame);
        }
        loot.forEach(stack -> ItemHandlerHelper.giveItemToPlayer(player, stack));
        if (tame && player instanceof ServerPlayer server) {
            DreamEvents.award(server, "first_tamed");
        }
    }

    /** Splitter, gleichmäßig auf die Ängste verteilt, dazu Perlen aus der Tiefe. */
    public static List<ItemStack> loot(Nightmare dream, double tired) {
        List<ItemStack> loot = new ArrayList<>();
        int kinds = dream.fears().size();
        int shards = (int) Math.round(DreamMath.shards(dream.depth(), kinds, tired) * DreamConfig.SHARDS.get());
        for (int i = 0; i < kinds; i++) {
            split(loot, ModContent.SHARDS.get(dream.fears().get(i)).toStack(), shards / kinds + (i < shards % kinds ? 1 : 0));
        }
        split(loot, ModContent.PEARL.toStack(), DreamMath.pearls(dream.depth(), kinds));
        return loot;
    }

    private static void split(List<ItemStack> loot, ItemStack kind, int count) {
        for (int rest = count; rest > 0; rest -= kind.getMaxStackSize()) {
            loot.add(kind.copyWithCount(Math.min(rest, kind.getMaxStackSize())));
        }
    }

    // ---------------------------------------------------------------- Ablauf

    void serverTick() {
        if (dream != null && (body == null || body.isRemoved()) && level instanceof ServerLevel server) {
            body = NightmareEntity.hang(server, this, dream, beaten);
        }
        Nightmare watcher = watcher();
        if (watcher == null) {
            return;
        }
        if (watch < DreamMath.WATCH_TICKS) {
            watch += DreamConfig.WATCH_SPEED.get();
            if (level.getGameTime() % 20 == 0) {
                changed();
            }
        } else if (store(watchLoot(watcher))) {
            watch = 0;
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5f, 1.2f);
            changed();
        }
    }

    /** Die Nachtwache bringt halb so viel wie selbst träumen, Perlen mit entsprechender Wahrscheinlichkeit. */
    private List<ItemStack> watchLoot(Nightmare watcher) {
        List<ItemStack> loot = new ArrayList<>();
        for (ItemStack stack : loot(watcher, 1)) {
            int half = stack.getCount() / 2 + (stack.getCount() % 2 == 1 && level.random.nextBoolean() ? 1 : 0);
            if (half > 0) {
                loot.add(stack.copyWithCount(half));
            }
        }
        return loot;
    }

    private boolean store(List<ItemStack> loot) {
        ItemStackHandler trial = new ItemStackHandler(SLOTS - FIRST_OUTPUT_SLOT);
        for (int i = 0; i < trial.getSlots(); i++) {
            trial.setStackInSlot(i, items.getStackInSlot(FIRST_OUTPUT_SLOT + i).copy());
        }
        for (ItemStack stack : loot) {
            if (!ItemHandlerHelper.insertItemStacked(trial, stack, false).isEmpty()) {
                return false;
            }
        }
        for (int i = 0; i < trial.getSlots(); i++) {
            items.setStackInSlot(FIRST_OUTPUT_SLOT + i, trial.getStackInSlot(i));
        }
        return true;
    }

    /** Rohre füllen Ängste nach und holen Splitter ab. */
    public IItemHandler automationItems() {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return SLOTS;
            }

            @Override
            public ItemStack getStackInSlot(int slot) {
                return items.getStackInSlot(slot);
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return slot < NET_SLOT ? items.insertItem(slot, stack, simulate) : stack;
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return slot >= FIRST_OUTPUT_SLOT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return items.getSlotLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot < NET_SLOT && items.isItemValid(slot, stack);
            }
        };
    }

    void dropItems() {
        if (level != null) {
            for (int i = 0; i < SLOTS; i++) {
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, items.getStackInSlot(i));
            }
        }
    }

    // ---------------------------------------------------------------- Laden, Speichern, Übertragen

    @Override
    public void onLoad() {
        super.onLoad();
        ALL.add(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        ALL.remove(this);
        if (body != null) {
            body.discard();
            body = null;
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        ALL.remove(this);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        tag.putInt("depth", depth);
        tag.putDouble("watch", watch);
        if (dream != null) {
            Nightmare.CODEC.encodeStart(NbtOps.INSTANCE, dream).ifSuccess(encoded -> tag.put("dream", encoded));
            tag.putBoolean("beaten", beaten);
            tag.putDouble("tired", tired);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
        depth = Math.max(1, tag.getInt("depth"));
        watch = tag.getDouble("watch");
        dream = tag.contains("dream") ? Nightmare.CODEC.parse(NbtOps.INSTANCE, tag.get("dream")).result().orElse(null) : null;
        beaten = dream != null && tag.getBoolean("beaten");
        tired = dream != null ? tag.getDouble("tired") : 1;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CatcherMenu(id, inventory, this);
    }
}
