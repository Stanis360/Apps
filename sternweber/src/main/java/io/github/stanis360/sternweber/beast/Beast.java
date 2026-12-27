package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.block.GateBlockEntity;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.logic.SkyDome;
import io.github.stanis360.sternweber.magic.Progress;
import io.github.stanis360.sternweber.magic.Storage;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Sternentier. Alles Wichtige steht im Webstuhl, das Wesen in der Welt zeigt es nur.
 * So geht nichts verloren, wenn ein Chunk entladen wird oder jemand das Wesen löscht.
 */
public abstract class Beast {
    /** Wie das Tier von Platz zu Platz kommt. */
    enum Gait { WALK, HOP, FLY, FLOAT }

    private static final int THINK_TICKS = 10;
    private static final int IDLE_TICKS = 100;
    private static final double SKY_SPEED = 1.4;
    private static final int AWAKE_TICKS = 200;
    private static final TicketType<BlockPos> AWAKE = TicketType.create("sternweber_beast", Vec3i::compareTo, AWAKE_TICKS);

    private final BeastKind kind;
    private int id;
    private double fed;
    private boolean resting;
    @Nullable
    private UUID owner;
    private final List<Place> places = new ArrayList<>();
    private final List<Wish> wishes = new ArrayList<>();
    protected final List<ItemStack> cargo = new ArrayList<>();

    /** null solange das Tier am Himmel steht. */
    @Nullable
    private Vec3 pos;
    private boolean rising;
    /** Das Tor, hinter dem das Tier gerade ist, null auf der Seite des Webstuhls. */
    @Nullable
    private GlobalPos beyond;
    /** Das Tor, hinter dem das Ziel liegt. */
    @Nullable
    private GlobalPos goalBeyond;
    private Vec3 legStart = Vec3.ZERO;
    @Nullable
    private Vec3 goal;
    private int idle;
    private int thinkIn;
    protected String status = "waits";
    @Nullable
    private StarBeast body;

    protected Beast(BeastKind kind) {
        this.kind = kind;
    }

    static Beast create(BeastKind kind) {
        return switch (kind) {
            case FOX -> new Fox();
            case OWL -> new Owl();
            case HARE -> new Hare();
            case WHALE -> new Whale();
            case LION -> new Lion();
            case SWAN -> new Swan();
        };
    }

    // ---- Aufgabe des Tiers

    abstract Gait gait();

    /** Sucht das nächste Ziel in der Welt, null wenn es gerade nichts zu tun gibt. */
    @Nullable
    abstract Vec3 plan(ServerLevel level, LoomBlockEntity loom);

    /** Läuft jeden Tick, solange das Tier am Ziel ist. @return true, wenn es dort fertig ist */
    abstract boolean arrived(ServerLevel level, LoomBlockEntity loom);

    /** Der Platz, zu dem {@link #plan} führt, nur für Tiere, die durch ein Sternentor laufen. */
    @Nullable
    Place destination() {
        return null;
    }

    boolean usesGates() {
        return false;
    }

    /** Arbeit, für die das Tier nirgends hingehen muss. */
    void always(ServerLevel level, LoomBlockEntity loom) {}

    // ---- Ablesen

    public int id() {
        return id;
    }

    void setId(int id) {
        this.id = id;
    }

    public BeastKind kind() {
        return kind;
    }

    public double fed() {
        return fed;
    }

    public int level() {
        return BeastMath.level(fed);
    }

    public boolean resting() {
        return resting;
    }

    public String status() {
        return status;
    }

    public List<Place> places() {
        return places;
    }

    public List<Wish> wishes() {
        return wishes;
    }

    public List<ItemStack> cargo() {
        return cargo;
    }

    /** Wo das Tier gerade arbeitet, null solange es am Himmel steht. */
    @Nullable
    public Vec3 position() {
        return pos;
    }

    @Nullable
    protected UUID owner() {
        return owner;
    }

    protected List<Place> places(BeastRole role) {
        return places.stream().filter(place -> place.role() == role).toList();
    }

    // ---- Bedienen

    void setOwner(UUID owner) {
        this.owner = owner;
    }

    void feed(double power) {
        fed += power;
    }

    void toggleRest() {
        resting = !resting;
        goal = null;
        thinkIn = 0;
    }

