package io.github.stanis360.schleichrohre.menu;

import io.github.stanis360.schleichrohre.Content;
import io.github.stanis360.schleichrohre.line.End;
import io.github.stanis360.schleichrohre.line.Line;
import io.github.stanis360.schleichrohre.line.Lines;
import io.github.stanis360.schleichrohre.line.Node;
import io.github.stanis360.schleichrohre.net.PipeAction;
import io.github.stanis360.schleichrohre.net.PipeState;
import io.github.stanis360.schleichrohre.part.PumpItem;
import io.github.stanis360.schleichrohre.pipe.EndConfig;
import io.github.stanis360.schleichrohre.pipe.EndConfig.Mode;
import io.github.stanis360.schleichrohre.pipe.EndConfig.Order;
import io.github.stanis360.schleichrohre.pipe.EndConfig.Redstone;
import io.github.stanis360.schleichrohre.pipe.PipeBlockEntity;
import io.github.stanis360.schleichrohre.pipe.PipeFilter;
import io.github.stanis360.schleichrohre.pipe.PipeFilter.Match;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.Nameable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Menü eines Rohrendes. Über die Liste rechts erreicht man jedes andere Ende derselben Leitung. */
public final class PipeMenu extends AbstractContainerMenu {
    public static final int PUMP_X = 177;
    public static final int PUMP_Y = 148;
    public static final int INVENTORY_X = 12;
    public static final int INVENTORY_Y = 148;
    /** Mehr Einträge verschickt die Liste nicht. */
    private static final int MOST = 200;

    /** Kopierte Einstellungen je Spieler, bis der Server neu startet. */
    private static final Map<UUID, CompoundTag> COPIED = new ConcurrentHashMap<>();

    /** Ein Eintrag in der Liste, wie ihn der Client sieht. */
    public record Entry(int id, ItemStack icon, Component name, Mode mode, End.Status status, long items, long fluids, long energy, BlockPos pos, boolean far) {}

    @Nullable
    private final ServerPlayer viewer;
    @Nullable
    private End end;
    private Level openLevel;
    private BlockPos openedAt = BlockPos.ZERO;
    private int lane;
    private int age;
    private List<End> listed = List.of();

    // Nur im Client
    public final EndConfig config = new EndConfig();
    public List<Entry> entries = List.of();
    public int selected = -1;
    public ItemStack icon = ItemStack.EMPTY;
    public Component name = Component.empty();
    public Direction side = Direction.UP;
    public int total;
    public boolean canPaste;

