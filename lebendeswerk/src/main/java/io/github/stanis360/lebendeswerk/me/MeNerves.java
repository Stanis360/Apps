package io.github.stanis360.lebendeswerk.me;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridConnection;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.implementations.parts.ICablePart;
import appeng.api.networking.energy.IAEPowerStorage;
import appeng.api.parts.IPart;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.parts.storagebus.StorageBusPart;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.block.Good;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.block.Nerves;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.logic.Plan;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import io.github.stanis360.lebendeswerk.work.Metabolism;
import io.github.stanis360.lebendeswerk.work.Recipe;
import io.github.stanis360.lebendeswerk.work.Stock;
import io.github.stanis360.lebendeswerk.work.Way;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Das ME-Netz in den Wänden. Ein Knoten in der Mitte bietet dem Netz an, was die Organe herstellen können. An ihm hängt für jedes Regalfeld im Rechenzentrum, für jede
 * Maschine an einer Wand daneben und für jedes Kabel außen am Haus ein eigener Knoten. Findet sich im Netz ein Controller, bekommt jeder davon eine eigene dichte Leitung dorthin, also 32 Kanäle.
 *
 * <p>Alle Verbindungen baut diese Klasse selbst. Würden die Wände sich den Maschinen als Nachbar anbieten, bauten beide Seiten dieselbe Verbindung
 * und AE2 bräche mit einem Fehler ab.
 */
public final class MeNerves implements Nerves {
    private static final int LOOK_AGAIN = 100;
    /** Eine frisch gesetzte Maschine hat erst im nächsten Tick einen Knoten, ein großes Bauwerk braucht etwas länger. */
    private static final int SOON = 12;
    private static final int NEAR = 16;
    /** So hoch, dass das Netz zuerst aus den anderen Lagern nimmt. */
    private static final int PRIORITY = 1_000_000;
    private static final IGridNodeListener<NestBlockEntity> LISTENER = (nest, node) -> {};

    private final NestBlockEntity nest;
    private final List<IManagedGridNode> bays = new ArrayList<>();
    /** Ein Knoten für jedes Kabel, das außen an einer Wand liegt, und für jede Maschine an einer Wand im AE2-Raum. So bekommt auch dort jedes seine eigene Leitung. */
    private final Map<BlockPos, IManagedGridNode> ports = new HashMap<>();
    private final List<IGridConnection> lines = new ArrayList<>();
    private final List<BlockPos> outside = new ArrayList<>();
    /** Freie Plätze an den Wänden im AE2-Raum, die kein Fach sind. */
    private final List<BlockPos> inside = new ArrayList<>();
    @Nullable
    private IManagedGridNode hub;
    @Nullable
    private Body wired;
    /** Zu welchen Fächern die Knoten in {@link #bays} gehören. */
    private List<List<Plan.Spot>> shelves = List.of();
    private int soon;
    private final Jobs jobs = new Jobs();
    private final HouseStorage own;
    final HouseTerminal terminal;

    public MeNerves(NestBlockEntity nest) {
        this.nest = nest;
        own = new HouseStorage(nest);
        terminal = new HouseTerminal(nest, this);
    }

    @Override
    public void touch() {
        soon = SOON;
    }

    @Override
    public void tick() {
        Body body = nest.body();
        if (hub != null && !body.plan().bays.equals(shelves)) {
            close();
        }
        if (hub == null) {
            open(body);
            soon = SOON;
        }
        if (!body.equals(wired)) {
            wired = body;
            outside.clear();
            inside.clear();
            walls(body);
        }
        if (soon > 0 && (--soon == SOON - 2 || soon == 0) || (nest.getLevel().getGameTime() + nest.getBlockPos().hashCode()) % LOOK_AGAIN == 0) {
            connect(body);
        }
        jobs.tick();
    }

    @Override
    public boolean linked() {
        return hub != null && hub.isPowered() && hub.getNode().getGrid().size() > bays.size() + ports.size() + 1;
    }