    /** Neuer Platz oder die nächste Aufgabe für einen bekannten, nach der letzten wird er wieder vergessen. @return Name der Meldung */
    String show(ServerLevel level, LoomBlockEntity loom, BlockPos pos, Direction side) {
        GlobalPos at = GlobalPos.of(level.dimension(), pos.immutable());
        int index = -1;
        for (int i = 0; i < places.size(); i++) {
            index = places.get(i).at().equals(at) ? i : index;
        }
        List<BeastRole> fitting = kind.roles.stream().filter(role -> fits(level, pos, side, role)).toList();
        goal = null;
        thinkIn = 0;
        if (index >= 0) {
            int next = fitting.indexOf(places.get(index).role()) + 1;
            if (next < fitting.size() && next > 0) {
                places.set(index, new Place(at, side, fitting.get(next)));
                return kind.id() + "." + fitting.get(next).id();
            }
            places.remove(index);
            return "forgotten";
        }
        if (fitting.isEmpty()) {
            return kind.id() + ".wrong";
        }
        if (places.size() >= BeastMath.maxPlaces(level())) {
            return "full";
        }
        if (!near(loom, at) && gateTo(loom, at) == null) {
            return usesGates() ? "far_gate" : "far";
        }
        places.add(new Place(at, side, fitting.getFirst()));
        return kind.id() + "." + fitting.getFirst().id();
    }

    private boolean near(LoomBlockEntity loom, GlobalPos at) {
        return at.dimension().equals(loom.getLevel().dimension()) && at.pos().closerThan(loom.getBlockPos(), BeastMath.reach(level()));
    }

    /** Das nahe Tor auf dem Weg zu einem fernen Platz. */
    @Nullable
    private GateBlockEntity gateTo(LoomBlockEntity loom, GlobalPos at) {
        double reach = BeastMath.reach(level());
        return !usesGates() ? null : GateBlockEntity.near((ServerLevel) loom.getLevel(), loom.getBlockPos(), reach).stream()
                .filter(gate -> gate.link().dimension().equals(at.dimension()) && gate.link().pos().closerThan(at.pos(), reach)).findFirst().orElse(null);
    }

    /** Hält die Kisten hinter einem Tor geladen, solange das Tier dort arbeitet. */
    private void keepAwake(ServerLevel level, LoomBlockEntity loom) {
        if (!usesGates() || (level.getGameTime() + id) % (AWAKE_TICKS / 2) != 0) {
            return;
        }
        for (Place place : places) {
            GateBlockEntity gate = near(loom, place.at()) ? null : gateTo(loom, place.at());
            ServerLevel there = gate == null ? null : level.getServer().getLevel(place.at().dimension());
            if (there != null) {
                for (BlockPos pos : List.of(place.pos(), gate.link().pos())) {
                    there.getChunkSource().addRegionTicket(AWAKE, new ChunkPos(pos), 2, pos);
                }
            }
        }
    }

    /** Ob dieser Block zu der Aufgabe passt. */
    boolean fits(ServerLevel level, BlockPos pos, Direction side, BeastRole role) {
        return Storage.at(level, pos, side) != null;
    }

    void wish(int slot, ItemStack stack, int count, boolean hold) {
        thinkIn = 0;
        if (slot >= 0 && slot < wishes.size()) {
            if (stack.isEmpty() || count <= 0) {
                wishes.remove(slot);
            } else {
                wishes.set(slot, new Wish(stack.copyWithCount(1), Math.min(count, Wish.MAX), hold));
            }
        } else if (!stack.isEmpty() && wishes.size() < BeastMath.MAX_WISHES && wishes.stream().noneMatch(w -> w.matches(stack))) {
            wishes.add(new Wish(stack.copyWithCount(1), Math.clamp(count, 1, Wish.MAX), hold));
        }
    }

    // ---- Laufen

    void tick(ServerLevel level, LoomBlockEntity loom, int index) {
        if (!resting) {
            keepAwake(level, loom);
            always(level, loom);
            work(level, loom);
        } else {
            status = "rests";
        }
        if (goal != null && !resting) {
            idle = 0;
            rising = false;
            if (pos == null) {
                pos = skyPlace(loom, index);
                legStart = pos;
            }
        } else if (pos != null && (resting || ++idle > IDLE_TICKS)) {
            rising = true;
        }
        if (pos != null) {
            Vec3 target = rising ? skyPlace(loom, index) : goal;
            GlobalPos side = rising ? null : goalBeyond;
            if (target != null && !Objects.equals(beyond, side)) {
                throughGate(level, loom, beyond != null ? beyond : side);
            } else if (target != null) {
                move(world(level), target);
            }
            if (pos != null && rising && beyond == null && pos.closerThan(target, 0.1)) {
                pos = null;
                rising = false;
            }
        }
        show(level, loom, index);
    }