    public PipeMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    private PipeMenu(int id, Inventory inventory, @Nullable End end) {
        super(Content.PIPE_MENU.get(), id);
        this.end = end;
        this.viewer = inventory.player instanceof ServerPlayer player ? player : null;
        if (end != null) {
            openLevel = end.pipe.getLevel();
            openedAt = end.pipe.getBlockPos();
            lane = end.lane;
        }
        addSlot(new PumpSlot(viewer == null ? new SimpleContainer(1) : new PumpContainer()));
        for (int row = 0; row < 3; row++) {
            for (int x = 0; x < 9; x++) {
                addSlot(new Slot(inventory, 9 + row * 9 + x, INVENTORY_X + x * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int x = 0; x < 9; x++) {
            addSlot(new Slot(inventory, x, INVENTORY_X + x * 18, INVENTORY_Y + 57));
        }
    }

    /** {@code lane} -1: irgendeine Farbe in diesem Block, die mit einem Ende in Richtung {@code dir} zuerst. */
    public static void open(ServerPlayer player, PipeBlockEntity pipe, int lane, Direction dir) {
        End found = null;
        for (int i = 0; i < 5 && found == null; i++) {
            if (lane < 0 || lane == i) {
                found = pipe.endAt(i, dir);
            }
        }
        BlockPos pos = pipe.getBlockPos();
        for (int i = 0; i < 5 && found == null; i++) {
            if (pipe.has(i) && (lane < 0 || lane == i)) {
                Node here = new Node(pipe.getLevel().dimension(), pos, i);
                Line line = Lines.of(pipe.getLevel()).lineOf(here);
                if (line != null) {
                    Map<Node, Integer> steps = line.distances(here);
                    found = line.ends().stream().min(Comparator.comparingInt(e -> steps.getOrDefault(e.node(), Integer.MAX_VALUE))).orElse(null);
                }
            }
        }
        if (found == null) {
            player.displayClientMessage(Component.translatable("message.schleichrohre.no_end"), true);
            return;
        }
        End start = found;
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> {
            PipeMenu menu = new PipeMenu(id, inventory, start);
            menu.openLevel = pipe.getLevel();
            menu.openedAt = pos;
            return menu;
        }, Component.translatable("gui.schleichrohre.title")));
        if (player.containerMenu instanceof PipeMenu menu) {
            menu.send();
        }
    }

    public static PipeMenu forTest(ServerPlayer player, End end) {
        return new PipeMenu(0, player.getInventory(), end);
    }

    @Nullable
    public End end() {
        return end != null && !end.pipe.isRemoved() && end.pipe.endAt(end.lane, end.dir) == end ? end : null;
    }

    @Nullable
    private Line line() {
        End now = end();
        return now == null ? null : Lines.of(now.pipe.getLevel()).lineOf(now.node());
    }

    @Override
    public boolean stillValid(Player player) {
        return viewer == null || end() != null && player.level() == openLevel && player.canInteractWithBlock(openedAt, 4) && openLevel.getBlockEntity(openedAt) instanceof PipeBlockEntity;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (viewer != null && ++age % 10 == 0) {
            send();
        }
    }

    // ------------------------------------------------------------------ Server

    public void act(ServerPlayer player, PipeAction action) {
        End now = end();
        if (now == null) {
            return;
        }
        EndConfig c = now.config;
        int value = action.value();
        switch (action.op()) {
            case MODE -> c.mode = Mode.values()[Math.clamp(value, 0, 2)];
            case KIND -> {
                switch (value) {
                    case End.ITEMS -> c.items = !c.items;
                    case End.FLUIDS -> c.fluids = !c.fluids;
                    default -> c.energy = !c.energy;
                }
            }
            case FILTER -> {
                if (value < 0 || value >= PipeFilter.SIZE) {
                    addPattern(c.filter, action.stack());
                } else {
                    c.filter.patterns.set(value, action.stack().copyWithCount(1));
                }
            }
            case DENY -> c.filter.deny = !c.filter.deny;
            case MATCH -> c.filter.match = Match.values()[Math.floorMod(value, Match.values().length)];
            case KEEP -> c.keep = Mth.clamp(value, 0, EndConfig.MAX_KEEP);
            case ORDER -> c.order = Order.values()[Math.floorMod(value, 3)];
            case PRIORITY -> c.priority = Mth.clamp(value, -EndConfig.MAX_PRIORITY, EndConfig.MAX_PRIORITY);
            case REDSTONE -> c.redstone = Redstone.values()[Math.floorMod(value, 3)];
            case COPY -> COPIED.put(player.getUUID(), c.save(player.registryAccess()));
            case PASTE -> {
                CompoundTag copied = COPIED.get(player.getUUID());
                if (copied != null) {
                    c.paste(copied, player.registryAccess());
                }
            }
            case SELECT -> {
                if (value >= 0 && value < listed.size()) {
                    End next = listed.get(value);
                    Line line = line();
                    if (line != null && line.ends().contains(next)) {
                        end = next;
                    }
                }
            }
        }
        if (action.op() != PipeAction.Op.SELECT && action.op() != PipeAction.Op.COPY) {
            changed(now);
        }
        broadcastChanges();
        send();
    }

    private static void addPattern(PipeFilter filter, ItemStack stack) {
        int free = -1;
        for (int i = 0; i < PipeFilter.SIZE; i++) {
            ItemStack there = filter.patterns.get(i);
            if (there.isEmpty()) {
                free = free < 0 ? i : free;
            } else if (ItemStack.isSameItemSameComponents(there, stack)) {
                return;
            }
        }
        if (free >= 0 && !stack.isEmpty()) {
            filter.patterns.set(free, stack.copyWithCount(1));
        }
    }

    private void changed(End now) {
        now.pipe.settingsChanged();
        Line line = Lines.of(now.pipe.getLevel()).lineOf(now.node());
        if (line != null) {
            line.settingsChanged();
        }
    }

    private void send() {
        End now = end();
        Line line = line();
        if (viewer == null || now == null || line == null) {
            return;
        }
        long time = Lines.of(openLevel).time();
        CompoundTag tag = now.config.save(viewer.registryAccess());
        BlockState state = now.pipe.getLevel().getBlockState(now.target());
        tag.put("icon", icon(now).saveOptional(viewer.registryAccess()));
        tag.putString("name", Component.Serializer.toJson(name(now, state), viewer.registryAccess()));
        tag.putByte("side", (byte) now.dir.getOpposite().ordinal());
        tag.putByte("lane", (byte) lane);
        tag.putBoolean("paste", COPIED.containsKey(viewer.getUUID()));
        List<End> all = new ArrayList<>(line.ends());
        all.sort(Comparator.comparingInt((End e) -> e.config.mode == Mode.TAKE ? 0 : e.config.mode == Mode.PUT ? 1 : 2)
                .thenComparingInt(e -> e.pipe.getLevel() == openLevel ? 0 : 1).thenComparingDouble(e -> e.target().distSqr(openedAt)).thenComparingLong(e -> e.target().asLong())
                .thenComparing(e -> e.dir));
        listed = all.size() > MOST ? List.copyOf(all.subList(0, MOST)) : List.copyOf(all);
        ListTag list = new ListTag();
        for (End e : listed) {
            CompoundTag entry = new CompoundTag();
            entry.put("icon", icon(e).saveOptional(viewer.registryAccess()));
            entry.putString("name", Component.Serializer.toJson(name(e, e.pipe.getLevel().getBlockState(e.target())), viewer.registryAccess()));
            entry.putByte("mode", (byte) e.config.mode.ordinal());
            entry.putByte("status", (byte) e.status(time).ordinal());
            entry.putLong("items", e.rate(End.ITEMS, time));
            entry.putLong("fluids", e.rate(End.FLUIDS, time));
            entry.putLong("energy", e.rate(End.ENERGY, time));
            entry.putLong("pos", e.target().asLong());
            entry.putBoolean("far", e.pipe.getLevel() != openLevel);
            list.add(entry);
        }
        tag.put("list", list);
        tag.putInt("selected", listed.indexOf(now));
        tag.putInt("total", all.size());
        PacketDistributor.sendToPlayer(viewer, new PipeState(containerId, tag));
    }

    private static ItemStack icon(End end) {
        BlockPos pos = end.target();
        BlockState state = end.pipe.getLevel().getBlockState(pos);
        ItemStack stack = new ItemStack(state.getBlock());
        return stack.isEmpty() ? new ItemStack(Content.PIPE_ITEM.get()) : stack;
    }

    private static Component name(End end, BlockState state) {
        return end.pipe.getLevel().getBlockEntity(end.target()) instanceof Nameable named && named.hasCustomName() ? named.getCustomName() : state.getBlock().getName();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack before = stack.copy();
        if (index == 0) {
            if (!moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (stack.getItem() instanceof PumpItem) {
            if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Kein Platz zum Ablegen, darum wird der Gegenstand zum Filter.
            End now = end();
            if (now != null) {
                addPattern(now.config.filter, stack);
                changed(now);
                send();
            }
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack, before);
        return before;
    }

    // ------------------------------------------------------------------ Client

    public void receive(CompoundTag tag) {
        var registries = slots.get(1).container instanceof Inventory inventory ? inventory.player.registryAccess() : null;
        if (registries == null) {
            return;
        }
        config.load(tag, registries);
        icon = ItemStack.parseOptional(registries, tag.getCompound("icon"));
        name = Component.Serializer.fromJson(tag.getString("name"), registries);
        side = Direction.values()[Math.clamp(tag.getByte("side"), 0, 5)];
        lane = tag.getByte("lane");
        canPaste = tag.getBoolean("paste");
        List<Entry> list = new ArrayList<>();
        for (Tag raw : tag.getList("list", Tag.TAG_COMPOUND)) {
            CompoundTag e = (CompoundTag) raw;
            list.add(new Entry(list.size(), ItemStack.parseOptional(registries, e.getCompound("icon")), Component.Serializer.fromJson(e.getString("name"), registries),
                    Mode.values()[Math.clamp(e.getByte("mode"), 0, 2)], End.Status.values()[Math.clamp(e.getByte("status"), 0, 3)],
                    e.getLong("items"), e.getLong("fluids"), e.getLong("energy"), BlockPos.of(e.getLong("pos")), e.getBoolean("far")));
        }
        entries = list;
        selected = tag.getInt("selected");
        total = tag.getInt("total");
    }

    public int lane() {
        return lane;
    }

    /** Zeigt immer die Pumpe des gerade gewählten Endes. */
    private final class PumpContainer implements Container {
        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return getItem(0).isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            End now = end();
            return now == null ? ItemStack.EMPTY : now.config.pump;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            End now = end();
            if (now == null || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = now.config.pump.split(amount);
            setChanged();
            return out;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return removeItem(slot, 1);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            End now = end();
            if (now != null) {
                now.config.pump = stack;
                setChanged();
            }
        }

        @Override
        public void setChanged() {
            End now = end();
            if (now != null) {
                if (now.config.pump.isEmpty()) {
                    now.config.pump = ItemStack.EMPTY;
                }
                now.pipe.setChanged();
                now.reset();
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            setItem(0, ItemStack.EMPTY);
        }
    }

    private static final class PumpSlot extends Slot {
        PumpSlot(Container container) {
            super(container, 0, PUMP_X, PUMP_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.getItem() instanceof PumpItem;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