    /** Einmal beim Start der Mod. */
    public static void register() {
        Source.create = MeNerves::new;
        HouseTerminal.register();
    }

    @Nullable
    IGridNode node() {
        return hub == null ? null : hub.getNode();
    }

    @Nullable
    MEStorage storage() {
        return linked() ? hub.getGrid().getStorageService().getInventory() : null;
    }

    @Override
    public boolean open(Player player) {
        return linked() && terminal.open(player);
    }

    @Override
    public List<Good> goods(int most) {
        if (!linked()) {
            return List.of();
        }
        // Ein großes Lager hat tausende Sorten, darum bleibt beim Durchgehen nur eine kleine Auswahl übrig.
        PriorityQueue<Object2LongMap.Entry<AEKey>> best = new PriorityQueue<>(Comparator.comparingLong(Object2LongMap.Entry::getLongValue));
        for (Object2LongMap.Entry<AEKey> entry : hub.getGrid().getStorageService().getCachedInventory()) {
            if (entry.getKey() instanceof AEItemKey && entry.getLongValue() > 0 && (best.size() < most || entry.getLongValue() > best.peek().getLongValue())) {
                best.add(entry);
                if (best.size() > most) {
                    best.poll();
                }
            }
        }
        List<Good> out = new ArrayList<>();
        while (!best.isEmpty()) {
            Object2LongMap.Entry<AEKey> entry = best.poll();
            out.add(new Good(((AEItemKey) entry.getKey()).toStack(), entry.getLongValue()));
        }
        return out.reversed();
    }

    @Override
    public boolean feast(Growth growth) {
        if (growth.limit() == 0 || !linked()) {
            return false;
        }
        AEItemKey best = null;
        double most = 0;
        long bite = 0;
        for (Object2LongMap.Entry<AEKey> entry : hub.getGrid().getStorageService().getCachedInventory()) {
            // AEItemKey.hasComponents antwortet in AE2 19.2 verkehrt herum, darum zählt hier der Gegenstand selbst. Besonderes wie Verzaubertes oder volle Rucksäcke rührt das Haus nie an.
            if (entry.getLongValue() > growth.limit() && entry.getKey() instanceof AEItemKey key && key.getReadOnlyStack().isComponentsPatchEmpty()
                    && key.getReadOnlyStack().getMaxStackSize() > 1) {
                // Der eigene Vorrat ist kein Überfluss.
                long there = entry.getLongValue() - own.shown(key);
                double gain = there > growth.limit() ? growth.gain(key.getId().toString(), there) : 0;
                if (gain > most) {
                    best = key;
                    most = gain;
                    bite = growth.bite(there);
                }
            }
        }
        long eaten = best == null ? 0 : fetch(best, bite);
        if (eaten > 0) {
            growth.eat(best.getId().toString(), eaten);
        }
        return eaten > 0;
    }

    @Override
    public int put(ItemStack stack, Player player) {
        MEStorage storage = storage();
        return storage == null || stack.isEmpty() ? 0 : (int) storage.insert(AEItemKey.of(stack), stack.getCount(), Actionable.MODULATE, IActionSource.ofPlayer(player, terminal));
    }

    @Override
    public int take(ItemStack item, int count, @Nullable Player player) {
        MEStorage storage = storage();
        if (storage == null || item.isEmpty() || count <= 0) {
            return 0;
        }
        return (int) (player == null ? fetch(AEItemKey.of(item), count) : storage.extract(AEItemKey.of(item), count, Actionable.MODULATE, IActionSource.ofPlayer(player, terminal)));
    }

    /** Das Haus holt für sich selbst, also nur aus den anderen Lagern. */
    private long fetch(AEItemKey key, long count) {
        nest.fetching = true;
        try {
            return hub.getGrid().getStorageService().getInventory().extract(key, count, Actionable.MODULATE, IActionSource.empty());
        } finally {
            nest.fetching = false;
        }
    }