    /** Die Welt, in der das Tier gerade läuft. */
    private ServerLevel world(ServerLevel home) {
        ServerLevel there = beyond == null ? home : home.getServer().getLevel(beyond.dimension());
        return there == null ? home : there;
    }

    /** Läuft zum Tor und auf der anderen Seite wieder heraus. */
    private void throughGate(ServerLevel level, LoomBlockEntity loom, GlobalPos far) {
        GateBlockEntity home = GateBlockEntity.near(level, loom.getBlockPos(), BeastMath.reach(level())).stream()
                .filter(gate -> far.equals(gate.link())).findFirst().orElse(null);
        ServerLevel there = level.getServer().getLevel(far.dimension());
        GateBlockEntity away = home == null || there == null || !there.isLoaded(far.pos()) ? null : GateBlockEntity.at(level.getServer(), far);
        if (away == null) {
            // Das Tor ist fort. Das Tier kehrt mit seiner Ladung an den Himmel zurück.
            hide();
            pos = null;
            beyond = null;
            goal = null;
            return;
        }
        GateBlockEntity from = beyond == null ? home : away;
        GateBlockEntity to = beyond == null ? away : home;
        if (!pos.closerThan(from.step(), 0.3)) {
            move(world(level), from.step());
            return;
        }
        GateBlockEntity.flash(List.of(from, to));
        Progress.award(level.getServer(), owner, "beast_gate");
        hide();
        beyond = beyond == null ? far : null;
        pos = to.step();
        legStart = pos;
    }

    private boolean atGoal() {
        return goal != null && pos != null && Objects.equals(beyond, goalBeyond) && pos.closerThan(goal, 0.3);
    }

    private void work(ServerLevel level, LoomBlockEntity loom) {
        if (atGoal()) {
            if (arrived(level, loom)) {
                goal = null;
                thinkIn = 0;
            } else {
                return;
            }
        }
        if (thinkIn-- > 0) {
            return;
        }
        thinkIn = THINK_TICKS;
        if (goal != null && gait() != Gait.FLOAT && !chases()) {
            return;
        }
        if (!loom.hasLight(BeastMath.cost(level()))) {
            status = "no_light";
            goal = null;
            return;
        }
        Vec3 next = plan(level, loom);
        goalBeyond = null;
        if (next != null && destination() != null && !near(loom, destination().at())) {
            GateBlockEntity gate = gateTo(loom, destination().at());
            goalBeyond = gate == null ? null : gate.link();
            next = gate == null ? null : next;
        }
        if (next != null && goal == null && pos != null) {
            legStart = pos;
        }
        goal = next;
        status = next != null ? "works" : status.equals("works") || status.equals("no_light") || status.equals("rests") ? "waits" : status;
    }

    /** Das Ziel bewegt sich, darum wird unterwegs weiter gesucht. */
    boolean chases() {
        return false;
    }

    /** Bezahlt eine Runde Arbeit mit Sternenlicht. */
    protected boolean pay(LoomBlockEntity loom) {
        boolean paid = loom.spendLight(BeastMath.cost(level()));
        if (paid) {
            MinecraftServer server = loom.getLevel().getServer();
            Progress.award(server, owner, "beast/" + kind.id());
            Progress.award(server, owner, "all_beasts", kind.id());
        }
        return paid;
    }

    private void move(ServerLevel level, Vec3 target) {
        Vec3 way = target.subtract(pos);
        double flat = way.horizontalDistance();
        boolean sky = rising || Math.abs(pos.y - target.y) > 20;
        double speed = sky ? SKY_SPEED : gait() == Gait.FLOAT ? Math.min(0.25, BeastMath.speed(level()) * 0.4) : BeastMath.speed(level());
        double length = way.length();
        if (length <= speed) {
            pos = target;
            return;
        }
        if (sky || gait() == Gait.FLOAT) {
            legStart = pos;
            pos = pos.add(way.scale(speed / length));
            return;
        }
        double total = Math.max(0.1, target.subtract(legStart).horizontalDistance());
        double done = Mth.clamp(1 - flat / total, 0, 1);
        double x = flat < 1e-3 ? 0 : way.x / flat * Math.min(speed, flat);
        double z = flat < 1e-3 ? 0 : way.z / flat * Math.min(speed, flat);
        double y = switch (gait()) {
            case FLY -> Mth.lerp(done, legStart.y, target.y) + Math.sin(done * Math.PI) * Math.min(5, 0.8 + total * 0.22);
            default -> ground(level, pos.add(x, 0, z), flat < 1.5 ? target.y : Mth.lerp(0.2, pos.y, target.y));
        };
        // Stufen und das letzte Stück nach oben gehen weich.
        double climb = Math.max(speed, 0.3);
        pos = new Vec3(pos.x + x, pos.y + Mth.clamp(y - pos.y, -climb, climb), pos.z + z);
    }

