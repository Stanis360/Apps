package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.data.Ledger;
import io.github.stanis360.stahlhimmel.data.Recipes;
import io.github.stanis360.stahlhimmel.data.Stock;
import io.github.stanis360.stahlhimmel.data.Tank;
import io.github.stanis360.stahlhimmel.data.Upgrade;
import io.github.stanis360.stahlhimmel.menu.MachineMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Gemeinsamer Kern aller Maschinen: Stufe, Fächer, Strom, Auswahl und Status.
 * Die Unterklassen legen in {@link #work()} nur noch fest, was in einem Tick passiert.
 */
public abstract class Machine extends BlockEntity implements MenuProvider {
    private static final Set<Machine> LOADED = ConcurrentHashMap.newKeySet();
    /** Dasselbe auf der Seite des Spielers, für die Geräusche. */
    public static final Set<Machine> SEEN = ConcurrentHashMap.newKeySet();

    /** So viel schneller macht ein Weltchip. */
    protected static final int CHIP = 4;

    public final Kind kind;
    protected final ItemStackHandler items;
    protected final MachineEnergy energy = new MachineEnergy(this);
    private final IItemHandler automation = new Automation();
    /** Erzeugtes, das noch in kein Ausgabefach passt. Solange hier etwas liegt, steht die Maschine. */
    private final List<ItemStack> waiting = new ArrayList<>();
    protected int tier;
    /** Kennung des gewählten Knopfs, leer heißt: der erste. */
    protected String choice = "";
    protected int progress;
    protected int duration = 1;
    /** Strom, den die Maschine gerade pro Tick macht oder braucht. */
    protected int flow;
    protected Status status = Status.NEED;
    /** Was gerade fehlt, für den Status. Bei Flüssigkeiten steht das Item leer. */
    protected Item missingItem = Items.AIR;
    protected Fluid missingFluid = Fluids.EMPTY;
    protected int needed;
    protected final List<Tank> tanksIn;
    protected final List<Tank> tanksOut;
    private final IFluidHandler fluids = new FluidAutomation();
    /** Ein Weltchip steckt drin: viermal so schnell, ohne mehr Strom. */
    private boolean chipped;
    private boolean dirtyForClient;
    private int told;
    private int shown;

    protected Machine(Kind kind, BlockPos pos, BlockState state) {
        super(ModContent.entityType(kind), pos, state);
        this.kind = kind;
        tier = kind.minTier;
        tanksIn = Stream.generate(() -> new Tank(kind.tankSize())).limit(kind.tanksIn).toList();
        tanksOut = Stream.generate(() -> new Tank(kind.tankSize())).limit(kind.tanksOut).toList();
        items = new ItemStackHandler(kind.inputs + kind.outputs) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot < kind.inputs && accepts(slot, stack);
            }

            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
                if (slot < kind.inputs) {
                    inputChanged();
                }
            }
        };
    }

    public static Machine create(Kind kind, BlockPos pos, BlockState state) {
        return switch (kind) {
            case STEAM_TURBINE -> new Generators.SteamTurbine(pos, state);
            case GAS_ENGINE -> new Generators.GasEngine(pos, state);
            case HEAT_RECOVERY -> new Generators.HeatRecovery(pos, state);
            case DRILL, SCRAPYARD, BRINE_BASIN -> new Source(kind, pos, state);
            case WELL -> new Well(pos, state);
            case WORLD_MACHINE -> new WorldMachine(pos, state);
            case CONTROL_ROOM -> new ControlRoom(pos, state);
            case STAR_CORE -> new Generators.StarCore(pos, state);
            case FURNACE -> new Furnace(pos, state);
            default -> kind.isPlant() ? new Plant(kind, pos, state) : new Worker(kind, pos, state);
        };
    }

    // --- Was die einzelnen Maschinen festlegen ---

    protected abstract Status work();

    /** Läuft auch dann, wenn die Maschine gerade steht. */
    protected void beforeWork() {
    }

    protected final boolean hasChosen() {
        return !choice.isEmpty();
    }

    protected boolean accepts(int slot, ItemStack stack) {
        return true;
    }

    /** Strenger als {@link #accepts}: gilt nur für Kabel und Trichter, damit sie eine Maschine nicht verstopfen. */
    protected boolean acceptsFromOutside(int slot, ItemStack stack) {
        return true;
    }

    protected boolean accepts(FluidStack fluid) {
        return level == null || Recipes.uses(level, kind, fluid);
    }

    protected void inputChanged() {}

    public List<Option> options() {
        return List.of();
    }

    /** Zeile unter dem Status. */
    public Component detail() {
        return Component.empty();
    }

    /** Eine Zahl, die das Menü zusätzlich kennt. */
    public long extra() {
        return 0;
    }

    public void setExtra(long value) {}

    /** Schleichen und Rechtsklick. Bei false öffnet sich das Menü. */
    public boolean handUse(Player player) {
        return false;
    }

    protected final Status needItem(Item item) {
        missingItem = item;
        return Status.NEED_ITEM;
    }

    protected final Status needFluid(Fluid fluid) {
        missingFluid = fluid;
        return Status.NEED_FLUID;
    }

    protected final Status needTier(int tier) {
        needed = tier;
        return Status.NEED_TIER;
    }

    protected final Status noPower() {
        return energy.weak() ? Status.WEAK_POWER : Status.NO_POWER;
    }

    // --- Ablauf ---

    public final void serverTick() {
        Status before = status;
        beforeWork();
        if (level.hasNeighborSignal(worldPosition)) {
            status = Status.PAUSED;
            flow = 0;
        } else if (!waiting.isEmpty() && !deliver()) {
            status = Status.FULL;
            flow = 0;
        } else {
            status = work();
            if (status != Status.RUNNING) {
                flow = 0;
            }
        }
        if (kind.power == Kind.Power.MAKES) {
            pushEnergy();
        }
        if (kind.outputs > 0 && level.getGameTime() % (tier >= Kind.MAX_TIER ? 1 : 5) == 0) {
            pushItems();
        }
        if (before != status) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        // Auch was fehlt, damit es schon beim Anschauen dasteht.
        if (told != (told = Objects.hash(status, needed, missingItem, missingFluid))) {
            dirtyForClient = true;
        }
        if (level.getGameTime() % 4 == 0 && shown != (shown = shownItems())) {
            dirtyForClient = true;
        }
        if (dirtyForClient && level.getGameTime() % 4 == 0) {
            dirtyForClient = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Welche Sorten von außen zu sehen sind. Nur wenn sich das ändert, erfährt es der Client. */
    private int shownItems() {
        int hash = 0;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            hash = hash * 31 + BuiltInRegistries.ITEM.getId(items.getStackInSlot(slot).getItem());
        }
        return hash;
    }

    /** Verbraucht Strom und zählt hoch. Wahr, sobald der Arbeitsgang fertig ist. */
    protected final boolean advance(int ticks, int fePerTick) {
        duration = Math.max(1, ticks);
        flow = fePerTick;
        energy.take(fePerTick, false);
        setChanged();
        progress += chipped ? CHIP : 1;
        if (progress < duration) {
            return false;
        }
        progress = 0;
        return true;
    }

    protected final boolean powered(int fePerTick) {
        return energy.stored >= fePerTick;
    }

    protected final void produce(List<ItemStack> stacks) {
        Ledger ledger = level instanceof ServerLevel server ? Ledger.of(server.getServer()) : null;
        for (ItemStack stack : stacks) {
            if (ledger != null && kind != Kind.WORLD_MACHINE) {
                ledger.note(stack);
            }
            for (ItemStack rest = stack.copy(); !rest.isEmpty();) {
                waiting.add(rest.split(rest.getMaxStackSize()));
            }
        }
        deliver();
    }

    private boolean deliver() {
        for (int i = 0; i < waiting.size(); i++) {
            ItemStack stack = waiting.get(i);
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int slot = kind.inputs; slot < items.getSlots() && !stack.isEmpty(); slot++) {
                    ItemStack there = items.getStackInSlot(slot);
                    if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(there, stack)) {
                        int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                        if (moved > 0) {
                            items.setStackInSlot(slot, there.copyWithCount(there.getCount() + moved));
                            stack.shrink(moved);
                        }
                    } else if (pass == 1 && there.isEmpty()) {
                        items.setStackInSlot(slot, stack.copyAndClear());
                    }
                }
            }
        }
        waiting.removeIf(ItemStack::isEmpty);
        setChanged();
        return waiting.isEmpty();
    }

    protected void pushItems() {
        for (Direction side : Direction.values()) {
            pushItems(worldPosition, side);
        }
    }

    /** Gibt die Ausgabe an den Block neben from ab. */
    protected final void pushItems(BlockPos from, Direction side) {
        IItemHandler target = null;
        for (int slot = kind.inputs; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (target == null) {
                target = level.getCapability(Capabilities.ItemHandler.BLOCK, from.relative(side), side.getOpposite());
                if (target == null || level.getBlockEntity(from.relative(side)) instanceof Machine) {
                    break;
                }
            }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                items.setStackInSlot(slot, rest);
            }
        }
    }

    private void pushEnergy() {
        for (Direction side : Direction.values()) {
            if (energy.stored == 0) {
                return;
            }
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(side), side.getOpposite());
            if (target != null && target.canReceive() && !(target instanceof MachineEnergy machine && !machine.carries(tier))) {
                energy.take(target.receiveEnergy(energy.stored, false), false);
            }
        }
    }

    protected final void sound(Supplier<SoundEvent> sound, float volume, float pitch) {
        level.playSound(null, worldPosition, sound.get(), SoundSource.BLOCKS, volume, pitch);
    }

    // --- Stufen und Auswahl ---

    public final int tier() {
        return tier;
    }

    /** Nimmt die Teile aus Inventar, Lager oder ME-Netz und baut aus, wenn alles da ist. */
    public final boolean upgrade(Player player) {
        List<Upgrade> cost = Upgrade.to(kind, tier + 1);
        if (cost.isEmpty()) {
            return false;
        }
        if (!player.isCreative()) {
            Stock stock = stock(player);
            if (cost.stream().anyMatch(part -> stock.count(part.item()) < part.count())) {
                return false;
            }
            cost.forEach(part -> Stock.take(level, worldPosition, player, part.item(), part.count()));
        }
        upgrade();
        return true;
    }

    public final Stock stock(Player player) {
        return Stock.around(level, worldPosition, player);
    }

    public void upgrade() {
        tier++;
        inputChanged();
        changed();
        level.invalidateCapabilities(worldPosition);
        sound(ModContent.Sounds.UPGRADE, 0.8f, 0.8f + tier * 0.06f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WAX_ON, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, 30, 0.6, 0.6, 0.6, 0.1);
        }
    }

    /** Nummer des gewählten Knopfs. */
    public final int choice() {
        List<Option> options = options();
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).id().equals(choice)) {
                return i;
            }
        }
        return 0;
    }

    /** Was das Menü als gewählt zeigt: die Nummer des Knopfs, bei Rohstoffquellen ein Bit je Knopf. */
    public long selection() {
        return choice();
    }

    /** Was für diesen Knopf noch fehlt, leer heißt: er geht. */
    public Component obstacle(int index) {
        int needs = options().get(index).tier();
        return needs > tier ? Component.translatable("gui.stahlhimmel.from_tier", Component.translatable("tier.stahlhimmel." + needs)) : Component.empty();
    }

    public void choose(int index, Player player) {
        List<Option> options = options();
        if (index >= 0 && index < options.size() && !options.get(index).id().equals(choice)) {
            choice = options.get(index).id();
            progress = 0;
            inputChanged();
            changed();
        }
    }

    public final int needed() {
        return needed;
    }

    public final Item missingItem() {
        return missingItem;
    }

    public final Fluid missingFluid() {
        return missingFluid;
    }

    protected final void changed() {
        setChanged();
        dirtyForClient = true;
    }

    // --- Zugriff ---

    /** Die Maschine an dieser Stelle. Bei Anlagen zählt auch der Rahmen, an den die Kabel kommen. */
    @Nullable
    public static Machine at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Machine machine ? machine : Plant.at(level, pos);
    }

    /**
     * Ob ein neues Kabel hier von sich aus herausholt statt hineinzulegen. Bei kleinen Maschinen ist das rechts und unten,
     * bei Anlagen an den Messingblöcken. Lane 0 sind Items, 1 Flüssigkeiten, 2 Strom.
     */
    public boolean givesHere(int lane, BlockPos pos, Direction side) {
        boolean in = lane == 0 ? kind.inputs > 0 : lane == 1 ? kind.tanksIn > 0 : kind.power == Kind.Power.USES;
        boolean out = lane == 0 ? kind.outputs > 0 : lane == 1 ? kind.tanksOut > 0 : kind.power == Kind.Power.MAKES;
        return out && (!in || side == Direction.DOWN || side == facing().getCounterClockWise());
    }

    static Stream<Machine> loaded() {
        return LOADED.stream();
    }

    public static void clear() {
        LOADED.clear();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (level != null) {
            (level.isClientSide ? SEEN : LOADED).add(this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LOADED.remove(this);
        SEEN.remove(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        LOADED.remove(this);
        SEEN.remove(this);
    }

    protected final List<ItemStack> inputs() {
        return IntStream.range(0, kind.inputs).mapToObj(items::getStackInSlot).toList();
    }

    protected final List<FluidStack> tankContents() {
        return tanksIn.stream().map(Tank::fluid).toList();
    }

    /** Alle Tanks, erst die für Zutaten. */
    public final List<Tank> tanks() {
        return Stream.concat(tanksIn.stream(), tanksOut.stream()).toList();
    }

    @Nullable
    public final IFluidHandler fluids() {
        return kind.tanksIn + kind.tanksOut > 0 ? fluids : null;
    }

    public final ItemStackHandler items() {
        return items;
    }

    public final IItemHandler automation() {
        return automation;
    }

    public final MachineEnergy energy() {
        return energy;
    }

    public int energyCapacity() {
        return kind.capacity(tier);
    }

    public final int flow() {
        return flow;
    }

    public final int progress() {
        return progress;
    }

    public final int duration() {
        return duration;
    }

    public final Status status() {
        return status;
    }

    public final boolean chipped() {
        return chipped;
    }

    /** Steckt einen Weltchip hinein. Falsch, wenn schon einer drin ist oder diese Maschine keinen nimmt. */
    public final boolean chip() {
        if (chipped || kind.power == Kind.Power.NONE || kind == Kind.WORLD_MACHINE) {
            return false;
        }
        chipped = true;
        changed();
        sound(ModContent.Sounds.UPGRADE, 1, 1.4f);
        return true;
    }

    public final Direction facing() {
        return getBlockState().getValue(MachineBlock.FACING);
    }

    public final boolean isUsed() {
        boolean filled = !waiting.isEmpty() || energy.stored > 0 || tier > kind.minTier || chipped || !choice.isEmpty() || tanks().stream().anyMatch(t -> !t.fluid().isEmpty());
        for (int i = 0; i < items.getSlots() && !filled; i++) {
            filled = !items.getStackInSlot(i).isEmpty();
        }
        return filled;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MachineMenu(id, inventory, this);
    }

    // --- Speichern ---

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        tag.putInt("energy", energy.stored);
        tag.putInt("progress", progress);
        ListTag list = new ListTag();
        waiting.forEach(stack -> list.add(stack.save(registries)));
        tag.put("waiting", list);
        ListTag tanks = new ListTag();
        tanks().forEach(tank -> tanks.add(tank.fluid().saveOptional(registries)));
        tag.put("tanks", tanks);
        saveShared(tag);
    }

    /** Teil, den auch der Client zum Zeichnen braucht. */
    protected void saveShared(CompoundTag tag) {
        tag.putInt("tier", tier);
        tag.putInt("inputs", kind.inputs);
        tag.putBoolean("chipped", chipped);
        tag.putString("choice", choice);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tier = Math.clamp(tag.getInt("tier"), kind.minTier, kind.maxTier);
        chipped = tag.getBoolean("chipped");
        choice = tag.getString("choice");
        if (tag.contains("status")) {
            status = Status.values()[tag.getInt("status")];
            needed = tag.getInt("needed");
            missingItem = BuiltInRegistries.ITEM.byId(tag.getInt("missing_item"));
            missingFluid = BuiltInRegistries.FLUID.byId(tag.getInt("missing_fluid"));
        }
        if (tag.contains("items")) {
            CompoundTag saved = tag.getCompound("items").copy();
            // Die Zahl der Fächer gibt die Maschine vor, nicht der Spielstand.
            saved.putInt("Size", kind.inputs + kind.outputs);
            int before = tag.contains("inputs") ? tag.getInt("inputs") : kind.oldInputs();
            if (before != kind.inputs) {
                for (Tag entry : saved.getList("Items", Tag.TAG_COMPOUND)) {
                    CompoundTag stack = (CompoundTag) entry;
                    if (stack.getInt("Slot") >= before) {
                        stack.putInt("Slot", stack.getInt("Slot") + kind.inputs - before);
                    }
                }
            }
            items.deserializeNBT(registries, saved);
        }
        if (tag.contains("energy")) {
            energy.stored = tag.getInt("energy");
            progress = tag.getInt("progress");
            waiting.clear();
            ListTag saved = tag.getList("tanks", Tag.TAG_COMPOUND);
            List<Tank> tanks = tanks();
            for (int i = 0; i < Math.min(saved.size(), tanks.size()); i++) {
                tanks.get(i).set(FluidStack.parseOptional(registries, saved.getCompound(i)));
            }
            tag.getList("waiting", Tag.TAG_COMPOUND).forEach(t -> ItemStack.parse(registries, t).ifPresent(waiting::add));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveShared(tag);
        tag.putInt("status", status.ordinal());
        tag.putInt("needed", needed);
        tag.putInt("missing_item", BuiltInRegistries.ITEM.getId(missingItem));
        tag.putInt("missing_fluid", BuiltInRegistries.FLUID.getId(missingFluid));
        if (items.getSlots() > 0) {
            tag.put("items", items.serializeNBT(registries));
        }
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Von außen: hinein nur in die Eingabe, heraus nur aus der Ausgabe. */
    private final class Automation implements IItemHandler {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < kind.inputs && acceptsFromOutside(slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < kind.inputs ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack) && acceptsFromOutside(slot, stack);
        }
    }

    /** Hinein nur in die Tanks für Zutaten, heraus nur aus denen für Fertiges. */
    private final class FluidAutomation implements IFluidHandler {
        @Override
        public int getTanks() {
            return tanksIn.size() + tanksOut.size();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tanks().get(tank).fluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return kind.tankSize();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank < tanksIn.size() && accepts(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !accepts(resource)) {
                return 0;
            }
            // Jede Flüssigkeit bekommt nur einen Tank, sonst füllt die erste alle.
            Tank target = null;
            for (Tank tank : tanksIn) {
                if (!tank.fluid().isEmpty() && tank.room(resource) + tank.fluid().getAmount() == tank.size) {
                    target = tank;
                    break;
                }
                if (target == null && tank.fluid().isEmpty()) {
                    target = tank;
                }
            }
            if (target == null) {
                return 0;
            }
            int fits = Math.min(target.room(resource), resource.getAmount());
            if (action.execute() && fits > 0) {
                boolean fresh = target.fluid().isEmpty();
                target.add(resource);
                setChanged();
                inputChanged();
                if (fresh) {
                    dirtyForClient = true;
                }
            }
            return fits;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            for (Tank tank : tanksOut) {
                if (FluidStack.isSameFluidSameComponents(tank.fluid(), resource)) {
                    return drain(tank, resource.getAmount(), action);
                }
            }
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            for (Tank tank : tanksOut) {
                if (!tank.fluid().isEmpty()) {
                    return drain(tank, maxDrain, action);
                }
            }
            return FluidStack.EMPTY;
        }

        private FluidStack drain(Tank tank, int amount, FluidAction action) {
            FluidStack out = tank.fluid().copyWithAmount(Math.min(amount, tank.fluid().getAmount()));
            if (action.execute()) {
                tank.take(out.getAmount());
                setChanged();
            }
            return out;
        }
    }
}
