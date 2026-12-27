package io.github.stanis360.sternweber.block;

import io.github.stanis360.sternweber.Config;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.beast.Beasts;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.Pouch;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.Sky;
import io.github.stanis360.sternweber.logic.SkyDome;
import io.github.stanis360.sternweber.logic.Star;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.logic.Upgrade;
import io.github.stanis360.sternweber.magic.Accelerator;
import io.github.stanis360.sternweber.magic.Blessing;
import io.github.stanis360.sternweber.magic.Net;
import io.github.stanis360.sternweber.magic.Orders;
import io.github.stanis360.sternweber.magic.Progress;
import io.github.stanis360.sternweber.magic.Rain;
import io.github.stanis360.sternweber.magic.Weaving;
import io.github.stanis360.sternweber.magic.Zap;
import io.github.stanis360.sternweber.menu.LoomMenu;
import io.github.stanis360.sternweber.net.FxPayload;
import io.github.stanis360.sternweber.net.LoomPayload;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Das Herz der Mod: fängt Sternschnuppen, hält den Himmel und lässt die Sternbilder wirken. */
public final class LoomBlockEntity extends BlockEntity implements MenuProvider {
    public static final int BAIT_SLOT = 0;
    public static final int FIRST_INPUT = 1;
    public static final int INPUTS = 3;
    public static final int FIRST_OUTPUT = FIRST_INPUT + INPUTS;
    public static final int OUTPUTS = 14;
    public static final int SLOTS = FIRST_OUTPUT + OUTPUTS;
    public static final int FALL_TICKS = 30;
    public static final double[] KEEPS = {0, 1_000, 10_000, 100_000, 1_000_000, 10_000_000};
    static final String STARS_TAG = "stars";

    /** So oft wirken die Sternbilder, in Ticks. */
    private static final int PULSE = 5;
    private static final int BLESSING_TICKS = 400;
    private static final int RICH_BAIT_BONUS = 2;
    private static final List<TagKey<Item>> BAIT = baitTags("bait/");
    private static final List<TagKey<Item>> RICH_BAIT = baitTags("rich_bait/");

    public enum Status { WAITING, BAIT, FULL }

    private final Sky sky = new Sky();
    private final Pouch pouch = new Pouch();
    private final int[] upgrades = new int[Upgrade.COUNT];
    private final Beasts beasts = new Beasts(this);
    @Nullable
    private final Net net = Net.Access.loom == null ? null : Net.Access.loom.apply(this);
    private final Orders orders = new Orders();
    /** So viel Licht bleibt im Webstuhl, der Rest wandert ins ME-Netz. Der erste Wert behält alles. */
    private int keep;
    /** Wer den Webstuhl zuletzt geöffnet hat, bekommt die Fortschritte für das ME-Netz. */
    @Nullable
    private UUID user;
    private boolean linked;
    private double light;
    /** Alles Licht seit dem letzten neuen Himmel, danach richtet sich das Urlicht. */
    private double gathered;
    private int origin;
    private int prisms;
    private boolean auto = true;
    private int fallTimer = 100;
    private boolean outputBlocked;

    private int viewers;
    private long pulses;
    private boolean dirty;
    private final Map<Integer, Double> progress = new HashMap<>();
    private final Map<Integer, Accelerator> accelerators = new HashMap<>();
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IItemHandler, Direction>[] neighbours = new BlockCapabilityCache[6];

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == BAIT_SLOT ? baitColor(stack) != null : slot < FIRST_OUTPUT;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** Rohre dürfen Köder und Zutaten einlegen und nur das Fertige herausnehmen. */
    private final IItemHandler automationItems = new IItemHandler() {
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
            // Was ein Ring verwandeln kann, soll nicht als Köder enden.
            boolean fits = slot == BAIT_SLOT ? !canWeave(stack)
                    : slot >= FIRST_INPUT && slot < FIRST_OUTPUT && canWeave(stack) && !sameInputElsewhere(slot, stack);
            return fits ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= FIRST_OUTPUT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };

