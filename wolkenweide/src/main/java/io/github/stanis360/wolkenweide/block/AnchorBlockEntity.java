package io.github.stanis360.wolkenweide.block;

import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.PastureConfig;
import io.github.stanis360.wolkenweide.Wolkenweide;
import io.github.stanis360.wolkenweide.animal.Decor;
import io.github.stanis360.wolkenweide.animal.Product;
import io.github.stanis360.wolkenweide.animal.Species;
import io.github.stanis360.wolkenweide.item.AnimalItem;
import io.github.stanis360.wolkenweide.logic.PastureMath;
import io.github.stanis360.wolkenweide.menu.AnchorMenu;
import io.github.stanis360.wolkenweide.net.LoadPacket;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Die Weide selbst: Herde, Futter, Zucht und das Seil in die Kiste. Gerechnet wird einmal je Sekunde. */
public final class AnchorBlockEntity extends BlockEntity {
    public static final int DEFAULT_HEIGHT = 10;
    private static final int BUFFER = 27;
    /** Ab so vielen belegten Fächern im Zwischenlager gilt die Kiste als voll. */
    private static final int JAMMED = 18;
    private static final Direction[] TARGETS = {Direction.DOWN, Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    /** Was gerade am Seil hängt, nur im Client. */
    public record Load(ItemStack stack, boolean up, long start) {}

    private final int[] count = new int[Species.values().length];
    private final int[] wanted = new int[Species.values().length];
    private final double[] births = new double[Species.values().length];
    private final Set<Species> known = new HashSet<>();
    /** Abgeschaltete Erträge als "art/nummer". */
    private final Set<String> muted = new HashSet<>();
    private final Map<String, Double> owed = new HashMap<>();
    private int tier = 1;
    private int decor;
    private double feed;
    private int height = DEFAULT_HEIGHT;
    private int shiftX;
    private int shiftZ;
    @Nullable
    private Species project;
    private double projectDone;
    private boolean jammed;
    private boolean noChest;
    @Nullable
    private UUID owner;
    private boolean dirty;
    private int watchers;

    private final ItemStackHandler feedSlot = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return ModContent.feed(stack) > 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler buffer = new ItemStackHandler(BUFFER) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final FluidTank milk = new Tank();
    private final FluidTank lava = new Tank();

    /** Alles, was der Client zum Zeichnen braucht, hängt hier dran. */
    public final Deque<Load> loads = new ArrayDeque<>();
    @Nullable
    public Object view;

    public AnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.ANCHOR_ENTITY.get(), pos, state);
    }

    private final class Tank extends FluidTank {
        Tank() {
            super(PastureMath.tank(1));
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    }

    // ---------------------------------------------------------------- Ablesen

    public int count(Species species) {
        return count[species.ordinal()];
    }

    public int wanted(Species species) {
        return wanted[species.ordinal()];
    }

    public int animals() {
        int all = 0;
        for (int c : count) {
            all += c;
        }
        return all;
    }

    public int places() {
        return PastureMath.places(tier);
    }

    public int tier() {
        return tier;
    }

    public boolean has(Decor what) {
        return (decor & what.bit()) != 0;
    }

    public int decorCount() {
        return Integer.bitCount(decor);
    }

    public double feed() {
        return feed;
    }

    public boolean knows(Species species) {
        return known.contains(species);
    }

    public int height() {
        return height;
    }

    public int shiftX() {
        return shiftX;
    }

    public int shiftZ() {
        return shiftZ;
    }

    @Nullable
    public Species project() {
        return project;
    }

    /** Fortschritt von 0 bis 1. */
    public double projectProgress() {
        return project == null ? 0 : Mth.clamp(projectDone / PastureMath.projectSeconds(project.special(), has(Decor.BELL)), 0, 1);
    }

    public boolean jammed() {
        return jammed;
    }

    public boolean noChest() {
        return noChest;
    }

    public FluidTank milk() {
        return milk;
    }

    public FluidTank lava() {
        return lava;
    }

    public ItemStackHandler feedSlot() {
        return feedSlot;
    }

    public ItemStackHandler buffer() {
        return buffer;
    }

    public boolean isMuted(Species species, int product) {
        return muted.contains(species.id + "/" + product);
    }

    public double mood(Species species) {
        return PastureMath.mood(count(species), feed > 0, has(species.favourite), count(Species.GOLDEN_RAM) > 0);
    }

    /** Ertrag der ganzen Herde je Minute, Stück oder Millibucket. */
    public double perMinute(Species species, int product) {
        return count(species) * species.products.get(product).perMinute() * PastureMath.speed(tier) * mood(species) * PastureConfig.PRODUCTS.get();
    }

    /** Futter je Minute. */
    public double hunger() {
        return PastureMath.hunger(animals(), tier) * 60 * PastureConfig.HUNGER.get();
    }

    /** Ob noch gar nichts passiert ist. Dann fällt der Anker als frischer Gegenstand. */
    public boolean untouched() {
        return known.isEmpty() && tier == 1 && decor == 0 && feed <= 0 && feedSlot.getStackInSlot(0).isEmpty() && project == null;
    }

    // ---------------------------------------------------------------- Jede Sekunde

    public void serverTick() {
        if (level instanceof ServerLevel server && (server.getGameTime() + worldPosition.asLong()) % 20 == 0) {
            second(server);
        }
    }

    /** Eine Sekunde Weide. Öffentlich, damit Tests nicht warten müssen. */
    public void second(ServerLevel server) {
        eat();
        grow(server);
        breed(server);
        deliver(server);
        produce(server);
        pour(server);
        if (server.getGameTime() % 100 < 20) {
            praise(server);
        }
        setChanged();
        if (dirty || watchers > 0) {
            sync();
        }
    }

    private void eat() {
        ItemStack stack = feedSlot.getStackInSlot(0);
        int value = ModContent.feed(stack);
        if (value > 0) {
            int room = (int) ((PastureMath.feedCapacity(tier) - feed) / value);
            int eaten = Math.min(room, stack.getCount());
            if (eaten > 0) {
                feedSlot.extractItem(0, eaten, false);
                feed += (double) eaten * value;
            }
        }
        boolean before = feed > 0;
        feed = Math.max(0, feed - PastureMath.hunger(animals(), tier) * PastureConfig.HUNGER.get());
        dirty |= before != feed > 0;
    }

    private void grow(ServerLevel server) {
        if (project == null) {
            return;
        }
        projectDone += PastureConfig.BREEDING.get();
        if (projectProgress() >= 1 && animals() < places()) {
            Species born = project;
            project = null;
            projectDone = 0;
            arrive(born, Math.min(2, places() - animals()));
            sound(SoundEvents.PLAYER_LEVELUP, 0.6f, 1.6f);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.5, 8, 0.4, 0.3, 0.4, 0);
        }
    }

    private void breed(ServerLevel server) {
        for (Species species : Species.values()) {
            int i = species.ordinal();
            int cost = PastureMath.birthFeed(species.special());
            if (count[i] < 2 || count[i] >= wanted[i] || animals() >= places() || feed < cost) {
                continue;
            }
            births[i] += PastureMath.births(count[i], tier, has(Decor.BELL)) * PastureConfig.BREEDING.get();
            while (births[i] >= 1 && count[i] < wanted[i] && animals() < places() && feed >= cost) {
                births[i]--;
                feed -= cost;
                count[i]++;
                dirty = true;
            }
            births[i] = Math.min(births[i], 1);
        }
    }

    private void produce(ServerLevel server) {
        jammed = fullSlots() >= JAMMED;
        ItemStack shown = ItemStack.EMPTY;
        int seen = 0;
        for (Species species : Species.values()) {
            for (int p = 0; count(species) > 0 && p < species.products.size(); p++) {
                Product product = species.products.get(p);
                if (isMuted(species, p) || jammed && !product.isLiquid()) {
                    continue;
                }
                String key = species.id + "/" + p;
                double amount = owed.getOrDefault(key, 0.0) + perMinute(species, p) / 60;
                int whole = (int) amount;
                owed.put(key, amount - whole);
                if (whole == 0) {
                    continue;
                }
                if (product.isLiquid()) {
                    (product.liquid() == Product.Liquid.MILK ? milk : lava).fill(new FluidStack(product.liquid().fluid(), whole), IFluidHandler.FluidAction.EXECUTE);
                    continue;
                }
                ItemStack made = hang(product, whole, server);
                // Von allem, was gerade fertig ist, zeigt das Seil ein zufälliges Stück.
                if (server.random.nextInt(++seen) == 0) {
                    shown = made;
                }
            }
        }
        if (!shown.isEmpty()) {
            show(server, shown.copyWithCount(1), false);
        }
    }

    /** Legt den Ertrag ins Zwischenlager. Gibt es mehrere Sorten, mischt der Zufall. */
    private ItemStack hang(Product product, int amount, ServerLevel server) {
        int kinds = product.items().size();
        int parts = kinds == 1 ? 1 : Math.min(amount, 8);
        ItemStack last = ItemStack.EMPTY;
        for (int i = 0; i < parts; i++) {
            Item item = product.items().get(kinds == 1 ? 0 : server.random.nextInt(kinds)).get().asItem();
            int left = amount / parts + (i < amount % parts ? 1 : 0);
            last = new ItemStack(item);
            while (left > 0) {
                int size = Math.min(left, last.getMaxStackSize());
                left -= size;
                ItemHandlerHelper.insertItemStacked(buffer, last.copyWithCount(size), false);
            }
        }
        return last;
    }

    private int fullSlots() {
        int full = 0;
        for (int i = 0; i < BUFFER; i++) {
            full += buffer.getStackInSlot(i).isEmpty() ? 0 : 1;
        }
        return full;
    }

    /** Schiebt das Zwischenlager in die Kiste darunter, sonst in eine daneben. */
    private void deliver(ServerLevel server) {
        boolean found = false;
        for (Direction side : TARGETS) {
            BlockPos at = worldPosition.relative(side);
            if (!server.isLoaded(at) || server.getBlockEntity(at) instanceof AnchorBlockEntity) {
                continue;
            }
            IItemHandler chest = server.getCapability(Capabilities.ItemHandler.BLOCK, at, side.getOpposite());
            if (chest == null || chest.getSlots() == 0) {
                continue;
            }
            found = true;
            for (int i = 0; i < BUFFER; i++) {
                ItemStack stack = buffer.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    buffer.setStackInSlot(i, ItemHandlerHelper.insertItemStacked(chest, stack.copy(), false));
                }
            }
            if (fullSlots() == 0) {
                break;
            }
        }
        dirty |= noChest == found;
        noChest = !found;
    }

    private void pour(ServerLevel server) {
        for (FluidTank tank : new FluidTank[] {milk, lava}) {
            for (Direction side : TARGETS) {
                BlockPos at = worldPosition.relative(side);
                if (tank.isEmpty() || !server.isLoaded(at) || server.getBlockEntity(at) instanceof AnchorBlockEntity) {
                    continue;
                }
                IFluidHandler target = server.getCapability(Capabilities.FluidHandler.BLOCK, at, side.getOpposite());
                if (target != null) {
                    FluidUtil.tryFluidTransfer(target, tank, tank.getFluidAmount(), true);
                }
            }
        }
    }

    private void praise(ServerLevel server) {
        if (owner == null || !(server.getPlayerByUUID(owner) instanceof ServerPlayer player)) {
            return;
        }
        if (animals() > 0) {
            Wolkenweide.award(player, "root");
        }
        for (int t = 2; t <= tier; t++) {
            Wolkenweide.award(player, "tier_" + t);
        }
        if (known.stream().anyMatch(Species::special)) {
            Wolkenweide.award(player, "first_special");
        }
        for (Species species : List.of(Species.CLOUD_SHEEP, Species.CRYSTAL_SHEEP, Species.PEARL_HEN, Species.LAVA_COW, Species.RAINBOW_SHEEP, Species.GOLDEN_RAM)) {
            if (knows(species)) {
                Wolkenweide.award(player, species.id);
            }
        }
        if (decorCount() == Decor.values().length) {
            Wolkenweide.award(player, "all_decor");
        }
        if (known.size() == Species.values().length) {
            Wolkenweide.award(player, "all_species");
        }
    }

    // ---------------------------------------------------------------- Bedienung

    private void arrive(Species species, int amount) {
        count[species.ordinal()] += amount;
        wanted[species.ordinal()] = Math.max(wanted[species.ordinal()], count(species));
        known.add(species);
        dirty = true;
    }

    public static boolean wants(ItemStack stack) {
        return stack.getItem() instanceof AnimalItem || stack.getItem() instanceof SpawnEggItem || ModContent.feed(stack) > 0 || decorOf(stack) != null || heartOf(stack) > 0;
    }

    @Nullable
    private static Decor decorOf(ItemStack stack) {
        for (Decor d : Decor.values()) {
            if (stack.is(ModContent.DECOR.get(d))) {
                return d;
            }
        }
        return null;
    }

    private static int heartOf(ItemStack stack) {
        for (int t = 2; t <= PastureMath.MAX_TIER; t++) {
            if (stack.is(ModContent.HEARTS.get(t - 2))) {
                return t;
            }
        }
        return 0;
    }

    public boolean useByHand(Player player, InteractionHand hand, ItemStack stack) {
        if (FluidUtil.getFluidHandler(stack.copyWithCount(1)).isPresent() && !stack.isEmpty()) {
            if (level != null && !level.isClientSide) {
                IFluidHandler tanks = tanks();
                if (FluidUtil.interactWithFluidHandler(player, hand, tanks)) {
                    dirty = true;
                }
            }
            return stack.is(Items.BUCKET) || !wants(stack);
        }
        if (!wants(stack)) {
            return false;
        }
        if (!(level instanceof ServerLevel server)) {
            return true;
        }
        if (stack.getItem() instanceof AnimalItem || stack.getItem() instanceof SpawnEggItem) {
            Species species = stack.getItem() instanceof SpawnEggItem egg ? Species.of(egg.getType(stack)) : AnimalItem.species(stack);
            Component problem = species == null ? text("no_place_for_it") : pullUp(species);
            if (problem == null) {
                stack.consume(1, player);
            } else {
                player.displayClientMessage(problem, true);
            }
        } else if (ModContent.feed(stack) > 0) {
            int room = (int) ((PastureMath.feedCapacity(tier) - feed) / ModContent.feed(stack));
            int given = Math.min(room, stack.getCount());
            if (given > 0) {
                show(server, stack.copyWithCount(1), true);
                feed += (double) given * ModContent.feed(stack);
                stack.consume(given, player);
                sound(SoundEvents.GENERIC_EAT, 0.6f, 1);
                dirty = true;
            }
            player.displayClientMessage(given > 0 ? text("fed", (int) feed, PastureMath.feedCapacity(tier)) : text("feed_full"), true);
        } else if (decorOf(stack) != null) {
            Decor what = decorOf(stack);
            Component problem = has(what) ? text("has_decor") : decorCount() >= PastureMath.decorPlaces(tier) ? text("no_decor_place") : null;
            if (problem == null) {
                build(server, what);
                stack.consume(1, player);
            } else {
                player.displayClientMessage(problem, true);
            }
        } else if (heartOf(stack) == tier + 1) {
            rise(server);
            stack.consume(1, player);
        } else {
            player.displayClientMessage(text(heartOf(stack) <= tier ? "heart_old" : "heart_early", tier + 1), true);
        }
        if (dirty) {
            sync();
        }
        return true;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("message.wolkenweide." + key, args);
    }

    /** Zieht ein Tier am Seil nach oben. Gibt zurück, was dagegen spricht. */
    @Nullable
    public Component pullUp(Species species) {
        if (animals() >= places()) {
            return text("full", places());
        }
        if (species.swims() && !has(Decor.POND)) {
            return text("needs_pond");
        }
        arrive(species, 1);
        if (level instanceof ServerLevel server) {
            show(server, ModContent.animal(species), true);
            sound(SoundEvents.LEASH_KNOT_PLACE, 1, 1.2f);
        }
        return null;
    }

    private void build(ServerLevel server, Decor what) {
        decor |= what.bit();
        dirty = true;
        show(server, ModContent.DECOR.get(what).toStack(), true);
        sound(SoundEvents.WOOD_PLACE, 1, 1.2f);
    }

    private void rise(ServerLevel server) {
        tier++;
        fitTanks();
        dirty = true;
        sound(SoundEvents.BEACON_POWER_SELECT, 0.8f, 1.5f);
        show(server, ModContent.HEARTS.get(tier - 2).toStack(), true);
    }

    private void fitTanks() {
        milk.setCapacity(PastureMath.tank(tier));
        lava.setCapacity(PastureMath.tank(tier));
    }

    public void setTier(int tier) {
        this.tier = Mth.clamp(tier, 1, PastureMath.MAX_TIER);
        fitTanks();
        dirty = true;
    }

    public void addFeed(double amount) {
        feed = Math.min(PastureMath.feedCapacity(tier), feed + amount);
        dirty = true;
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public void open(Player player) {
        if (owner == null) {
            setOwner(player.getUUID());
        }
        sync();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new AnchorMenu(id, inventory, this), getBlockState().getBlock().getName()), worldPosition);
    }

    public void watch(int change) {
        watchers = Math.max(0, watchers + change);
    }

    public void want(Species species, int change) {
        wanted[species.ordinal()] = Mth.clamp(wanted(species) + change, 0, PastureMath.places(PastureMath.MAX_TIER));
        dirty = true;
    }

    public void mute(Species species, int product) {
        String key = species.id + "/" + product;
        if (product < species.products.size() && !muted.remove(key)) {
            muted.add(key);
        }
        dirty = true;
    }

    /** Lässt ein Tier am Seil herunter, zurück in ein Wölkchen. */
    public void letDown(Player player, Species species) {
        if (count(species) > 0) {
            count[species.ordinal()]--;
            wanted[species.ordinal()] = Math.min(wanted(species), count(species));
            dirty = true;
            ItemHandlerHelper.giveItemToPlayer(player, ModContent.animal(species));
            if (level instanceof ServerLevel server) {
                show(server, ModContent.animal(species), false);
            }
        }
    }

    /** Was dagegen spricht, diese Art jetzt anzulocken oder zu züchten. {@code null} heißt: Es kann losgehen. */
    @Nullable
    public Component obstacle(Player player, Species species) {
        if (project != null) {
            return Component.translatable("gui.wolkenweide.why.busy");
        }
        if (species.needs != null && !has(species.needs)) {
            return Component.translatable("gui.wolkenweide.why.decor", ModContent.DECOR.get(species.needs).get().getDescription());
        }
        if (species.swims() && !has(Decor.POND)) {
            return Component.translatable("gui.wolkenweide.why.decor", ModContent.DECOR.get(Decor.POND).get().getDescription());
        }
        if (species.parent != null && count(species.parent) < 2) {
            return Component.translatable("gui.wolkenweide.why.parent", Component.translatable(species.parent.key()));
        }
        if (animals() >= places()) {
            return Component.translatable("gui.wolkenweide.why.full");
        }
        if (!player.hasInfiniteMaterials()) {
            for (Species.Cost cost : species.costs()) {
                if (carried(player, cost.what()) < cost.count()) {
                    return Component.translatable("gui.wolkenweide.why.items");
                }
            }
        }
        return null;
    }

    public static int carried(Player player, Ingredient what) {
        int found = 0;
        for (ItemStack stack : player.getInventory().items) {
            found += what.test(stack) ? stack.getCount() : 0;
        }
        return found;
    }

    private static void take(Player player, Predicate<ItemStack> what, int amount) {
        if (!player.hasInfiniteMaterials()) {
            for (ItemStack stack : player.getInventory().items) {
                if (amount > 0 && what.test(stack)) {
                    int part = Math.min(amount, stack.getCount());
                    stack.shrink(part);
                    amount -= part;
                }
            }
        }
    }

    public void start(Player player, Species species) {
        if (!(level instanceof ServerLevel server) || obstacle(player, species) != null) {
            return;
        }
        for (Species.Cost cost : species.costs()) {
            take(player, cost.what(), cost.count());
        }
        project = species;
        projectDone = 0;
        dirty = true;
        ItemStack[] bait = species.costs().getFirst().what().getItems();
        if (bait.length > 0) {
            show(server, bait[0].copyWithCount(1), true);
        }
    }

    /** Stellt Schmuck auf oder holt ihn zurück ins Inventar. */
    public void toggleDecor(Player player, Decor what) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        Item item = ModContent.DECOR.get(what).get();
        if (has(what)) {
            if (what == Decor.POND && (count(Species.SQUID) > 0 || count(Species.GLOW_SQUID) > 0)) {
                player.displayClientMessage(text("pond_in_use"), false);
                return;
            }
            decor &= ~what.bit();
            dirty = true;
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(item));
        } else if (decorCount() < PastureMath.decorPlaces(tier) && (player.hasInfiniteMaterials() || player.getInventory().contains(new ItemStack(item)))) {
            take(player, s -> s.is(item), 1);
            build(server, what);
        }
    }

    public void upgrade(Player player) {
        if (level instanceof ServerLevel server && tier < PastureMath.MAX_TIER) {
            Item heart = ModContent.HEARTS.get(tier - 1).get();
            if (player.hasInfiniteMaterials() || player.getInventory().contains(new ItemStack(heart))) {
                take(player, s -> s.is(heart), 1);
                rise(server);
            }
        }
    }

    public void move(int up, int east, int south) {
        height = Mth.clamp(height + up, PastureMath.MIN_HEIGHT, PastureMath.MAX_HEIGHT);
        shiftX = Mth.clamp(shiftX + east, -PastureMath.MAX_SHIFT, PastureMath.MAX_SHIFT);
        shiftZ = Mth.clamp(shiftZ + south, -PastureMath.MAX_SHIFT, PastureMath.MAX_SHIFT);
        dirty = true;
    }

    // ---------------------------------------------------------------- Anschlüsse

    /** Hinein geht nur Futter, heraus alles, was noch auf eine Kiste wartet. */
    public IItemHandler automation() {
        return automation;
    }

    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1 + BUFFER;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? feedSlot.getStackInSlot(0) : buffer.getStackInSlot(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? feedSlot.insertItem(0, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 0 ? ItemStack.EMPTY : buffer.extractItem(slot - 1, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && feedSlot.isItemValid(0, stack);
        }
    };

    public IFluidHandler tanks() {
        return tanks;
    }

    private final IFluidHandler tanks = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return (tank == 0 ? milk : lava).getFluid();
        }

        @Override
        public int getTankCapacity(int tank) {
            return milk.getCapacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack got = milk.drain(resource, action);
            return got.isEmpty() ? lava.drain(resource, action) : got;
        }

        @Override
        public FluidStack drain(int amount, FluidAction action) {
            // Der Eimer nimmt das, wovon mehr da ist.
            return (milk.getFluidAmount() >= lava.getFluidAmount() ? milk : lava).drain(amount, action);
        }
    };

    // ---------------------------------------------------------------- Anzeigen

    private void sound(SoundEvent sound, float volume, float pitch) {
        if (level != null) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
        }
    }

    private void show(ServerLevel server, ItemStack stack, boolean up) {
        PacketDistributor.sendToPlayersTrackingChunk(server, new net.minecraft.world.level.ChunkPos(worldPosition), new LoadPacket(worldPosition, stack, up));
    }

    /** Nur im Client: hängt etwas ans Seil. */
    public void carry(ItemStack stack, boolean up) {
        if (level != null && loads.size() < 12) {
            loads.add(new Load(stack, up, level.getGameTime()));
        }
    }

    public void sync() {
        dirty = false;
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag herd = new CompoundTag();
        for (Species species : Species.values()) {
            if (knows(species) || count(species) > 0) {
                herd.putIntArray(species.id, new int[] {count(species), wanted(species), (int) (births[species.ordinal()] * 1000)});
            }
        }
        tag.put("herd", herd);
        ListTag quiet = new ListTag();
        muted.forEach(m -> quiet.add(StringTag.valueOf(m)));
        tag.put("muted", quiet);
        tag.putInt("tier", tier);
        ListTag stands = new ListTag();
        for (Decor d : Decor.values()) {
            if (has(d)) {
                stands.add(StringTag.valueOf(d.id));
            }
        }
        tag.put("decor", stands);
        tag.putDouble("feed", feed);
        tag.putIntArray("place", new int[] {height, shiftX, shiftZ});
        if (project != null) {
            tag.putString("project", project.id);
            tag.putDouble("project_done", projectDone);
        }
        tag.putBoolean("jammed", jammed);
        tag.putBoolean("no_chest", noChest);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        tag.put("feed_slot", feedSlot.serializeNBT(registries));
        tag.put("buffer", buffer.serializeNBT(registries));
        tag.put("milk", milk.writeToNBT(registries, new CompoundTag()));
        tag.put("lava", lava.writeToNBT(registries, new CompoundTag()));
        CompoundTag rest = new CompoundTag();
        owed.forEach(rest::putDouble);
        tag.put("owed", rest);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        CompoundTag herd = tag.getCompound("herd");
        known.clear();
        for (Species species : Species.values()) {
            int[] row = herd.getIntArray(species.id);
            boolean here = row.length == 3;
            count[species.ordinal()] = here ? row[0] : 0;
            wanted[species.ordinal()] = here ? row[1] : 0;
            births[species.ordinal()] = here ? row[2] / 1000.0 : 0;
            if (here) {
                known.add(species);
            }
        }
        muted.clear();
        tag.getList("muted", Tag.TAG_STRING).forEach(m -> muted.add(m.getAsString()));
        tier = Mth.clamp(tag.getInt("tier"), 1, PastureMath.MAX_TIER);
        fitTanks();
        ListTag stands = tag.getList("decor", Tag.TAG_STRING);
        decor = 0;
        for (Decor d : Decor.values()) {
            decor |= stands.contains(StringTag.valueOf(d.id)) ? d.bit() : 0;
        }
        feed = tag.getDouble("feed");
        int[] place = tag.getIntArray("place");
        if (place.length == 3) {
            height = place[0];
            shiftX = place[1];
            shiftZ = place[2];
        }
        project = Species.byId(tag.getString("project"));
        projectDone = tag.getDouble("project_done");
        jammed = tag.getBoolean("jammed");
        noChest = tag.getBoolean("no_chest");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        if (tag.contains("feed_slot")) {
            feedSlot.deserializeNBT(registries, tag.getCompound("feed_slot"));
        }
        if (tag.contains("buffer")) {
            buffer.deserializeNBT(registries, tag.getCompound("buffer"));
        }
        milk.readFromNBT(registries, tag.getCompound("milk"));
        lava.readFromNBT(registries, tag.getCompound("lava"));
        owed.clear();
        CompoundTag rest = tag.getCompound("owed");
        rest.getAllKeys().forEach(k -> owed.put(k, rest.getDouble(k)));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.remove("buffer");
        tag.remove("owed");
        // Das Futterfach gleicht schon das Menü ab.
        tag.remove("feed_slot");
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