    /** Höhe des Bodens nahe der jetzigen Höhe. Über der Leere läuft das Tier einfach auf Sternenlicht weiter. */
    private static double ground(ServerLevel level, Vec3 at, double otherwise) {
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        int start = Mth.floor(at.y + 0.01);
        for (int dy = 2; dy >= -3; dy--) {
            block.set(at.x, start + dy - 1, at.z);
            if (!level.isLoaded(block)) {
                return otherwise;
            }
            var shape = level.getBlockState(block).getCollisionShape(level, block);
            if (!shape.isEmpty()) {
                double top = block.getY() + shape.max(Direction.Axis.Y);
                block.move(0, 1, 0);
                if (level.getBlockState(block).getCollisionShape(level, block).isEmpty()) {
                    return top;
                }
            }
        }
        return otherwise;
    }

    /** Unter dem Tuch des Himmels nebeneinander, damit alle Tiere als Sternbilder zu sehen sind. */
    private Vec3 skyPlace(LoomBlockEntity loom, int index) {
        double x = 6 + (index % 2 == 0 ? 1 : -1) * ((index % 6 + 1) / 2) * 3.1 + (index / 6 % 2) * 1.5;
        double[] p = SkyDome.point(x, 10.2 + index / 6 * 2.2, loom.facing().getStepX(), loom.facing().getStepZ(), SkyDome.RADIUS * 0.9);
        return Vec3.atCenterOf(loom.getBlockPos()).add(p[0], p[1], p[2]);
    }

    private void show(ServerLevel home, LoomBlockEntity loom, int index) {
        ServerLevel level = world(home);
        Vec3 at = pos != null ? pos : skyPlace(loom, index);
        if (!level.isLoaded(BlockPos.containing(at))) {
            hide();
            return;
        }
        if (body == null || body.isRemoved() || body.level() != level) {
            body = ModContent.STAR_BEAST.get().create(level);
            if (body == null) {
                return;
            }
            body.bind(this, loom);
            body.setPos(at);
            level.addFreshEntity(body);
        }
        body.follow(at, pos == null ? StarBeast.FIGURE : rising || at.y > highest(loom) ? StarBeast.COMET : StarBeast.BODY,
                atGoal());
        body.look(level(), cargo.isEmpty() ? ItemStack.EMPTY : cargo.getFirst());
    }

    /** Oberhalb davon kommt das Tier gerade vom Himmel oder steigt hinauf. */
    private double highest(LoomBlockEntity loom) {
        double y = beyond != null ? pos.y : Math.max(loom.getBlockPos().getY(), goal == null ? pos.y - 1 : goal.y);
        return y + 12;
    }

    void hide() {
        if (body != null) {
            body.discard();
            body = null;
        }
    }

    // ---- Helfer für die Aufgaben