    private final IFluidHandler lightTank = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return stack((int) Math.min(Integer.MAX_VALUE, light));
        }

        @Override
        public int getTankCapacity(int tank) {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.is(ModContent.STARLIGHT.get());
        }

        @Override
        public int fill(FluidStack stack, FluidAction action) {
            if (stack.isEmpty() || !isFluidValid(0, stack)) {
                return 0;
            }
            if (action.execute()) {
                light += stack.getAmount();
                setChanged();
            }
            return stack.getAmount();
        }

        @Override
        public FluidStack drain(FluidStack stack, FluidAction action) {
            return isFluidValid(0, stack) ? drain(stack.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int most, FluidAction action) {
            int amount = (int) Math.min(most, light);
            if (amount > 0 && action.execute()) {
                light -= amount;
                setChanged();
            }
            return stack(amount);
        }

        private static FluidStack stack(int amount) {
            return amount <= 0 ? FluidStack.EMPTY : new FluidStack(ModContent.STARLIGHT.get(), amount);
        }
    };

    public LoomBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.LOOM_ENTITY.get(), pos, state);
    }

    private static List<TagKey<Item>> baitTags(String prefix) {
        return IntStream.range(0, StarColor.COUNT).mapToObj(i -> ItemTags.create(Sternweber.id(prefix + StarColor.byIndex(i).id()))).toList();
    }

    @Nullable
    public static StarColor baitColor(ItemStack stack) {
        for (StarColor color : StarColor.values()) {
            if (stack.is(BAIT.get(color.ordinal())) || isRich(stack, color)) {
                return color;
            }
        }
        return null;
    }

    private static boolean isRich(ItemStack stack, StarColor color) {
        return stack.is(RICH_BAIT.get(color.ordinal()));
    }

    // ---- Ablesen

    public Sky sky() {
        return sky;
    }

    public Pouch pouch() {
        return pouch;
    }

    public Beasts beasts() {
        return beasts;
    }

    public double light() {
        return light;
    }

    /** Auch das Licht, das im ME-Netz liegt. */
    public double allLight() {
        return light + (net == null ? 0 : net.light());
    }

    /** Holt fehlendes Licht aus dem ME-Netz. */
    public boolean hasLight(double amount) {
        if (light < amount && net != null) {
            light += net.takeLight((long) Math.ceil(amount - light));
        }
        return light >= amount;
    }

    @Nullable
    public Net net() {
        return net;
    }

    @Nullable
    public Net.Items netItems() {
        return net == null ? null : net.items();
    }

    public Orders orders() {
        return orders;
    }

    /** Ob ein ME-Netz angeschlossen ist, auch auf der Seite des Spielers bekannt. */
    public boolean linked() {
        return linked;
    }

    public double keep() {
        return KEEPS[keep];
    }

    /** Sternenlicht als Flüssigkeit für Tanks und Rohre, ein Millieimer je Licht. */
    public IFluidHandler lightTank() {
        return lightTank;
    }

    public double gathered() {
        return gathered;
    }

    public int origin() {
        return origin;
    }

    public int prisms() {
        return prisms;
    }

    public double bonus() {
        return StarMath.bonus(origin, prisms);
    }

    public boolean addPrism() {
        if (prisms >= StarMath.MAX_PRISMS) {
            return false;
        }
        prisms++;
        changed();
        return true;
    }

    public boolean auto() {
        return auto;
    }

    public int upgrade(Upgrade upgrade) {
        return upgrades[upgrade.ordinal()];
    }

    public int places() {
        return StarMath.places(upgrade(Upgrade.PLACES));
    }

    public int range() {
        return StarMath.range(upgrade(Upgrade.RANGE));
    }

    public double power(Constellation constellation) {
        return constellation.power(upgrade(Upgrade.POWER), bonus());
    }

    public int level(Constellation constellation) {
        return StarMath.level(power(constellation));
    }

    /** Stufe der eigenen Zauber aus Stab und Sternenauge. */
    public int ownLevel() {
        return StarMath.ownLevel(sky.starPower(), bonus());
    }

    public double lightPerTick() {
        double config = level == null || level.isClientSide ? 1 : Config.LIGHT.get();
        return StarMath.lightPerTick(sky.starPower(), upgrade(Upgrade.GLOW), bonus(), isNight()) * config;
    }

    public int fallInterval() {
        return StarMath.fallInterval(upgrade(Upgrade.SPEED), origin, baitColor(items.getStackInSlot(BAIT_SLOT)) != null);
    }

    public boolean isNight() {
        return level != null && !level.isDay();
    }

    public Status status() {
        return outputBlocked ? Status.FULL : baitColor(items.getStackInSlot(BAIT_SLOT)) != null ? Status.BAIT : Status.WAITING;
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automationItems() {
        return automationItems;
    }

    public Direction facing() {
        return getBlockState().getValue(LoomBlock.FACING);
    }

    public boolean isUntouched() {
        return sky.stars().isEmpty() && beasts.all().isEmpty() && gathered == 0 && origin == 0 && prisms == 0;
    }

    /** Wo ein Stern in der Welt steht. */
    public Vec3 starPosition(Star star) {
        double[] p = SkyDome.point(star.x(), star.y(), facing().getStepX(), facing().getStepZ(), SkyDome.RADIUS);
        return Vec3.atCenterOf(worldPosition).add(p[0], p[1], p[2]);
    }

    // ---- Bedienen

    public void act(LoomPayload payload) {
        switch (payload.action()) {
            case PLACE -> placeStar(payload.a(), StarColor.byIndex(payload.b() >> 4), payload.b() & 15);
            case TAKE -> takeStar(payload.a());
            case LINK -> sky.toggleLink(payload.a(), payload.b());
            case TOGGLE -> sky.toggleConstellation(payload.a());
            case BUY -> buy(Upgrade.values()[Math.floorMod(payload.a(), Upgrade.COUNT)]);
            case AUTO -> auto = !auto;
            case KEEP -> keep = Math.floorMod(keep + (payload.a() < 0 ? -1 : 1), KEEPS.length);
            case NEW_SKY -> newSky();
        }
        changed();
    }

    public boolean placeStar(int cell, StarColor color, int size) {
        if (cell < 0 || cell >= Sky.CELLS || sky.star(cell) != null || sky.stars().size() >= places() || !pouch.take(color, size)) {
            return false;
        }
        return sky.put(new Star(cell % Sky.WIDTH, cell / Sky.WIDTH, color, size, true));
    }

    public void takeStar(int cell) {
        Star star = sky.remove(cell);
        if (star != null) {
            pouch.add(star.color(), star.size());
        }
    }

    public boolean buy(Upgrade upgrade) {
        int current = upgrade(upgrade);
        if (current >= upgrade.max || !spendLight(upgrade.cost(current))) {
            return false;
        }
        upgrades[upgrade.ordinal()]++;
        return true;
    }

    public boolean spendLight(double amount) {
        if (!hasLight(amount)) {
            return false;
        }
        light -= amount;
        setChanged();
        return true;
    }

    /** Für Tests und Kreativmodus. */
    public void addLight(double amount) {
        light += amount;
        gathered += amount;
        changed();
    }

    /** Alle Sterne verglühen zu Urlicht, das jeden weiteren Himmel stärker macht. */
    public boolean newSky() {
        int gain = StarMath.originFor(gathered);
        if (gain < 1) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            Vec3 center = Vec3.atCenterOf(worldPosition);
            sky.stars().forEach(star -> FxPayload.send(server, FxPayload.Kind.STAR, star.color(), starPosition(star), center, 25 + server.random.nextInt(20)));
            FxPayload.send(server, FxPayload.Kind.NOVA, StarColor.WHITE, center, center, 80);
            server.playSound(null, worldPosition, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.8f, 1.3f);
        }
        origin += gain;
        sky.clear();
        pouch.clear();
        java.util.Arrays.fill(upgrades, 0);
        light = 0;
        gathered = 0;
        progress.clear();
        changed();
        return true;
    }

    private void changed() {
        dirty = true;
        setChanged();
    }

    // ---- Laufen

    public void serverTick() {
        ServerLevel server = (ServerLevel) level;
        double gain = lightPerTick();
        light += gain;
        gathered += gain;
        catchStars(server);
        beasts.tick(server);
        if (net != null) {
            tickNet(server, net);
        }
        long time = server.getGameTime();
        if ((time + worldPosition.asLong()) % PULSE == 0) {
            pulse(server);
        }
        if (dirty || viewers > 0 && time % 10 == 0) {
            dirty = false;
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        // Licht wächst jeden Tick, darum muss der Chunk immer als geändert gelten.
        if (gain > 0 && time % 100 == 0) {
            setChanged();
        }
    }

    private void tickNet(ServerLevel server, Net net) {
        net.tick(server);
        if ((server.getGameTime() + worldPosition.asLong()) % 20 != 0) {
            return;
        }
        if (linked != net.linked()) {
            linked = net.linked();
            dirty = true;
        }
        if (keep > 0) {
            double target = keep();
            if (light > target) {
                double stored = net.putLight((long) (light - target));
                light -= stored;
                if (stored > 0) {
                    Progress.award(level.getServer(), user, "net_light");
                }
            } else {
                light += net.takeLight((long) (target - light));
            }
        }
        orders.dropWithout(sky.constellations().stream().filter(c -> c.shape() == Shape.RING && c.enabled()).map(Constellation::color).toList());
        deliverOrders();
    }

    private void deliverOrders() {
        if (orders.deliver(net)) {
            Progress.award(level.getServer(), user, "net_order");
            setChanged();
        }
    }

    private void catchStars(ServerLevel server) {
        // Ein neuer Köder wirkt sofort und nicht erst nach der nächsten Sternschnuppe.
        fallTimer = Math.min(fallTimer, (int) Math.max(1, fallInterval() / Config.FALL_SPEED.get()));
        if (--fallTimer > 0) {
            return;
        }
        ItemStack bait = items.getStackInSlot(BAIT_SLOT);
        StarColor color = baitColor(bait);
        int size = 1 + upgrade(Upgrade.SIZE);
        if (color != null) {
            size += isRich(bait, color) ? RICH_BAIT_BONUS : 0;
            items.extractItem(BAIT_SLOT, 1, false);
        } else {
            color = StarColor.byIndex(server.random.nextInt(StarColor.COUNT));
        }
        catchStar(color, size);
        fallTimer = (int) Math.max(1, fallInterval() / Config.FALL_SPEED.get());

        double[] from = SkyDome.point(server.random.nextDouble() * 18 - 3, server.random.nextDouble() * 4 - 3,
                facing().getStepX(), facing().getStepZ(), SkyDome.RADIUS * 0.95);
        Vec3 center = Vec3.atCenterOf(worldPosition);
        FxPayload.send(server, FxPayload.Kind.STAR, color, center.add(from[0], from[1], from[2]), center.add(0, 0.3, 0), FALL_TICKS);
        if (fallTimer > 40) {
            server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 0.8f + color.ordinal() * 0.15f);
        }
    }

    public void catchStar(StarColor color, int size) {
        pouch.add(color, size);
        if (auto) {
            pouch.upgrade(sky);
        }
        changed();
    }

    private void pulse(ServerLevel server) {
        pulses++;
        if (pulses % 2 == 0) {
            pushOutput(server);
        }
        List<Constellation> all = sky.constellations();
        for (int i = 0; i < all.size(); i++) {
            Constellation c = all.get(i);
            if (c.shape() == null || !c.enabled()) {
                continue;
            }
            switch (c.shape()) {
                case TRIANGLE -> bless(server, c);
                case RING -> weave(server, c, i);
                case CROWN -> rain(server, c, i);
                case HOURGLASS -> accelerate(server, c, i);
                case CHAIN -> zap(server, c);
                case KITE -> { }
            }
        }
    }

    /** Ganze Schritte, die seit dem letzten Mal zusammengekommen sind. */
    private int advance(int index, double perTick) {
        double value = progress.getOrDefault(index, 0.0) + perTick * PULSE * Config.ITEMS.get();
        int whole = (int) Math.min(value, 100_000);
        progress.put(index, value - whole);
        return whole;
    }

    private void bless(ServerLevel server, Constellation c) {
        if (pulses % 16 != 0) {
            return;
        }
        for (Player player : server.getEntitiesOfClass(Player.class, area())) {
            Blessing.give(player, c.color(), level(c), BLESSING_TICKS);
        }
    }

    private AABB area() {
        return new AABB(worldPosition).inflate(range(), Math.max(24, range()), range());
    }

    private void rain(ServerLevel server, Constellation c, int index) {
        if (freeOutput() == 0) {
            outputBlocked = true;
            return;
        }
        int count = advance(index, StarMath.itemsPerTick(power(c)));
        if (count == 0) {
            return;
        }
        // Bei hohen Stufen wird nicht jeder Gegenstand einzeln ausgewürfelt.
        int rolls = Math.min(count, 8);
        for (int roll = 0; roll < rolls; roll++) {
            int times = count / rolls + (roll < count % rolls ? 1 : 0);
            for (ItemStack stack : Rain.roll(server, c.color(), level(c))) {
                outputBlocked = store(stack, stack.getCount() * times) > 0;
            }
        }
        if (server.random.nextInt(4) == 0) {
            Star star = c.stars().get(server.random.nextInt(c.stars().size()));
            FxPayload.send(server, FxPayload.Kind.STAR, c.color(), starPosition(star), Vec3.atCenterOf(worldPosition), FALL_TICKS);
        }
    }

    private void weave(ServerLevel server, Constellation c, int index) {
        int level = level(c);
        boolean ordered = orders.has(c.color());
        boolean any = ordered;
        for (int slot = FIRST_INPUT; slot < FIRST_OUTPUT && !any; slot++) {
            any = Weaving.find(server, items.getStackInSlot(slot), c.color(), level) != null;
        }
        if (!any) {
            return;
        }
        double steps = Math.min(100_000, progress.getOrDefault(index, 0.0) + StarMath.weavesPerTick(power(c)) * PULSE * Config.ITEMS.get());
        if (ordered) {
            steps = orders.work(c.color(), steps);
            deliverOrders();
            setChanged();
        }
        // Bestellungen gehen vor, danach kommt der Vorrat an die Reihe.
        boolean saving = orders.has(c.color());
        for (int slot = FIRST_INPUT; slot < FIRST_OUTPUT && !saving; slot++) {
            ItemStack input = items.getStackInSlot(slot);
            Weaving.Result result = Weaving.find(server, input, c.color(), level);
            if (result == null) {
                continue;
            }
            int wanted = input.getCount() / result.count();
            int fits = space(result.stack()) / result.stack().getCount();
            int times = Math.min(Math.min(wanted, fits), (int) (steps / result.effort()));
            outputBlocked = fits < wanted;
            // Reichen die Schritte noch nicht, wird für diesen Gegenstand angespart.
            saving = times < Math.min(wanted, fits);
            if (times > 0) {
                items.extractItem(slot, times * result.count(), false);
                store(result.stack(), result.stack().getCount() * times);
                steps -= times * result.effort();
            }
        }
        progress.put(index, saving ? steps : steps % 1);
    }

    private void accelerate(ServerLevel server, Constellation c, int index) {
        Accelerator accelerator = accelerators.get(index);
        if (accelerator == null || !accelerator.fits(c.color(), range())) {
            accelerator = new Accelerator(c.color(), worldPosition, range());
            accelerators.put(index, accelerator);
        }
        accelerator.run(server, StarMath.extraTicks(level(c)), PULSE);
    }

    private void zap(ServerLevel server, Constellation c) {
        if (pulses % 4 != 0) {
            return;
        }
        int level = level(c);
        Vec3 center = Vec3.atCenterOf(worldPosition);
        List<LivingEntity> targets = server.getEntitiesOfClass(LivingEntity.class, area(), Zap::isEnemy).stream()
                .sorted(Comparator.comparingDouble(e -> e.distanceToSqr(center))).limit(c.stars().size() - 2 + level / 3).toList();
        for (int i = 0; i < targets.size(); i++) {
            Zap.hit(server, starPosition(c.stars().get(i % c.stars().size())), targets.get(i), c.color(), level, null,
                    stack -> stack.copyWithCount(store(stack, stack.getCount())));
        }
    }

    // ---- Gegenstände

    private boolean canWeave(ItemStack stack) {
        return level instanceof ServerLevel server && sky.constellations().stream().anyMatch(c ->
                c.shape() == Shape.RING && c.enabled() && Weaving.find(server, stack, c.color(), level(c)) != null);
    }

    /** Ein Rohr mit nur einer Zutat soll nicht alle drei Plätze belegen. */
    private boolean sameInputElsewhere(int slot, ItemStack stack) {
        for (int i = FIRST_INPUT; i < FIRST_OUTPUT; i++) {
            if (i != slot && ItemStack.isSameItemSameComponents(items.getStackInSlot(i), stack)) {
                return true;
            }
        }
        return false;
    }

    private int freeOutput() {
        int free = 0;
        for (int i = FIRST_OUTPUT; i < SLOTS; i++) {
            free += items.getStackInSlot(i).isEmpty() ? 1 : 0;
        }
        return free;
    }

    private int space(ItemStack stack) {
        int space = 0;
        for (int i = FIRST_OUTPUT; i < SLOTS; i++) {
            ItemStack there = items.getStackInSlot(i);
            if (there.isEmpty()) {
                space += stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(there, stack)) {
                space += stack.getMaxStackSize() - there.getCount();
            }
        }
        return space;
    }

    /** Legt so viel wie möglich in die Ausgabe und gibt zurück, wie viel nicht gepasst hat. */
    public int store(ItemStack stack, int count) {
        for (int pass = 0; pass < 2; pass++) {
            for (int i = FIRST_OUTPUT; i < SLOTS && count > 0; i++) {
                ItemStack there = items.getStackInSlot(i);
                if (pass == 0 ? there.isEmpty() || !ItemStack.isSameItemSameComponents(there, stack) : !there.isEmpty()) {
                    continue;
                }
                int moved = Math.min(count, stack.getMaxStackSize() - there.getCount());
                if (moved > 0) {
                    items.setStackInSlot(i, stack.copyWithCount(there.getCount() + moved));
                    count -= moved;
                }
            }
        }
        return count;
    }

    private void pushOutput(ServerLevel server) {
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
            for (Direction side : Direction.values()) {
                ItemStack stack = items.getStackInSlot(slot);
                if (stack.isEmpty()) {
                    break;
                }
                BlockCapabilityCache<IItemHandler, Direction> cache = neighbours[side.ordinal()];
                if (cache == null) {
                    cache = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, server, worldPosition.relative(side), side.getOpposite());
                    neighbours[side.ordinal()] = cache;
                }
                IItemHandler target = cache.getCapability();
                if (target != null) {
                    ItemStack rest = ItemHandlerHelper.insertItemStacked(target, stack.copy(), false);
                    if (rest.getCount() != stack.getCount()) {
                        items.setStackInSlot(slot, rest);
                        outputBlocked = false;
                    }
                }
            }
        }
        if (freeOutput() > 0) {
            outputBlocked = false;
        }
    }

    public ItemStack asItem() {
        ItemStack stack = new ItemStack(ModContent.LOOM_ITEM.get());
        if (!isUntouched() && level != null) {
            saveToItem(stack, level.registryAccess());
        }
        return stack;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        beasts.hide();
        closeNet();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        closeNet();
    }

    private void closeNet() {
        if (net != null) {
            net.close();
        }
    }

    // ---- Menü

    public void addViewer(int change) {
        viewers = Math.max(0, viewers + change);
        dirty |= change > 0;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.sternweber.star_loom");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new LoomMenu(id, inventory, this);
    }

    void setUser(Player player) {
        user = player.getUUID();
        setChanged();
    }

    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    // ---- Speichern und Netzwerk

    private void write(CompoundTag tag) {
        tag.putIntArray(STARS_TAG, sky.starsToInts());
        tag.putIntArray("links", sky.linksToInts());
        tag.putIntArray("pouch", pouch.toInts());
        tag.putIntArray("upgrades", upgrades);
        tag.putDouble("light", light);
        tag.putDouble("gathered", gathered);
        tag.putInt("origin", origin);
        tag.putInt("prisms", prisms);
        tag.putBoolean("auto", auto);
        tag.putBoolean("blocked", outputBlocked);
        tag.putInt("keep", keep);
        tag.putBoolean("linked", linked);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        write(tag);
        tag.put("items", items.serializeNBT(registries));
        beasts.save(tag, registries);
        if (user != null) {
            tag.putUUID("user", user);
        }
        if (!orders.isEmpty()) {
            tag.put("orders", orders.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sky.load(tag.getIntArray(STARS_TAG), tag.getIntArray("links"));
        pouch.load(tag.getIntArray("pouch"));
        int[] saved = tag.getIntArray("upgrades");
        System.arraycopy(saved, 0, upgrades, 0, Math.min(saved.length, upgrades.length));
        light = tag.getDouble("light");
        gathered = tag.getDouble("gathered");
        origin = tag.getInt("origin");
        prisms = tag.getInt("prisms");
        auto = !tag.contains("auto") || tag.getBoolean("auto");
        outputBlocked = tag.getBoolean("blocked");
        keep = Math.clamp(tag.getInt("keep"), 0, KEEPS.length - 1);
        linked = tag.getBoolean("linked");
        user = tag.hasUUID("user") ? tag.getUUID("user") : null;
        if (tag.contains("orders")) {
            orders.load(tag.getCompound("orders"), registries);
        }
        beasts.load(tag, registries);
        if (tag.contains("items", Tag.TAG_COMPOUND)) {
            items.deserializeNBT(registries, tag.getCompound("items"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
