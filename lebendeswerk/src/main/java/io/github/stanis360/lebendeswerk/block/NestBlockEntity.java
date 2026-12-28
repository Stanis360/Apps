package io.github.stanis360.lebendeswerk.block;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.WorkConfig;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.item.Living;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.Plan;
import io.github.stanis360.lebendeswerk.logic.RoomKind;
import io.github.stanis360.lebendeswerk.logic.Style;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.menu.WorkMenu;
import io.github.stanis360.lebendeswerk.net.WorkAction;
import io.github.stanis360.lebendeswerk.net.WorkState;
import io.github.stanis360.lebendeswerk.work.Guide;
import io.github.stanis360.lebendeswerk.work.Juices;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import io.github.stanis360.lebendeswerk.work.Orders;
import io.github.stanis360.lebendeswerk.work.Seating;
import io.github.stanis360.lebendeswerk.work.Shopping;
import io.github.stanis360.lebendeswerk.work.Stock;
import io.github.stanis360.lebendeswerk.work.Way;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Das Gehirn des Werks: Körper, Organe, Fressen, Trinken und Abgeben. Gerechnet wird in {@link Metabolism}. */
public final class NestBlockEntity extends BlockEntity {
    private static final int EVENT_BITE = 1;
    /** So viel FE lädt das Haus je halber Sekunde in ein Teil, und so viel behält es für sich. */
    private static final int NURSE_RATE = 500_000;
    private static final int NURSE_KEEPS = 50_000;
    /** So lange dauert das sichtbare Wachsen in Ticks. */
    public static final int GROW_TIME = 80;