    @Override
    public boolean crafts() {
        return linked() && !hub.getGrid().getCraftingService().getCpus().isEmpty();
    }

    @Override
    public int count(Item item) {
        if (!linked()) {
            return 0;
        }
        AEItemKey key = AEItemKey.of(item);
        return (int) Math.clamp(hub.getGrid().getStorageService().getCachedInventory().get(key) - own.shown(key), 0, Integer.MAX_VALUE / 4);
    }

    private void open(Body body) {
        hub = node(true);
        shelves = body.plan().bays;
        for (int i = 0; i < body.plan().bays.size(); i++) {
            IManagedGridNode bay = node(false);
            GridHelper.createConnection(hub.getNode(), bay.getNode());
            bays.add(bay);
        }
    }

    private IManagedGridNode node(boolean crafts) {
        IManagedGridNode node = GridHelper.createManagedNode(nest, LISTENER).setInWorldNode(false).setFlags(GridFlags.DENSE_CAPACITY).setVisualRepresentation(Content.NEST.get());
        if (crafts) {
            node.addService(ICraftingProvider.class, jobs);
            node.addService(IStorageProvider.class, mounts -> mounts.mount(own, PRIORITY));
        }
        node.create(nest.getLevel(), nest.getBlockPos());
        return node;
    }

    @Override
    public void close() {
        if (hub == null) {
            return;
        }
        lines.clear();
        bays.forEach(IManagedGridNode::destroy);
        bays.clear();
        ports.values().forEach(IManagedGridNode::destroy);
        ports.clear();
        hub.destroy();
        hub = null;
        jobs.known = -1;
        wired = null;
    }