    /** Freier Standplatz vor dem Block, am liebsten auf der angeklickten Seite. */
    protected static Vec3 beside(ServerLevel level, Place place) {
        BlockPos pos = place.pos();
        List<Direction> sides = new ArrayList<>(List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST));
        if (place.side().getAxis().isHorizontal()) {
            sides.addFirst(place.side());
        }
        for (int down = 0; down <= 1; down++) {
            for (Direction side : sides) {
                BlockPos next = pos.relative(side).below(down);
                if (free(level, next) && !level.getBlockState(next.below()).getCollisionShape(level, next.below()).isEmpty()) {
                    return Vec3.atBottomCenterOf(next).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.25));
                }
            }
        }
        return onTop(level, place);
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    protected static Vec3 onTop(ServerLevel level, Place place) {
        BlockPos pos = place.pos();
        var shape = level.getBlockState(pos).getShape(level, pos);
        return Vec3.atBottomCenterOf(pos).add(0, shape.isEmpty() ? 1 : shape.max(Direction.Axis.Y), 0);
    }

    protected int carried() {
        return cargo.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Nimmt bis zu amount passende Gegenstände aus der Kiste. */
    protected int take(IItemHandler from, Predicate<ItemStack> wanted, int amount) {
        int taken = 0;
        for (int slot = 0; slot < from.getSlots() && taken < amount; slot++) {
            ItemStack there = from.getStackInSlot(slot);
            if (there.isEmpty() || !wanted.test(there)) {
                continue;
            }
            ItemStack stack = from.extractItem(slot, Math.min(amount - taken, there.getMaxStackSize()), false);
            if (!stack.isEmpty()) {
                taken += stack.getCount();
                load(stack);
            }
        }
        return taken;
    }

    protected void load(ItemStack stack) {
        for (ItemStack there : cargo) {
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                there.grow(stack.getCount());
                return;
            }
        }
        cargo.add(stack.copy());
    }

    /** Legt die Ladung hinein. @return true wenn sich etwas bewegt hat */
    protected boolean unload(@Nullable IItemHandler into) {
        if (into == null) {
            return false;
        }
        int before = carried();
        cargo.replaceAll(stack -> put(into, stack));
        cargo.removeIf(ItemStack::isEmpty);
        return carried() < before;
    }

    /** Auch für Mengen über einem Stapel. @return der Rest */
    protected static ItemStack put(IItemHandler into, ItemStack stack) {
        ItemStack rest = stack.copy();
        while (!rest.isEmpty()) {
            ItemStack part = rest.copyWithCount(Math.min(rest.getCount(), rest.getMaxStackSize()));
            int left = Storage.insert(into, part.copy(), false).getCount();
            rest.shrink(part.getCount() - left);
            if (left > 0) {
                break;
            }
        }
        return rest;
    }

    protected static boolean accepts(@Nullable IItemHandler into, ItemStack stack) {
        return into != null && Storage.insert(into, stack.copyWithCount(1), true).isEmpty();
    }

    protected static int count(IItemHandler in, Predicate<ItemStack> wanted) {
        int count = 0;
        for (int slot = 0; slot < in.getSlots(); slot++) {
            ItemStack stack = in.getStackInSlot(slot);
            count += !stack.isEmpty() && wanted.test(stack) ? stack.getCount() : 0;
        }
        return count;
    }

    protected void sparkle(ServerLevel level, Vec3 at) {
        FxPayload.send(level, FxPayload.Kind.NOVA, kind.color, at.add(0, 0.1, 0), at.add(0, 0.25, 0), 5);
    }

    // ---- Speichern und Netzwerk

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putByte("kind", (byte) kind.ordinal());
        tag.putDouble("fed", fed);
        tag.putBoolean("resting", resting);
        tag.putString("status", status);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
        ListTag placeTags = new ListTag();
        places.forEach(place -> placeTags.add(place.save()));
        tag.put("places", placeTags);
        ListTag wishTags = new ListTag();
        for (Wish wish : wishes) {
            CompoundTag entry = new CompoundTag();
            entry.put("stack", wish.stack().save(registries));
            entry.putInt("count", wish.count());
            entry.putBoolean("hold", wish.hold());
            wishTags.add(entry);
        }
        tag.put("wishes", wishTags);
        ListTag cargoTags = new ListTag();
        for (ItemStack stack : cargo) {
            CompoundTag entry = new CompoundTag();
            entry.put("stack", stack.copyWithCount(1).save(registries));
            entry.putInt("count", stack.getCount());
            cargoTags.add(entry);
        }
        tag.put("cargo", cargoTags);
        return tag;
    }

    public static Beast load(CompoundTag tag, HolderLookup.Provider registries) {
        Beast beast = create(BeastKind.byIndex(tag.getByte("kind")));
        beast.id = tag.getInt("id");
        beast.fed = tag.getDouble("fed");
        beast.resting = tag.getBoolean("resting");
        beast.status = tag.getString("status");
        beast.owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        for (Tag entry : tag.getList("places", Tag.TAG_COMPOUND)) {
            Place place = Place.load((CompoundTag) entry);
            if (place != null) {
                beast.places.add(place);
            }
        }
        for (Tag entry : tag.getList("wishes", Tag.TAG_COMPOUND)) {
            CompoundTag wish = (CompoundTag) entry;
            ItemStack stack = ItemStack.parseOptional(registries, wish.getCompound("stack"));
            if (!stack.isEmpty()) {
                beast.wishes.add(new Wish(stack, wish.getInt("count"), wish.getBoolean("hold")));
            }
        }
        for (Tag entry : tag.getList("cargo", Tag.TAG_COMPOUND)) {
            CompoundTag cargo = (CompoundTag) entry;
            ItemStack stack = ItemStack.parseOptional(registries, cargo.getCompound("stack"));
            if (!stack.isEmpty()) {
                stack.setCount(cargo.getInt("count"));
                beast.cargo.add(stack);
            }
        }
        return beast;
    }
}