    public final ItemStackHandler organs = new ItemStackHandler(WorkMath.CHAMBERS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof OrganItem && hosts(slot);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            dirty = true;
            setChanged();
        }
    };
    public final Metabolism metabolism = new Metabolism();
    private int stage = 1;
    private Style style = Style.MODERN;
    /** Wohnräume. Fehlt einer, ist er für ein Organ da. */
    private final Map<Integer, RoomKind.Use> rooms = new TreeMap<>();
    @Nullable
    private Plan plan;
    @Nullable
    private UUID owner;

    private boolean dirty = true;
    @Nullable
    private Body placed;
    /** Für welche Größe zuletzt gebaut wurde, 0 nach dem Hinstellen. Danach gehört der Platz in den Räumen den Spielern. */
    private int built;
    /** Ob der AE2-Raum angebaut ist und ob er schon in der Welt steht. */
    private boolean wing;
    /** Wahr, solange das Haus für sich selbst etwas aus dem ME-Lager holt. */
    public boolean fetching;
    private WorkState.Wish wish = WorkState.Wish.NONE;
    private boolean builtWing;
    /** Ob der AE2-Raum ab der Villa den breiten Quergang hat, siehe {@link Plan#of}. */
    private boolean hall;
    private boolean builtHall;
    @Nullable
    private Ways ways;
    private long active;
    private long sentActive;
    private boolean sync;
    private final Set<String> awarded = new HashSet<>();

    // Nur auf dem Client
    public long grownAt = -1000;
    public long bitAt = -1000;
    /** Gemerktes des Zeichners. */
    @Nullable
    public Object view;

    @Nullable
    private Nerves nerves;
    /** Was die Nerven sich merken. Bleibt auch erhalten, wenn AE2 einmal fehlt. */
    public CompoundTag nerveData = new CompoundTag();
    private Orders.Mode jobs = Orders.Mode.MAIN;
    /** Was in den Regalen steht, nach ihrer Nummer. */
    private List<Good> goods = List.of();
    private boolean linked;
    /** Stufe beim letzten Happen. */
    private int grown;

    public NestBlockEntity(BlockPos pos, BlockState state) {
        super(Content.NEST_ENTITY.get(), pos, state);
        metabolism.listener = this::done;
        metabolism.once = this::toggle;
    }

    public int stage() {
        return stage;
    }

    public Body body() {
        if (plan == null) {
            plan = Plan.of(stage, style, rooms, wing, hall);
        }
        return new Body(worldPosition, getBlockState().getValue(NestBlock.FACING), plan);
    }

    public Style style() {
        return style;
    }

    public RoomKind.Use room(int chamber) {
        return rooms.getOrDefault(chamber, RoomKind.Use.DEFAULT);
    }

    /** Ob in diesen Raum ein Organ passt. */
    public boolean hosts(int chamber) {
        return WorkMath.open(stage, chamber) && room(chamber).kind() == RoomKind.ORGAN;
    }

    public boolean working(int chamber) {
        return (active >> chamber & 1) != 0;
    }

    public boolean anyWorking() {
        return active != 0;
    }

    /** Frisch hingestellt: Das ganze Haus wird neu gebaut. */
    void moved() {
        built = 0;
        setChanged();
    }

    public void owner(Player player) {
        owner = player.getUUID();
        setChanged();
    }

    boolean worthKeeping() {
        if (stage > 1 || style != Style.MODERN || !rooms.isEmpty() || metabolism.energy > 0 || !metabolism.stock.entries.isEmpty() || !metabolism.orders.isEmpty() || !metabolism.growth.eaten.isEmpty() || !metabolism.juices.isEmpty()) {
            return true;
        }
        for (int i = 0; i < organs.getSlots(); i++) {
            if (!organs.getStackInSlot(i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Körper

    /** Der erste Block, der dem Haus im Weg ist, oder {@code null}. Was in den Räumen steht, die es schon gibt, stört nicht. */
    @Nullable
    public static BlockPos blocked(Level level, Body body, @Nullable NestBlockEntity self) {
        for (Plan.Spot spot : body.plan().pieces.keySet()) {
            int chamber = body.plan().pieces.get(spot).chamber();
            if (chamber >= 0 && self != null && WorkMath.open(self.stage, chamber)) {
                continue;
            }
            if (!free(level, body.at(spot), self)) {
                return body.at(spot);
            }
        }
        Plan now = self == null ? null : self.body().plan();
        for (Plan.Spot spot : body.plan().hollow) {
            if ((now == null || !now.hollow.contains(spot)) && !free(level, body.at(spot), self)) {
                return body.at(spot);
            }
        }
        return null;
    }

    private static boolean free(Level level, BlockPos pos, @Nullable NestBlockEntity self) {
        NestBlockEntity other = Creatures.at(level, pos);
        if (other != null) {
            return other == self;
        }
        BlockState state = level.getBlockState(pos);
        return level.isInWorldBounds(pos) && (state.canBeReplaced() || HousePart.is(state));
    }

    public static Component needsRoom(Level level, Body body, BlockPos wall) {
        Plan plan = body.plan();
        return Component.translatable("gui.lebendeswerk.no_room", plan.max.x() - plan.min.x() + 1, plan.max.d() - plan.min.d() + 1, plan.max.y() + 1,
                level.getBlockState(wall).getBlock().getName(), wall.toShortString()).withStyle(ChatFormatting.RED);
    }

    private BlockState wanted(Plan.Piece piece, Body body) {
        return HousePart.state(piece, body.facing(), piece.chamber() >= 0 && !organs.getStackInSlot(piece.chamber()).isEmpty(), body.plan().style);
    }

    /** Baut das Haus oder bessert es aus. */
    private void apply() {
        Body body = body();
        Plan plan = body.plan();
        boolean fresh = !level.isClientSide && (built != stage || builtWing != wing || builtHall != hall);
        if (placed != null && !placed.equals(body)) {
            for (Plan.Spot spot : placed.plan().pieces.keySet()) {
                if (!plan.pieces.containsKey(spot)) {
                    remove(placed.at(spot));
                }
            }
        }
        boolean moved = !body.equals(placed);
        placed = body;
        if (fresh) {
            Plan before = built == 0 ? null : Plan.of(built, style, rooms, builtWing, builtHall);
            for (Plan.Spot spot : plan.hollow) {
                BlockPos pos = body.at(spot);
                if ((before == null || !before.hollow.contains(spot)) && !level.getBlockState(pos).isAir() && free(level, pos, this)) {
                    level.removeBlock(pos, false);
                }
            }
            built = stage;
            builtWing = wing;
            builtHall = hall;
            setChanged();
        }
        plan.pieces.forEach((spot, piece) -> {
            BlockPos pos = body.at(spot);
            if (!level.isLoaded(pos)) {
                return;
            }
            if (!level.isClientSide) {
                BlockState there = level.getBlockState(pos);
                BlockState want = wanted(piece, body);
                if (there != want && (there.canBeReplaced() || HousePart.is(there))) {
                    level.setBlock(pos, want, Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            if (Creatures.at(level, pos) != this) {
                Creatures.link(this, pos);
                level.invalidateCapabilities(pos);
            } else if (moved) {
                level.invalidateCapabilities(pos);
            }
        });
    }

    private void remove(BlockPos pos) {
        Creatures.unlink(this, pos);
        if (!level.isClientSide && HousePart.is(level.getBlockState(pos))) {
            level.removeBlock(pos, false);
        }
    }

    /** Mit dem Grundstein verschwindet das ganze Haus. */
    void vanish() {
        Body body = placed == null ? body() : placed;
        if (placed != null || built > 0) {
            body.plan().pieces.keySet().forEach(spot -> remove(body.at(spot)));
        }
        placed = null;
    }

    void touched() {
        if (nerves != null) {
            nerves.touch();
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (nerves != null) {
            nerves.close();
        }
        if (level != null && placed != null) {
            Body body = placed;
            body.plan().pieces.keySet().forEach(spot -> Creatures.unlink(this, body.at(spot)));
        }
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        placed = null;
    }

    // ---------------------------------------------------------------- Takt

    static void clientTick(Level level, BlockPos pos, BlockState state, NestBlockEntity nest) {
        if (!nest.body().equals(nest.placed)) {
            nest.apply();
        }
        long time = level.getGameTime() + pos.hashCode();
        if (nest.anyWorking() && time % 32 == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 2, pos.getZ() + 0.5, SoundEvents.WARDEN_HEARTBEAT, SoundSource.BLOCKS, 0.2f, 1.1f, false);
        }
        nest.breathe(level);
        long grown = level.getGameTime() - nest.grownAt;
        if (grown >= 0 && grown < GROW_TIME) {
            var box = nest.placed.bounds();
            for (int i = 0; i < 14; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, box.minX + level.random.nextDouble() * box.getXsize(), box.minY + level.random.nextDouble() * box.getYsize(),
                        box.minZ + level.random.nextDouble() * box.getZsize(), 0, 0.2, 0);
            }
        }
    }

    /** Was aus dem Dach kommt: Rauch, Funken oder Blütenblätter. */
    private void breathe(Level level) {
        Body body = placed;
        if (body == null || level.random.nextInt(style == Style.CHERRY ? 3 : 6) != 0) {
            return;
        }
        int back = body.plan().back;
        switch (style) {
            case WOOD -> {
                if (anyWorking()) {
                    Vec3 at = body.at(Plan.CHIMNEY_X, 0, back - 3).getBottomCenter();
                    level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, at.x, body.nest().getY() + body.plan().chimney + 1, at.z, 0, 0.06, 0);
                }
            }
            case CRYSTAL, CHERRY -> {
                Vec3 at = body.at(level.random.nextInt(18) - 1, body.plan().max.y() - (style == Style.CHERRY ? 5 : 0), level.random.nextInt(back + 3) - 2).getBottomCenter();
                level.addParticle(style == Style.CHERRY ? ParticleTypes.CHERRY_LEAVES : ParticleTypes.END_ROD, at.x, at.y + 1, at.z, 0, style == Style.CHERRY ? 0 : 0.02, 0);
            }
            default -> { }
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, NestBlockEntity nest) {
        nest.tick();
    }

    private void tick() {
        long time = level.getGameTime() + worldPosition.hashCode();
        if (!body().equals(placed) || time % 200 == 0) {
            apply();
        }
        if (nerves == null && Nerves.Source.create != null) {
            nerves = Nerves.Source.create.apply(this);
        }
        if (nerves != null) {
            nerves.tick();
        } else if (!metabolism.orders.out.entries.isEmpty()) {
            // AE2 ist nicht mehr da: Fertiges kommt in den Vorrat.
            metabolism.orders.out.entries.forEach(entry -> metabolism.stock.add(entry.item, entry.count, true));
            metabolism.orders.out.entries.clear();
        }
        Ways now = Ways.of(level);
        if (dirty || now != ways) {
            ways = now;
            metabolism.rebuild(level, organs::getStackInSlot, stage, jobs);
            apply();
            sync = true;
            dirty = false;
        }
        if (time % 20 == 0) {
            think();
        }
        int version = metabolism.stock.version;
        metabolism.tick();
        if (time % 5 == 0) {
            give();
        }
        if (time % 10 == 0) {
            if (metabolism.vented && level instanceof ServerLevel server) {
                // Überschüssiges Gas pustet das Haus durch das Dach.
                metabolism.vented = false;
                Vec3 roof = body().at(Plan.CHIMNEY_X, body().plan().max.y() + 1, body().plan().back - 3).getBottomCenter();
                server.sendParticles(ParticleTypes.CLOUD, roof.x, roof.y, roof.z, 4, 0.2, 0.1, 0.2, 0.03);
            }
            eat();
            nurse();
            drink();
            active = 0;
            for (int c = 0; c < WorkMath.CHAMBERS; c++) {
                Metabolism.Cell cell = metabolism.cell(c);
                if (cell != null && (cell.busy > 0 || !cell.organ.works && cell.organ != Organ.HEART && metabolism.usage > 0)) {
                    active |= 1L << c;
                }
            }
            if (active != sentActive) {
                sentActive = active;
                sync = true;
            }
        }
        if (time % 40 == 0) {
            stockShelves();
            if (nerves != null && nerves.feast(metabolism.growth)) {
                bite();
            }
        }
        if (time % 600 == 0) {
            awarded.clear();
        }
        if (version != metabolism.stock.version) {
            setChanged();
        }
        if (sync) {
            sync = false;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    // ---------------------------------------------------------------- Einkaufszettel

    /** Ziele, die keine Dinge sind, sondern ein Ausbau. */
    public static final String GROW = "grow";
    public static final String WING = "wing";

    /** Was ein Ausbau kostet, oder leer, wenn es ihn gerade nicht gibt. */
    public ItemStack price(String id) {
        return switch (id) {
            case GROW -> stage < WorkMath.MAX_STAGE ? growPrice(stage) : ItemStack.EMPTY;
            case WING -> stage >= Plan.FIRST_WING && !body().plan().wing ? wingPrice() : ItemStack.EMPTY;
            default -> ItemStack.EMPTY;
        };
    }

    public static boolean build(String id) {
        return id.equals(GROW) || id.equals(WING);
    }

    /** Vergleicht den Einkaufszettel mit dem Vorrat. Die Organe bekommen, was sie dafür tun sollen. */
    private void think() {
        if (wish.id().isEmpty()) {
            return;
        }
        boolean build = build(wish.id());
        ItemStack price = price(wish.id());
        Guide.Goal goal = !build ? Guide.Goal.parse(wish.id()) : price.isEmpty() ? null : Guide.Goal.of(price);
        Guide guide = Ways.of(level).guide();
        if (goal == null || !guide.knows(goal)) {
            forget();
            return;
        }
        int count = build ? price.getCount() : wish.count();
        fetch(guide, goal, count, build);
        Shopping list = guide.shop(goal, count, metabolism.stock::count, metabolism::juice, this::organ, stage);
        boolean done = list.ready >= count;
        if (wish.done() && !done) {
            // Fertig und herausgenommen
            forget();
            return;
        }
        if (done && !wish.done()) {
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.4f);
            Component text = build ? Component.translatable("gui.lebendeswerk.wish.ready." + wish.id()) : Component.translatable("gui.lebendeswerk.wish.ready", count, goal.name());
            for (Player player : level.players()) {
                if (player.getUUID().equals(owner) || body().bounds().inflate(16).contains(player.position())) {
                    player.displayClientMessage(text.copy().withStyle(ChatFormatting.GOLD), false);
                }
            }
        }
        wish = new WorkState.Wish(wish.id(), count, done);
        // Fertige Dinge darf auch eine Kiste oder ein Rohr abholen, ein Preis bleibt liegen, bis er bezahlt ist.
        dirty |= done && !build ? metabolism.wish(null, null) : metabolism.wish(list, build ? null : goal.item());
        setChanged();
    }

    /** Holt aus dem ME-Lager, was der Zettel braucht: zuerst fertige Zwischenstufen, dann Zutaten nur noch für den Rest. */
    private void fetch(Guide guide, Guide.Goal goal, int count, boolean build) {
        if (nerves == null || !nerves.linked() || wish.done()) {
            return;
        }
        // Erst muss das Haus wissen, was es annehmen soll.
        dirty |= metabolism.wish(guide.shop(goal, count, metabolism.stock::count, metabolism::juice, this::organ, stage), build ? null : goal.item());
        Item made = build ? null : goal.item();
        Shopping list = guide.shop(goal, count, ingredient -> {
            int n = metabolism.stock.count(ingredient);
            for (ItemStack stack : ingredient.getItems()) {
                n += stack.is(made) ? 0 : nerves.count(stack.getItem());
            }
            return n;
        }, metabolism::juice, this::organ, stage);
        Set<Item> brought = new HashSet<>();
        for (Shopping.Line line : list.lines) {
            for (ItemStack stack : line.ingredient.getItems()) {
                brought.add(stack.getItem());
                fetch(stack.getItem(), line.need - metabolism.stock.count(line.ingredient));
            }
        }
        list.keep.forEach((item, wanted) -> {
            if (item != made && !brought.contains(item)) {
                fetch(item, wanted - metabolism.stock.count(item));
            }
        });
    }

    private void fetch(Item item, int most) {
        int n = most <= 0 ? 0 : Math.min(most, nerves.count(item));
        while (n > 0) {
            ItemStack stack = new ItemStack(item, Math.min(n, item.getDefaultMaxStackSize()));
            int fits = metabolism.insert(stack, true);
            int got = nerves.take(stack, fits, null);
            if (got <= 0) {
                return;
            }
            metabolism.insert(stack.copyWithCount(got), false);
            n -= got;
        }
    }

    /** Alles, was für ein Ziel eine Rolle spielen kann, dazu die Organe und was Ausbauten kosten. */
    public Set<Item> things(String target) {
        Set<Item> out = new HashSet<>();
        Content.LIVING.forEach(item -> out.add(item.get()));
        Content.ORGANS.values().forEach(item -> out.add(item.get()));
        ItemStack price = price(target);
        Guide.Goal goal = build(target) ? price.isEmpty() ? null : Guide.Goal.of(price) : Guide.Goal.parse(target);
        Guide guide = Ways.of(level).guide();
        if (goal != null && guide.knows(goal)) {
            out.addAll(guide.shop(goal, 1, ingredient -> 0, juice -> 0, this::organ, stage).keep.keySet());
        }
        return out;
    }

    private void forget() {
        wish = WorkState.Wish.NONE;
        dirty |= metabolism.wish(null, null);
        setChanged();
    }

    private void wish(Player player, String id, int count) {
        Guide.Goal goal = build(id) ? null : Guide.Goal.parse(id);
        if (build(id) ? price(id).isEmpty() : goal == null || !Ways.of(level).guide().knows(goal)) {
            forget();
            return;
        }
        if (!wish.id().equals(id) || wish.count() != count) {
            metabolism.wish(null, null);
            dirty = true;
            wish = new WorkState.Wish(id, Math.clamp(count, 1, 1000), false);
        }
        think();
        // Was man bei sich hat und auf dem Zettel steht, kommt gleich hinein.
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            int n = Math.min(stack.getCount(), metabolism.wanted(stack));
            if (n > 0) {
                stack.shrink(metabolism.insert(stack.copyWithCount(n), false));
            }
        }
        think();
    }

    /** Setzt ein Organ, das auf dem Zettel fehlt, an den besten Platz. Ist das Haus voll, bekommt der Spieler dafür ein doppeltes zurück. */
    private void seat(Player player, Organ organ, @Nullable Organ beside) {
        ItemStack[] now = new ItemStack[WorkMath.CHAMBERS];
        boolean here = false;
        for (int c = 0; c < now.length; c++) {
            now[c] = organ(c);
            here |= OrganItem.organ(now[c]) == organ;
        }
        ItemStack[] next = here && beside != null ? Seating.seat(now, stage, this::hosts, Ways.of(level), organ, beside, ItemStack.EMPTY) : null;
        ItemStack held = ItemStack.EMPTY;
        for (int i = 0; next == null && held.isEmpty() && i < Inventory.INVENTORY_SIZE; i++) {
            if (OrganItem.organ(player.getInventory().getItem(i)) == organ) {
                held = player.getInventory().getItem(i);
                next = Seating.seat(now, stage, this::hosts, Ways.of(level), organ, beside, held.copyWithCount(1));
            }
        }
        ItemStack fresh = Content.ORGANS.get(organ).toStack();
        if (next == null && nerves != null && nerves.count(fresh.getItem()) > 0) {
            next = Seating.seat(now, stage, this::hosts, Ways.of(level), organ, beside, fresh);
            if (next != null && nerves.take(fresh, 1, player) == 0) {
                return;
            }
        }
        if (next == null) {
            player.displayClientMessage(Component.translatable("gui.lebendeswerk.seat.no").withStyle(ChatFormatting.RED), false);
            return;
        }
        held.shrink(1);
        ItemStack out = Seating.leftover(now, next).copy();
        for (int c = 0; c < now.length; c++) {
            if (now[c] != next[c]) {
                organs.setStackInSlot(c, next[c]);
            }
        }
        level.playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.9f);
        if (!out.isEmpty()) {
            player.getInventory().placeItemBackInInventory(out);
        }
    }

    private void eat() {
        if (!WorkConfig.EATS.get()) {
            return;
        }
        boolean bite = false;
        Body body = body();
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, body.mouth())) {
            int n = entity.isAlive() ? metabolism.insert(entity.getItem(), false) : 0;
            if (n > 0) {
                ItemStack rest = entity.getItem().copy();
                rest.shrink(n);
                entity.setItem(rest);
                if (rest.isEmpty()) {
                    entity.discard();
                }
                bite = true;
            }
        }
        for (BlockPos pos : body.front()) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            IItemHandler chest = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, body.facing().getOpposite());
            for (int i = 0; chest != null && i < chest.getSlots(); i++) {
                ItemStack offer = chest.getStackInSlot(i);
                int n = metabolism.insert(offer, true);
                if (n > 0) {
                    ItemStack got = chest.extractItem(i, Math.min(n, offer.getMaxStackSize()), false);
                    bite |= !got.isEmpty();
                    int in = metabolism.insert(got, false);
                    if (in < got.getCount()) {
                        // Kommt nur vor, wenn die Kiste etwas anderes herausgibt, als sie zeigt.
                        metabolism.stock.add(got, got.getCount() - in, false);
                    }
                }
            }
        }
        if (bite) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), EVENT_BITE, 0);
            award("eats");
        }
    }

    private void drink() {
        if (!WorkConfig.DRINKS.get()) {
            return;
        }
        for (BlockPos pos : body().front()) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            var fluid = level.getFluidState(pos);
            if (fluid.isSource() && fluid.is(Fluids.WATER)) {
                metabolism.pour(Juices.WATER, 1000, false);
            }
        }
    }

    /** Legt Fertiges in alles, was an der Rückwand steht. */
    private void give() {
        if (metabolism.stock.entries.isEmpty()) {
            return;
        }
        Body body = body();
        for (BlockPos pos : body.rear()) {
            if (!level.isLoaded(pos) || Creatures.at(level, pos) != null) {
                continue;
            }
            IItemHandler chest = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, body.facing().getOpposite());
            if (chest == null) {
                continue;
            }
            for (Stock.Entry entry : List.copyOf(metabolism.stock.entries)) {
                int spare = metabolism.spare(entry);
                while (spare > 0) {
                    ItemStack offer = entry.item.copyWithCount(Math.min(spare, entry.item.getMaxStackSize()));
                    int moved = offer.getCount() - ItemHandlerHelper.insertItemStacked(chest, offer.copy(), false).getCount();
                    if (moved == 0) {
                        break;
                    }
                    metabolism.stock.give(entry, moved);
                    spare -= moved;
                }
            }
        }
    }

    private void done(Way way) {
        String name = way.id().contains("lebendeswerk:") ? way.id().substring(way.id().lastIndexOf('/') + 1)
                : way.id().endsWith("/alone") ? "digest" : way.id().endsWith("/washed") ? "washed" : way.id().endsWith("/acid") ? "acid_ore" : way.id().endsWith("/chlorine") ? "pure_ore" : way.program().equals(Ways.CRYSTAL) ? "crystal"
                : way.program().equals(Ways.INGOTS) ? "ingot" : null;
        if (name != null && awarded.add(name)) {
            award(name);
        }
    }

    /** Vergibt einen Fortschritt an den Besitzer und alle in der Nähe. */
    private void award(String name) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        AdvancementHolder advancement = server.getServer().getAdvancements().get(Lebendeswerk.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : server.getServer().getPlayerList().getPlayers()) {
            if (player.getUUID().equals(owner) || player.level() == level && player.blockPosition().closerThan(worldPosition, 48)) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == EVENT_BITE) {
            if (level.isClientSide) {
                bitAt = level.getGameTime();
                Vec3 at = body().mouthCenter();
                level.playLocalSound(at.x, at.y, at.z, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.4f, 0.6f, false);
            }
            return true;
        }
        return super.triggerEvent(id, value);
    }

    // ---------------------------------------------------------------- Bedienen

    public void open(Player player, int chamber) {
        if (!level.isClientSide) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new WorkMenu(id, inventory, this, chamber), Component.translatable("block.lebendeswerk.house")), buf -> {
                buf.writeBlockPos(worldPosition);
                buf.writeVarInt(Math.max(-1, chamber) + 1);
            });
        }
    }

    public void pet(Player player) {
        Vec3 at = body().mouthCenter();
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, at.x, at.y + 0.6, at.z, 5, 0.4, 0.3, 0.4, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.CAT_PURREOW, SoundSource.BLOCKS, 0.9f, 0.5f);
            award("pet");
        }
        player.swing(InteractionHand.MAIN_HAND);
    }

    public ItemInteractionResult useItem(ItemStack stack, Player player, InteractionHand hand, int chamber) {
        if (stack.getItem() instanceof OrganItem) {
            if (!hosts(chamber)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                ItemStack old = organs.getStackInSlot(chamber).copy();
                organs.setStackInSlot(chamber, stack.copyWithCount(1));
                stack.consume(1, player);
                if (!old.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(old);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getCapability(Capabilities.FluidHandler.ITEM) != null && FluidUtil.interactWithFluidHandler(player, hand, fluids())) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Was der nächste Ausbau kostet. {@code level} ist die jetzige Stufe des Organs. */
    public static ItemStack upgradePrice(int level) {
        return new ItemStack(Content.LIVING.get(level - 1).get(), WorkMath.upgradeCost(level));
    }

    public static ItemStack growPrice(int stage) {
        return new ItemStack(Content.LIVING.get(Math.min(stage, Content.LIVING.size()) - 1).get(), WorkMath.growCost(stage));
    }

    /** Zahlt aus dem Inventar und danach aus dem Vorrat des Werks. */
    private boolean pay(Player player, ItemStack price) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        Item item = price.getItem();
        int left = price.getCount();
        int missing = left - player.getInventory().countItem(item) - metabolism.stock.count(item);
        if (missing > 0) {
            // Der Rest kommt aus dem ME-Lager. Reicht es auch dort nicht, bekommt der Spieler, was schon herausgenommen war.
            int got = nerves == null || nerves.count(item) < missing ? 0 : nerves.take(new ItemStack(item), missing, null);
            if (got < missing) {
                if (got > 0) {
                    player.getInventory().placeItemBackInInventory(new ItemStack(item, got));
                }
                return false;
            }
            left -= got;
        }
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) {
                int n = Math.min(left, stack.getCount());
                stack.shrink(n);
                left -= n;
            }
        }
        for (Stock.Entry entry : List.copyOf(metabolism.stock.entries)) {
            if (left > 0 && entry.item.is(item)) {
                int n = Math.min(left, entry.count);
                metabolism.stock.give(entry, n);
                left -= n;
            }
        }
        return true;
    }

    public void act(Player player, WorkMenu menu, WorkAction action) {
        switch (action.op()) {
            case TOGGLE -> {
                Organ organ = OrganItem.organ(organ(action.index()));
                if (organ != null && Ways.of(level).program(organ, action.program()) != null) {
                    toggle(action.index(), action.program());
                }
            }
            case UPGRADE -> {
                ItemStack stack = organ(action.index());
                int now = OrganItem.level(stack);
                if (!stack.isEmpty() && now < WorkMath.MAX_LEVEL && pay(player, upgradePrice(now))) {
                    ItemStack changed = stack.copy();
                    changed.set(Content.LEVEL.get(), now + 1);
                    organs.setStackInSlot(action.index(), changed);
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.7f + now * 0.15f);
                    award("organ_" + (now + 1));
                }
            }
            case GROW -> grow(player);
            case WING -> addWing(player);
            case LOOK -> menu.look(action.program());
            case WISH -> wish(player, action.program(), action.index());
            case SEAT -> {
                String[] who = action.program().split("/");
                Organ organ = Organ.byId(who[0]);
                if (organ != null) {
                    seat(player, organ, who.length > 1 ? Organ.byId(who[1]) : null);
                }
            }
            case JOBS -> {
                jobs = jobs.next();
                dirty = true;
                sync = true;
                setChanged();
            }
            case STORE -> openStore(player);
            case GROWTH -> {
                int branches = Growth.Branch.values().length;
                if (action.index() == 2 * branches) {
                    metabolism.growth.nextLimit();
                } else if (action.index() >= 0 && action.index() < 2 * branches) {
                    metabolism.growth.spend(Growth.Branch.values()[action.index() % branches], action.index() < branches);
                }
                setChanged();
            }
            case STYLE -> restyle(player, Style.of(action.program()));
            case ROOM -> furnish(player, action.index(), RoomKind.Use.of(action.program()));
            case TAKE -> {
                Stock.Entry entry = metabolism.stock.find(action.stack());
                if (entry != null) {
                    // Ein Klick gibt einen Stapel, mit Umschalt alles, was ins Inventar passt.
                    int max = entry.item.getMaxStackSize();
                    for (int i = 0; i < (action.index() == 1 ? 36 : 1) && entry.count > 0; i++) {
                        ItemStack out = entry.item.copyWithCount(Math.min(max, entry.count));
                        int before = out.getCount();
                        player.getInventory().add(out);
                        int moved = before - out.getCount();
                        if (moved == 0) {
                            break;
                        }
                        metabolism.stock.give(entry, moved);
                    }
                }
            }
            case PUT -> {
                ItemStack carried = menu.getCarried();
                int n = metabolism.insert(carried, false);
                if (n > 0) {
                    carried.shrink(n);
                } else if (!carried.isEmpty()) {
                    player.displayClientMessage(Component.translatable("gui.lebendeswerk.not_edible").withStyle(ChatFormatting.RED), true);
                }
            }
        }
    }

    private void toggle(int chamber, String program) {
        ItemStack changed = organ(chamber).copy();
        OrganItem.toggle(changed, program);
        organs.setStackInSlot(chamber, changed);
    }

    /** Wer im Haus ist, dem lädt es den Anzug und alles in den Händen auf. */
    public void nurse() {
        for (Player player : level.getEntitiesOfClass(Player.class, body().bounds())) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                Living.bond(player.getItemBySlot(slot), metabolism.growth.spent(Growth.Branch.SUIT));
                IEnergyStorage battery = player.getItemBySlot(slot).getCapability(Capabilities.EnergyStorage.ITEM);
                // Ein Rest bleibt für die Organe.
                long spare = metabolism.energy - NURSE_KEEPS;
                if (battery != null && spare > 0) {
                    int got = battery.receiveEnergy((int) Math.min(spare, NURSE_RATE), false);
                    if (got > 0) {
                        metabolism.energy -= got;
                        setChanged();
                    }
                }
            }
        }
    }

    private ItemStack organ(int chamber) {
        return WorkMath.open(stage, chamber) ? organs.getStackInSlot(chamber) : ItemStack.EMPTY;
    }

    /** Ein neuer Stil kostet nichts, nur sein Dach muss Platz haben. */
    public void restyle(Player player, Style next) {
        if (next == style) {
            return;
        }
        Body body = new Body(worldPosition, body().facing(), Plan.of(stage, next, rooms, wing, hall));
        BlockPos wall = blocked(level, body, this);
        if (wall != null) {
            player.displayClientMessage(needsRoom(level, body, wall), true);
            return;
        }
        style = next;
        rebuild();
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1, 0.8f);
        award("style");
    }

    /** Richtet einen Raum ein oder macht wieder Platz für ein Organ. Ein Organ, das noch dort hängt, bekommt der Spieler zurück. */
    public void furnish(Player player, int chamber, RoomKind.Use next) {
        if (!WorkMath.open(stage, chamber) || next.equals(room(chamber))) {
            return;
        }
        Map<Integer, RoomKind.Use> changed = new TreeMap<>(rooms);
        if (next.kind() == RoomKind.ORGAN) {
            changed.remove(chamber);
        } else {
            changed.put(chamber, next);
        }
        Body body = new Body(worldPosition, body().facing(), Plan.of(stage, style, changed, wing, hall));
        for (Map.Entry<Plan.Spot, Plan.Piece> entry : body.plan().pieces.entrySet()) {
            BlockPos pos = body.at(entry.getKey());
            if (entry.getValue().chamber() == chamber && !free(level, pos, this)) {
                player.displayClientMessage(Component.translatable("gui.lebendeswerk.room_blocked", level.getBlockState(pos).getBlock().getName(), pos.toShortString()).withStyle(ChatFormatting.RED), true);
                return;
            }
        }
        ItemStack organ = organs.getStackInSlot(chamber).copy();
        if (!organ.isEmpty()) {
            organs.setStackInSlot(chamber, ItemStack.EMPTY);
            player.getInventory().placeItemBackInInventory(organ);
        }
        rooms.clear();
        rooms.putAll(changed);
        rebuild();
        level.playSound(null, player.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        if (next.kind().furnished()) {
            award("home");
        }
    }

    private void rebuild() {
        plan = null;
        apply();
        sync = true;
        setChanged();
    }

    private void grow(Player player) {
        if (stage >= WorkMath.MAX_STAGE) {
            return;
        }
        Body next = new Body(worldPosition, body().facing(), Plan.of(stage + 1, style, rooms, wing, true));
        BlockPos wall = blocked(level, next, this);
        if (wall != null) {
            player.displayClientMessage(needsRoom(level, next, wall), true);
        } else if (pay(player, growPrice(stage))) {
            resize(stage + 1);
            Vec3 at = next.mouthCenter();
            level.playSound(null, at.x, at.y, at.z, SoundEvents.RAVAGER_ROAR, SoundSource.BLOCKS, 0.7f, 1.5f - stage * 0.2f);
            award("stage_" + stage);
        }
    }

    /** Ein AE2-Raum aus 0.8, dem die neuen Nischen fehlen. */
    public boolean lacksNiches() {
        return body().plan().wing && stage >= Plan.NICHE_STAGE && !hall;
    }

    /** Baut den AE2-Raum an. Von da an wächst er mit dem Haus mit. Fehlen einem älteren Raum nur Nischen, kosten die nichts. */
    private void addWing(Player player) {
        boolean free = lacksNiches();
        if (body().plan().wing && !free || stage < Plan.FIRST_WING) {
            return;
        }
        Body next = new Body(worldPosition, body().facing(), Plan.of(stage, style, rooms, true, true));
        BlockPos wall = blocked(level, next, this);
        if (wall != null) {
            player.displayClientMessage(needsRoom(level, next, wall), true);
        } else if (free || pay(player, wingPrice())) {
            wing = true;
            resize(stage);
            level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.BLOCKS, 0.7f, 1.3f);
            award("wing");
        }
    }

    public static ItemStack wingPrice() {
        return new ItemStack(Content.LIVING.getFirst().get(), WorkMath.WING_COST);
    }

    private void resize(int stage) {
        this.stage = stage;
        wing |= stage >= Plan.WING;
        hall = true;
        plan = null;
        dirty = true;
        apply();
        sync = true;
        setChanged();
    }

    /** Nur für Tests und Bilder: setzt die Größe ohne Kosten. */
    public void cheat(int stage, long energy, boolean wing) {
        this.wing = wing;
        cheat(stage, energy);
    }

    public void cheat(int stage, long energy) {
        metabolism.energy = energy;
        resize(stage);
    }

    // ---------------------------------------------------------------- Lager

    /** Mehr Regale füllt das Haus nicht, sonst wird es für die Leitung zu viel. */
    private static final int SHELVES = 240;

    @Nullable
    public Nerves nerves() {
        return nerves;
    }

    /** Ob das Haus an einem ME-Netz hängt. Gilt auf beiden Seiten. */
    public boolean linked() {
        return linked;
    }

    public Good good(int rack) {
        return rack < goods.size() ? goods.get(rack) : Good.NONE;
    }

    /** Ein Happen vom Überfluss. Man hört ihn, wenn man in der Nähe ist. */
    private void bite() {
        setChanged();
        int now = metabolism.growth.level();
        if (now > grown) {
            level.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 0.7f);
            award("feast");
        } else if (level.random.nextInt(8) == 0) {
            level.playSound(null, worldPosition, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.4f, 0.6f);
        }
        grown = now;
    }

    /** Räumt die Regale ein. Was schon irgendwo steht, bleibt an seinem Platz, damit man nicht danebengreift. */
    private void stockShelves() {
        boolean now = nerves != null && nerves.linked();
        int size = Math.min(SHELVES, body().plan().racks.size());
        List<Good> wanted = size == 0 ? List.of() : now ? nerves.goods(size) : metabolism.stock.entries.stream()
                .sorted(java.util.Comparator.comparingInt((Stock.Entry e) -> -e.count)).limit(size).map(e -> new Good(e.item, e.count)).toList();
        Good[] shelves = new Good[size];
        List<Good> fresh = new ArrayList<>();
        for (Good good : wanted) {
            int at = 0;
            while (at < Math.min(size, goods.size()) && !ItemStack.isSameItemSameComponents(goods.get(at).item(), good.item())) {
                at++;
            }
            if (at < Math.min(size, goods.size())) {
                shelves[at] = good;
            } else {
                fresh.add(good);
            }
        }
        boolean changed = now != linked || size != goods.size();
        int next = 0;
        for (int i = 0; i < size; i++) {
            if (shelves[i] == null) {
                shelves[i] = next < fresh.size() ? fresh.get(next++) : Good.NONE;
            }
            changed |= i >= goods.size() || !shelves[i].looksLike(goods.get(i));
        }
        if (changed) {
            linked = now;
            goods = List.of(shelves);
            sync = true;
        }
    }

    /** Das Lager vom ME-Netz, ohne Netz das Menü vom Haus. */
    void openStore(Player player) {
        if (nerves == null || !nerves.open(player)) {
            open(player, Body.NONE);
        }
    }

    /** Holt einen Stapel von dem, was im Regal steht. */
    void fetch(Player player, BlockPos pos) {
        Integer rack = body().plan().racks.get(body().spot(pos));
        ItemStack item = rack == null ? ItemStack.EMPTY : good(rack).item();
        if (item.isEmpty()) {
            openStore(player);
            return;
        }
        int count = item.getMaxStackSize();
        if (nerves != null && nerves.linked()) {
            count = nerves.take(item, count, player);
        } else {
            Stock.Entry entry = metabolism.stock.find(item);
            count = entry == null ? 0 : Math.min(count, entry.count);
            if (count > 0) {
                metabolism.stock.give(entry, count);
            }
        }
        if (count > 0) {
            player.getInventory().placeItemBackInInventory(item.copyWithCount(count));
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4f, 1.2f);
            stockShelves();
        }
    }

    /** Legt ab, was in der Hand ist. */
    void stow(Player player, ItemStack stack) {
        int in = nerves != null && nerves.linked() ? nerves.put(stack, player) : metabolism.insert(stack, false);
        if (in > 0) {
            stack.shrink(in);
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8f, 1);
            stockShelves();
        } else {
            player.displayClientMessage(Component.translatable(linked ? "gui.lebendeswerk.store_full" : "gui.lebendeswerk.not_edible").withStyle(ChatFormatting.RED), true);
        }
    }

    public WorkState report(int containerId) {
        return report(containerId, Set.of());
    }

    /** {@code watched} sind die Dinge, von denen das Menü wissen will, wie viele im ME-Lager liegen. */
    public WorkState report(int containerId, Set<Item> watched) {
        Map<Item, Integer> net = new HashMap<>();
        if (nerves != null && nerves.linked()) {
            for (Item item : watched) {
                int n = nerves.count(item);
                if (n > 0) {
                    net.put(item, n);
                }
            }
        }
        List<WorkState.Thing> things = new ArrayList<>();
        for (Stock.Entry entry : metabolism.stock.entries) {
            things.add(new WorkState.Thing(entry.item.copy(), entry.count, metabolism.spare(entry)));
        }
        List<WorkState.Report> reports = new ArrayList<>();
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            Metabolism.Cell cell = metabolism.cell(c);
            if (cell != null) {
                Metabolism.Status status = cell.busy > 0 && cell.status == Metabolism.Status.IDLE ? Metabolism.Status.WORKING : cell.status;
                reports.add(new WorkState.Report(c, status, Optional.ofNullable(status == Metabolism.Status.WORKING ? null : cell.missing), cell.missingKey));
            }
        }
        // Kopie, weil das Paket erst später in einem anderen Faden verschickt wird.
        return new WorkState(containerId, metabolism.energy, metabolism.energyCap(), metabolism.usage, metabolism.itemCap(), metabolism.juiceCap(), things, new LinkedHashMap<>(metabolism.juices), reports,
                jobs.ordinal(), nerves == null ? -1 : nerves.linked() ? metabolism.orders.pending() : -2, metabolism.growth.view(), wish, net, nerves != null && nerves.crafts());
    }

    // ---------------------------------------------------------------- Rohre und Kabel

    private final IItemHandler automation = new IItemHandler() {
        @Nullable
        private Stock.Entry entry(int slot) {
            List<Stock.Entry> list = metabolism.stock.entries;
            return slot >= 0 && slot < list.size() ? list.get(slot) : null;
        }

        @Override
        public int getSlots() {
            return WorkMath.KINDS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            Stock.Entry entry = entry(slot);
            int spare = entry == null ? 0 : metabolism.spare(entry);
            return spare == 0 ? ItemStack.EMPTY : entry.item.copyWithCount(spare);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int n = metabolism.insert(stack, simulate);
            if (n == 0) {
                return stack;
            }
            setChanged();
            return stack.copyWithCount(stack.getCount() - n);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            Stock.Entry entry = entry(slot);
            int n = entry == null || fetching ? 0 : Math.min(Math.min(amount, metabolism.spare(entry)), entry.item.getMaxStackSize());
            if (n <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = entry.item.copyWithCount(n);
            if (!simulate) {
                metabolism.stock.give(entry, n);
                setChanged();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return metabolism.itemCap();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return metabolism.accepts(stack);
        }
    };

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            int water = metabolism.juice(Juices.WATER);
            return water == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, water);
        }

        @Override
        public int getTankCapacity(int tank) {
            return metabolism.juiceCap();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.is(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack stack, FluidAction action) {
            return stack.is(Fluids.WATER) ? metabolism.pour(Juices.WATER, stack.getAmount(), action.simulate()) : 0;
        }

        @Override
        public FluidStack drain(FluidStack stack, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int amount, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    private final IEnergyStorage power = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int n = (int) Math.max(0, Math.min(amount, metabolism.energyCap() - metabolism.energy));
            if (!simulate && n > 0) {
                metabolism.energy += n;
                metabolism.stock.version++;
                setChanged();
            }
            return n;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, metabolism.energy);
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, metabolism.energyCap());
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    public IItemHandler automation() {
        return automation;
    }

    public IFluidHandler fluids() {
        return fluids;
    }

    public IEnergyStorage power() {
        return power;
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        shape(tag, registries);
        tag.putInt("built", built);
        tag.putBoolean("built_wing", builtWing);
        tag.putBoolean("built_hall", builtHall);
        tag.putLong("energy", metabolism.energy);
        tag.putString("wish", wish.id());
        tag.putInt("wish_count", wish.count());
        tag.putBoolean("wish_done", wish.done());
        CompoundTag juices = new CompoundTag();
        metabolism.juices.forEach(juices::putInt);
        tag.put("juices", juices);
        Stock.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), metabolism.stock.entries)
                .resultOrPartial(Lebendeswerk.LOG::error).ifPresent(t -> tag.put("stock", t));
        tag.put("orders", metabolism.orders.save());
        tag.put("nerves", nerveData);
        CompoundTag eaten = new CompoundTag();
        metabolism.growth.eaten.forEach(eaten::putLong);
        tag.put("eaten", eaten);
        tag.putIntArray("growth", metabolism.growth.saved());
        Stock.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), metabolism.orders.out.entries)
                .resultOrPartial(Lebendeswerk.LOG::error).ifPresent(t -> tag.put("ordered", t));
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }

    private void shape(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("stage", stage);
        tag.putBoolean("wing", wing);
        tag.putBoolean("hall", hall);
        tag.putString("style", style.id());
        tag.putInt("jobs", jobs.ordinal());
        CompoundTag list = new CompoundTag();
        rooms.forEach((chamber, use) -> list.putString(chamber.toString(), use.toString()));
        tag.put("rooms", list);
        tag.put("organs", organs.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int oldStage = stage;
        stage = Math.clamp(tag.getInt("stage"), 1, WorkMath.MAX_STAGE);
        boolean oldWing = wing;
        wing = stage >= Plan.WING || tag.getBoolean("wing");
        boolean oldHall = hall;
        // Ein fertiges Haus aus 0.8 bleibt, wie es ist. Eines, das erst noch gebaut wird, bekommt gleich alle Nischen.
        hall = tag.getBoolean("hall") || !tag.contains("active") && tag.getInt("built") != stage;
        Style oldStyle = style;
        style = Style.of(tag.getString("style"));
        jobs = tag.contains("jobs") ? Orders.Mode.values()[Math.clamp(tag.getInt("jobs"), 0, 2)] : Orders.Mode.MAIN;
        rooms.clear();
        CompoundTag list = tag.getCompound("rooms");
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            RoomKind.Use use = RoomKind.Use.of(list.getString(Integer.toString(c)));
            if (use.kind() != RoomKind.ORGAN) {
                rooms.put(c, use);
            }
        }
        plan = null;
        organs.deserializeNBT(registries, tag.getCompound("organs"));
        dirty = true;
        if (tag.contains("active")) {
            // Vom Server an den Client
            active = tag.getLong("active");
            linked = tag.getBoolean("linked");
            goods = tag.contains("goods") ? Good.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.get("goods")).resultOrPartial(Lebendeswerk.LOG::error).orElse(List.of()) : List.of();
            if (level != null && placed != null && (stage != oldStage || style != oldStyle || wing != oldWing || hall != oldHall)) {
                grownAt = level.getGameTime();
            }
            return;
        }
        built = tag.getInt("built");
        builtWing = built >= Plan.WING || tag.getBoolean("built_wing");
        builtHall = tag.getBoolean("built_hall");
        metabolism.energy = tag.getLong("energy");
        wish = new WorkState.Wish(tag.getString("wish"), tag.getInt("wish_count"), tag.getBoolean("wish_done"));
        metabolism.juices.clear();
        CompoundTag juices = tag.getCompound("juices");
        juices.getAllKeys().forEach(key -> metabolism.juices.put(key, juices.getInt(key)));
        metabolism.stock.entries.clear();
        Tag stock = tag.get("stock");
        if (stock != null) {
            Stock.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), stock).resultOrPartial(Lebendeswerk.LOG::error).ifPresent(metabolism.stock.entries::addAll);
        }
        nerveData = tag.getCompound("nerves");
        CompoundTag eaten = tag.getCompound("eaten");
        Map<String, Long> sorts = new java.util.HashMap<>();
        eaten.getAllKeys().forEach(key -> sorts.put(key, eaten.getLong(key)));
        metabolism.growth.load(sorts, tag.getIntArray("growth"));
        grown = metabolism.growth.level();
        metabolism.orders.load(tag.getList("orders", Tag.TAG_COMPOUND));
        metabolism.orders.out.entries.clear();
        if (tag.contains("ordered")) {
            Stock.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.get("ordered")).resultOrPartial(Lebendeswerk.LOG::error)
                    .ifPresent(metabolism.orders.out.entries::addAll);
        }
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        shape(tag, registries);
        tag.putLong("active", active);
        tag.putBoolean("linked", linked);
        if (!goods.isEmpty()) {
            Good.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), goods).resultOrPartial(Lebendeswerk.LOG::error).ifPresent(t -> tag.put("goods", t));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