    /** Alle Plätze, die außen an einer Wand liegen, und im AE2-Raum die neben den Fächern. */
    private void walls(Body body) {
        Plan plan = body.plan();
        Set<Plan.Spot> taken = new HashSet<>();
        plan.bays.forEach(taken::addAll);
        Set<BlockPos> seen = new HashSet<>();
        for (Plan.Spot spot : plan.pieces.keySet()) {
            BlockPos pos = body.at(spot);
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                Plan.Spot there = body.spot(next);
                if (plan.pieces.containsKey(there)) {
                    continue;
                }
                if (!plan.hollow.contains(there)) {
                    if (seen.add(next)) {
                        outside.add(next);
                    }
                } else if (!plan.bays.isEmpty() && side.getAxis().isHorizontal() && there.x() > Plan.WING_LEFT && there.y() <= Plan.WING_HEIGHT && !taken.contains(there) && seen.add(next)) {
                    inside.add(next);
                }
            }
        }
    }

    private void connect(Body body) {
        for (int i = 0; i < bays.size(); i++) {
            List<Plan.Spot> spots = body.plan().bays.get(i);
            // Ein Bauwerk aus vielen Blöcken braucht nur eine Verbindung.
            boolean once = spots.size() > Plan.NICHE * Plan.NICHE;
            for (Plan.Spot spot : spots) {
                join(bays.get(i).getNode(), body.at(spot), once);
            }
        }
        Set<BlockPos> gone = new HashSet<>(ports.keySet());
        for (BlockPos pos : outside) {
            if (exposed(pos) != null) {
                gone.remove(pos);
                port(pos);
            }
        }
        IGridNode controller = controller();
        for (BlockPos pos : inside) {
            IGridNode other = exposed(pos);
            if (other != null && (ports.containsKey(pos) && connected(ports.get(pos).getNode(), other) || lonely(other, pos, controller != null))) {
                gone.remove(pos);
                port(pos);
            }
        }
        gone.forEach(pos -> ports.remove(pos).destroy());
        own.bus = bus(body);
        lines();
    }

    private void port(BlockPos pos) {
        IManagedGridNode port = ports.get(pos);
        if (port == null) {
            port = node(false);
            GridHelper.createConnection(hub.getNode(), port.getNode());
            ports.put(pos, port);
        }
        join(port.getNode(), pos, false);
    }

    /**
     * Ob eine Maschine an der Wand im AE2-Raum zum großen Netz gehört. Ein Nebennetz bleibt für sich. Man erkennt es an Bauteilen wie einem
     * Storage Bus oder an Kabeln mit eigenem Strom. Bloße Kabel ohne beides stören nicht. Ein zweiter Controller bleibt auch draußen, denn zwei legen das ganze Netz lahm.
     */
    private boolean lonely(IGridNode node, BlockPos pos, boolean controller) {
        if (node.getGrid() == hub.getGrid()) {
            return true;
        }
        // Ohne die Nachbarn sähe ein halb geladenes Nebennetz aus wie eine einzelne Maschine.
        if (!nest.getLevel().hasChunksAt(pos.offset(-NEAR, 0, -NEAR), pos.offset(NEAR, 0, NEAR))) {
            return false;
        }
        boolean cable = false;
        boolean power = false;
        for (IGridNode other : node.getGrid().getNodes()) {
            Object owner = other.getOwner();
            if (owner instanceof IPart && !(owner instanceof ICablePart) || controller && owner instanceof ControllerBlockEntity) {
                return false;
            }
            cable |= owner instanceof ICablePart;
            power |= other.getService(IAEPowerStorage.class) != null;
        }
        return !cable || !power;
    }

    /** Ob im Netz ein Storage Bus an der Hauswand hängt. */
    private boolean bus(Body body) {
        for (Class<?> type : hub.getGrid().getMachineClasses()) {
            if (StorageBusPart.class.isAssignableFrom(type)) {
                for (Object machine : hub.getGrid().getMachines(type)) {
                    StorageBusPart part = (StorageBusPart) machine;
                    if (part.getSide() != null && part.getBlockEntity().getLevel() == nest.getLevel() && body.plan().pieces.containsKey(body.spot(part.getBlockEntity().getBlockPos().relative(part.getSide())))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private void join(IGridNode node, BlockPos pos, boolean once) {
        IGridNode other = exposed(pos);
        if (other != null && other != node && !(once && other.getGrid() == node.getGrid()) && !connected(node, other)) {
            GridHelper.createConnection(node, other);
        }
    }

    /** Der Knoten der Maschine oder des Kabels an dieser Stelle. */
    @Nullable
    private IGridNode exposed(BlockPos pos) {
        Level level = nest.getLevel();
        if (!level.isLoaded(pos) || !level.getBlockState(pos).hasBlockEntity() || GridHelper.getNodeHost(level, pos) == null) {
            return null;
        }
        for (Direction side : Direction.values()) {
            IGridNode node = GridHelper.getExposedNode(level, pos, side);
            if (node != null) {
                return node;
            }
        }
        return null;
    }

    private static boolean connected(IGridNode a, IGridNode b) {
        for (IGridConnection connection : a.getConnections()) {
            if (connection.getOtherSide(a) == b) {
                return true;
            }
        }
        return false;
    }

    /** Legt die Leitungen zum Controller oder nimmt sie weg, wenn der Weg dorthin unterbrochen ist. */
    private void lines() {
        lines.removeIf(line -> !line.a().getConnections().contains(line));
        IGridNode controller = controller();
        if (controller == null) {
            lines.forEach(IGridConnection::destroy);
            lines.clear();
            return;
        }
        List<IManagedGridNode> ends = new ArrayList<>(bays);
        ends.addAll(ports.values());
        for (IManagedGridNode end : ends) {
            IGridNode node = end.getNode();
            boolean linked = false;
            for (IGridConnection connection : node.getConnections()) {
                linked |= connection.getOtherSide(node).getOwner() instanceof ControllerBlockEntity;
            }
            if (!linked) {
                lines.add(GridHelper.createConnection(node, controller));
            }
        }
    }

    /** Sucht einen Controller, den man auch ohne die eigenen Leitungen erreicht. */
    @Nullable
    private IGridNode controller() {
        Set<IGridNode> seen = new HashSet<>();
        Deque<IGridNode> open = new ArrayDeque<>();
        open.add(hub.getNode());
        seen.add(hub.getNode());
        Set<IGridConnection> own = new HashSet<>(lines);
        while (!open.isEmpty()) {
            IGridNode node = open.poll();
            if (node.getOwner() instanceof ControllerBlockEntity) {
                return node;
            }
            for (IGridConnection connection : node.getConnections()) {
                IGridNode other = connection.getOtherSide(node);
                if (!own.contains(connection) && seen.add(other)) {
                    open.add(other);
                }
            }
        }
        return null;
    }

    /** Was das Haus dem Netz anbietet, und die Aufträge, die zurückkommen. */
    private final class Jobs implements ICraftingProvider {
        /** So viele Zutaten kann ein Rezept zur Auswahl haben, bevor der Rest wegfällt. */
        private static final int CHOICES = 64;
        /** Der Stand von {@link Metabolism#offered}, zu dem die Muster gehören. */
        private int known = -1;
        private final Map<AEItemKey, Recipe> recipes = new LinkedHashMap<>();
        private List<IPatternDetails> patterns = List.of();

        void tick() {
            Metabolism metabolism = nest.metabolism;
            if (known != metabolism.offered) {
                known = metabolism.offered;
                learn(metabolism.offers);
                ICraftingProvider.requestUpdate(hub);
            }
            if (!metabolism.orders.out.entries.isEmpty() && linked()) {
                MEStorage storage = hub.getGrid().getStorageService().getInventory();
                for (Stock.Entry entry : List.copyOf(metabolism.orders.out.entries)) {
                    long moved = storage.insert(AEItemKey.of(entry.item), entry.count, Actionable.MODULATE, IActionSource.empty());
                    if (moved > 0) {
                        metabolism.orders.out.take(entry, (int) moved);
                        nest.setChanged();
                    }
                }
            }
        }

        private void learn(List<Recipe> offers) {
            recipes.clear();
            List<IPatternDetails> found = new ArrayList<>();
            for (Recipe recipe : offers) {
                List<Way.Need> needs = recipe.promise().items();
                List<GenericStack> out = new ArrayList<>();
                for (ItemStack made : recipe.promise().makes()) {
                    out.add(new GenericStack(AEItemKey.of(made), made.getCount()));
                }
                List<GenericStack> plain = new ArrayList<>();
                for (Way.Need need : needs) {
                    ItemStack[] items = need.ingredient().getItems();
                    if (items.length > 0) {
                        plain.add(new GenericStack(AEItemKey.of(items[0]), need.count()));
                    }
                }
                if (plain.size() < needs.size()) {
                    continue;
                }
                // Ein Muster nennt genau einen Gegenstand je Zutat. Darum gibt es für jede Möglichkeit ein eigenes.
                for (int i = 0; i < needs.size(); i++) {
                    ItemStack[] items = needs.get(i).ingredient().getItems();
                    for (int c = i == 0 ? 0 : 1; c < Math.min(CHOICES, items.length); c++) {
                        List<GenericStack> in = new ArrayList<>(plain);
                        in.set(i, new GenericStack(AEItemKey.of(items[c]), plain.get(i).amount()));
                        IPatternDetails pattern = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(in, out), nest.getLevel());
                        if (pattern != null && recipes.putIfAbsent(pattern.getDefinition(), recipe) == null) {
                            found.add(pattern);
                        }
                    }
                }
            }
            patterns = List.copyOf(found);
        }

        @Override
        public List<IPatternDetails> getAvailablePatterns() {
            return patterns;
        }

        @Override
        public boolean pushPattern(IPatternDetails pattern, KeyCounter[] inputs) {
            Recipe recipe = recipes.get(pattern.getDefinition());
            if (recipe == null || isBusy()) {
                return false;
            }
            nest.metabolism.order(recipe);
            nest.setChanged();
            return true;
        }

        @Override
        public boolean isBusy() {
            return nest.metabolism.orders.busy();
        }
    }
}
