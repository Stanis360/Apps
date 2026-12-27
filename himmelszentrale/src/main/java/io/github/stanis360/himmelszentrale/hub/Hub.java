package io.github.stanis360.himmelszentrale.hub;

import io.github.stanis360.himmelszentrale.HubConfig;
import io.github.stanis360.himmelszentrale.ModContent;
import io.github.stanis360.himmelszentrale.logic.Calm;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.logic.Trend;
import io.github.stanis360.himmelszentrale.net.AlertPayload;
import io.github.stanis360.himmelszentrale.net.BoardPayload;
import io.github.stanis360.himmelszentrale.net.OpenPayload;
import io.github.stanis360.himmelszentrale.read.Readers;
import io.github.stanis360.himmelszentrale.screen.ScreenBlockEntity;
import io.github.stanis360.himmelszentrale.world.Milestones;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Kennt alle Anlagen auf dem Server und fragt sie einmal pro Sekunde ab. Bildschirme, Tablets und Meldungen
 * bekommen alle dasselbe Bild von hier.
 */
public final class Hub {
    /** So oft werden die geladenen Chunks nach neuen Anlagen durchsucht. */
    private static final int SCAN_TICKS = 100;
    private static final int SECOND = 20;
    private static final int SCREEN_RANGE = 64;
    /** Punkte in der Stromkurve und wie viele Sekunden einer davon umfasst. */
    public static final int HISTORY = 60;
    public static final int HISTORY_SECONDS = 10;
    private static final int GREETING_SECONDS = 8;
    public static final int MAX_NAME = 32;

    @Nullable
    private static Hub instance;
    @Nullable
    private static Readers readers;

    /** Was nur im Speicher lebt: Verlauf und letzter Bericht. */
    private static final class Station {
        final Known.Entry entry;
        @Nullable
        final GlobalPos pos;
        final Calm calm = new Calm();
        final Map<String, Trend> trends = new HashMap<>();
        List<BlockEntity> helpers = List.of();
        ItemStack icon = ItemStack.EMPTY;
        Component title = Component.empty();
        Group group = Group.WORK;
        State state = State.ASLEEP;
        Component headline = Component.empty();
        List<Component> notes = List.of();
        List<Gauge> gauges = List.of();
        long power;
        boolean loggedError;

        Station(Known.Entry entry, @Nullable GlobalPos pos) {
            this.entry = entry;
            this.pos = pos;
        }
    }

    private final MinecraftServer server;
    private final Known known;
    private final Map<ResourceKey<Level>, Set<Long>> chunks = new HashMap<>();
    private final Map<Integer, Station> stations = new HashMap<>();
    private final Set<ScreenBlockEntity> screens = new HashSet<>();
    private final Terrain terrain;
    private final Set<UUID> watchers = new HashSet<>();
    private final Map<UUID, Integer> greetings = new HashMap<>();
    private final long[] history = new long[HISTORY];
    private int historyLength;
    private long historySum;
    private int historySeconds;
    private BoardPayload board = new BoardPayload(List.of(), 0, new long[0]);
    private boolean alarm;
    private long ticks;

    private Hub(MinecraftServer server) {
        this.server = server;
        known = Known.of(server);
        terrain = new Terrain(server);
    }

    // ---------------------------------------------------------------- Anfang und Ende

    public static void start(MinecraftServer server) {
        if (readers == null) {
            readers = Readers.load();
        }
        // Chunks und Bildschirme melden sich schon, während die Welt noch lädt.
        of(server);
    }

    private static Hub of(MinecraftServer server) {
        if (instance == null || instance.server != server) {
            instance = new Hub(server);
        }
        return instance;
    }

    public static void stop() {
        instance = null;
    }

    @Nullable
    public static Hub get() {
        return instance;
    }

    public static void chunk(ServerLevel level, ChunkPos pos, boolean loaded) {
        MinecraftServer server = level.getServer();
        // Beim allerersten Laden gibt es die Oberwelt noch nicht, dann findet start() den Chunk später.
        if (server.getLevel(Level.OVERWORLD) == null) {
            return;
        }
        Set<Long> all = of(server).chunks.computeIfAbsent(level.dimension(), k -> new HashSet<>());
        if (loaded) {
            all.add(pos.toLong());
        } else {
            all.remove(pos.toLong());
        }
    }

    public static void screen(ScreenBlockEntity screen, boolean there) {
        if (screen.getLevel() instanceof ServerLevel level && level.getServer().getLevel(Level.OVERWORLD) != null) {
            Hub hub = of(level.getServer());
            if (there) {
                hub.screens.add(screen);
            } else {
                hub.screens.remove(screen);
            }
        }
    }

    // ---------------------------------------------------------------- Ablauf

    public void tick() {
        if (readers == null) {
            return;
        }
        if (ticks % SCAN_TICKS == 0) {
            scan(readers);
        }
        if (ticks % SECOND == 0) {
            sample(readers);
            publish();
            terrain.publish(screens);
        }
        terrain.tick();
        ticks++;
    }

    /** Sucht sofort, statt auf den nächsten Durchgang zu warten. Für Tests und nach dem Aufstellen eines Bildschirms. */
    public void refresh() {
        if (readers != null) {
            scan(readers);
            sample(readers);
            publish();
        }
    }

    private void scan(Readers readers) {
        Map<GlobalPos, BlockEntity> found = new HashMap<>();
        Map<GlobalPos, Kind.Helper> helpers = new HashMap<>();
        for (Map.Entry<ResourceKey<Level>, Set<Long>> world : chunks.entrySet()) {
            ServerLevel level = server.getLevel(world.getKey());
            if (level == null) {
                continue;
            }
            for (long packed : world.getValue()) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(ChunkPos.getX(packed), ChunkPos.getZ(packed));
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    Kind.Helper helper = readers.helper(entity.getType());
                    if (helper != null || readers.kind(entity.getType()) != null) {
                        GlobalPos pos = GlobalPos.of(level.dimension(), entity.getBlockPos());
                        found.put(pos, entity);
                        if (helper != null) {
                            helpers.put(pos, helper);
                        }
                    }
                }
            }
        }
        found.forEach((pos, entity) -> {
            Kind<?> kind = readers.kind(entity.getType());
            if (kind != null) {
                Known.Entry entry = known.placed.get(pos);
                if (kind.swarm() > 0 && (entry == null || !entry.kind.equals(kind.id())) && joinsSwarm(kind, pos, found)) {
                    helpers.put(pos, new Kind.Helper(kind.id(), kind.id(), kind.swarm()));
                    return;
                }
                if (entry == null || !entry.kind.equals(kind.id())) {
                    known.placed.put(pos, known.create(kind.id()));
                }
            }
        });
        // Abgebaut ist nur, was fehlt, obwohl sein Chunk geladen ist.
        if (known.placed.entrySet().removeIf(e -> !found.containsKey(e.getKey()) && isLoaded(e.getKey()) || readers.kind(e.getValue().kind) == null)) {
            known.setDirty();
        }
        Set<Integer> alive = new HashSet<>();
        known.placed.forEach((pos, entry) -> {
            alive.add(entry.id);
            stations.computeIfAbsent(entry.id, id -> new Station(entry, pos)).helpers = new ArrayList<>();
        });
        known.extras.values().forEach(entry -> alive.add(entry.id));
        stations.keySet().retainAll(alive);
        helpers.forEach((pos, helper) -> {
            Station owner = nearest(pos, helper);
            if (owner != null) {
                owner.helpers.add(found.get(pos));
            }
        });
    }

    /** Ob in der Nähe schon eine gleiche Anlage steht, die für beide spricht. */
    private boolean joinsSwarm(Kind<?> kind, GlobalPos pos, Map<GlobalPos, BlockEntity> found) {
        return known.placed.entrySet().stream().anyMatch(e -> e.getValue().kind.equals(kind.id()) && within(e.getKey(), pos, kind.swarm())
                && (found.containsKey(e.getKey()) || !isLoaded(e.getKey())));
    }

    private static boolean within(GlobalPos a, GlobalPos b, int range) {
        BlockPos offset = a.pos().subtract(b.pos());
        return a.dimension() == b.dimension() && Math.max(Math.abs(offset.getX()), Math.max(Math.abs(offset.getY()), Math.abs(offset.getZ()))) <= range;
    }

    @Nullable
    private Station nearest(GlobalPos pos, Kind.Helper helper) {
        Station best = null;
        double distance = Double.MAX_VALUE;
        for (Station station : stations.values()) {
            if (station.pos == null || !station.entry.kind.equals(helper.owner()) || !within(station.pos, pos, helper.range())) {
                continue;
            }
            double d = station.pos.pos().distSqr(pos.pos());
            if (d < distance) {
                best = station;
                distance = d;
            }
        }
        return best;
    }

    private boolean isLoaded(GlobalPos pos) {
        ServerLevel level = server.getLevel(pos.dimension());
        return level != null && level.getChunkSource().getChunkNow(pos.pos().getX() >> 4, pos.pos().getZ() >> 4) != null;
    }

    private void sample(Readers readers) {
        long second = server.overworld().getGameTime() / SECOND;
        List<Station> broken = new ArrayList<>();
        for (Station station : stations.values()) {
            if (station.pos == null) {
                continue;
            }
            Kind<?> kind = readers.kind(station.entry.kind);
            if (kind == null) {
                continue;
            }
            station.group = kind.group();
            ServerLevel level = server.getLevel(station.pos.dimension());
            BlockEntity entity = isLoaded(station.pos) ? level.getBlockEntity(station.pos.pos()) : null;
            if (entity == null || !kind.type().isInstance(entity)) {
                sleep(station, kind);
                continue;
            }
            Item item = entity.getBlockState().getBlock().asItem();
            station.icon = new ItemStack(item);
            station.title = title(kind, entity.getBlockState().getBlock());
            if (!level.shouldTickBlocksAt(station.pos.pos())) {
                sleep(station, kind);
                continue;
            }
            station.helpers.removeIf(BlockEntity::isRemoved);
            apply(station, read(station, kind, entity), second);
            if (station.calm.shouldReport() && !station.entry.muted) {
                broken.add(station);
            }
        }
        Set<String> present = new HashSet<>();
        for (Extra.Source source : readers.extras()) {
            for (Extra extra : extras(source)) {
                present.add(extra.id());
                Known.Entry entry = known.extras.computeIfAbsent(extra.id(), known::create);
                Station station = stations.computeIfAbsent(entry.id, id -> new Station(entry, null));
                station.group = extra.group();
                station.icon = new ItemStack(extra.icon());
                station.title = extra.name();
                apply(station, extra.report(), second);
                if (station.calm.shouldReport() && !entry.muted) {
                    broken.add(station);
                }
            }
        }
        stations.values().removeIf(station -> station.pos == null && !present.contains(station.entry.kind));
        rememberPower();
        alert(broken);
    }

    private static List<Extra> extras(Extra.Source source) {
        try {
            return source.all();
        } catch (LinkageError | RuntimeException e) {
            Readers.LOG.debug("Netze lassen sich nicht auslesen", e);
            return List.of();
        }
    }

    /** Eine fremde Mod in einer anderen Version darf höchstens die eigene Kachel kaputt machen, nie den Server. */
    private static Report read(Station station, Kind<?> kind, BlockEntity entity) {
        try {
            return kind.read(entity, station.helpers);
        } catch (LinkageError | RuntimeException e) {
            if (!station.loggedError) {
                station.loggedError = true;
                Readers.LOG.error("Die Himmelszentrale kann {} nicht auslesen", kind.id(), e);
            }
            return Report.say(State.IDLE, "unreadable");
        }
    }

    private static Component title(Kind<?> kind, Block block) {
        return kind.title().isEmpty() ? block.getName() : Component.translatable(kind.title());
    }

    private static void sleep(Station station, Kind<?> kind) {
        if (station.title.getString().isEmpty()) {
            // Nach einem Neustart weiß noch niemand, welcher Block dort steht.
            BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(ResourceLocation.parse(kind.id()))
                    .flatMap(type -> BuiltInRegistries.BLOCK.stream().filter(block -> type.isValid(block.defaultBlockState())).findFirst())
                    .ifPresent(block -> {
                        station.icon = new ItemStack(block);
                        station.title = title(kind, block);
                    });
        }
        station.state = State.ASLEEP;
        station.headline = Report.text("asleep");
        station.notes = List.of(Report.text("asleep_hint"));
        station.gauges = List.of();
        station.power = 0;
        station.trends.clear();
    }

    private static void apply(Station station, Report report, long second) {
        int warnBelow = HubConfig.LOW_MINUTES.get() * 60;
        List<Gauge> gauges = new ArrayList<>();
        Gauge scarce = null;
        for (Gauge gauge : report.gauges()) {
            if (gauge.supply()) {
                if (gauge.secondsLeft() == Trend.UNKNOWN) {
                    gauge = gauge.withSecondsLeft(station.trends.computeIfAbsent(gauge.key(), k -> new Trend()).add(second, gauge.value()));
                }
                if (gauge.secondsLeft() >= 0 && gauge.secondsLeft() < warnBelow && (scarce == null || gauge.secondsLeft() < scarce.secondsLeft())) {
                    scarce = gauge;
                }
            }
            gauges.add(gauge);
        }
        if (scarce != null && report.state() == State.GOOD) {
            report.worsen(State.WARN, Report.text("runs_out", scarce.label(), Math.max(1, Math.ceilDiv(scarce.secondsLeft(), 60))));
        }
        station.gauges = gauges;
        station.power = report.power();
        if (station.calm.accept(report.state(), report.isUrgent())) {
            station.state = report.state();
            station.headline = report.headline();
            station.notes = report.notes();
        }
    }

    // ---------------------------------------------------------------- Verteilen

    private void rememberPower() {
        historySum += stations.values().stream().mapToLong(station -> station.power).sum();
        if (++historySeconds < HISTORY_SECONDS) {
            return;
        }
        if (historyLength == HISTORY) {
            System.arraycopy(history, 1, history, 0, HISTORY - 1);
            historyLength--;
        }
        history[historyLength++] = historySum / historySeconds;
        historySum = 0;
        historySeconds = 0;
    }

    private void publish() {
        List<StationView> views = views();
        long power = stations.values().stream().mapToLong(station -> station.power).sum();
        board = new BoardPayload(views, power, java.util.Arrays.copyOf(history, historyLength));
        boolean nowAlarm = views.stream().anyMatch(view -> !view.muted() && view.state() == State.ALARM);
        screens.removeIf(BlockEntity::isRemoved);
        if (nowAlarm != alarm) {
            alarm = nowAlarm;
            List.copyOf(screens).forEach(ScreenBlockEntity::updateSignal);
        }
        long running = views.stream().filter(view -> view.state() == State.GOOD).count();
        watchers.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            boolean watching = watchers.contains(player.getUUID());
            if (watching || nearScreen(player)) {
                PacketDistributor.sendToPlayer(player, board);
                if (running >= Milestones.MANY && views.stream().noneMatch(StationView::isProblem)) {
                    Milestones.award(player, Milestones.ALL_WELL);
                }
            }
        }
        greet();
    }

    private boolean nearScreen(ServerPlayer player) {
        return screens.stream().anyMatch(screen -> sees(player, screen));
    }

    static boolean sees(ServerPlayer player, ScreenBlockEntity screen) {
        return screen.isController() && screen.getLevel() == player.level() && screen.getBlockPos().closerToCenterThan(player.position(), SCREEN_RANGE);
    }

    private List<StationView> views() {
        Map<String, Integer> sameTitle = new HashMap<>();
        List<Station> sorted = stations.values().stream().sorted(Comparator.comparingInt(station -> station.entry.id)).toList();
        for (Station station : sorted) {
            if (station.entry.name.isEmpty()) {
                sameTitle.merge(station.entry.kind, 1, Integer::sum);
            }
        }
        Map<String, Integer> counted = new HashMap<>();
        List<StationView> views = new ArrayList<>();
        for (Station station : sorted) {
            Known.Entry entry = station.entry;
            boolean named = !entry.name.isEmpty();
            int number = named || sameTitle.get(entry.kind) < 2 ? 0 : counted.merge(entry.kind, 1, Integer::sum);
            views.add(new StationView(entry.id, station.icon, named ? Component.literal(entry.name) : station.title, number, entry.muted,
                    Optional.ofNullable(station.pos), station.group, station.state, station.headline, station.notes, station.gauges, station.power));
        }
        views.sort(Comparator.<StationView>comparingInt(view -> view.muted() ? State.GOOD.rank() : view.state().rank())
                .thenComparing(StationView::group).thenComparingInt(StationView::id));
        return List.copyOf(views);
    }

    // ---------------------------------------------------------------- Meldungen

    private void alert(Collection<Station> broken) {
        if (broken.isEmpty()) {
            return;
        }
        AlertPayload alert;
        if (broken.size() == 1) {
            Station station = broken.iterator().next();
            Component name = station.entry.name.isEmpty() ? station.title : Component.literal(station.entry.name);
            alert = new AlertPayload(station.icon, name, station.headline);
        } else {
            alert = new AlertPayload(ModContent.TABLET.toStack(), Component.translatable("alert.himmelszentrale.many", broken.size()),
                    Component.translatable("alert.himmelszentrale.look"));
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (hasTablet(player)) {
                PacketDistributor.sendToPlayer(player, alert);
            }
        }
    }

    /** Wer sich anmeldet, erfährt nach ein paar Sekunden, ob in der Zwischenzeit etwas liegen geblieben ist. */
    public void joined(ServerPlayer player) {
        greetings.put(player.getUUID(), GREETING_SECONDS);
        terrain.forget(player);
    }

    private void greet() {
        greetings.replaceAll((id, seconds) -> seconds - 1);
        greetings.entrySet().removeIf(entry -> {
            if (entry.getValue() > 0) {
                return false;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            long standing = board.stations().stream().filter(view -> !view.muted() && view.state() == State.ALARM).count();
            if (player != null && standing > 0 && hasTablet(player)) {
                PacketDistributor.sendToPlayer(player, new AlertPayload(ModContent.TABLET.toStack(),
                        standing == 1 ? Component.translatable("alert.himmelszentrale.welcome_one") : Component.translatable("alert.himmelszentrale.welcome", standing),
                        Component.translatable("alert.himmelszentrale.look")));
            }
            return true;
        });
    }

    public static boolean hasTablet(ServerPlayer player) {
        return player.getInventory().contains(stack -> stack.is(ModContent.TABLET));
    }

    // ---------------------------------------------------------------- Für Bildschirm und Tablet

    public void open(ServerPlayer player) {
        watchers.add(player.getUUID());
        refresh();
        PacketDistributor.sendToPlayer(player, board);
        PacketDistributor.sendToPlayer(player, OpenPayload.INSTANCE);
        Milestones.award(player, Milestones.ROOT);
    }

    public void close(ServerPlayer player) {
        watchers.remove(player.getUUID());
    }

    /** Nur wer die Zentrale gerade offen hat, darf etwas daran ändern. */
    public void rename(ServerPlayer player, int id, String name) {
        Station station = stations.get(id);
        if (station != null && watchers.contains(player.getUUID())) {
            String clean = StringUtil.filterText(name).strip();
            station.entry.name = clean.substring(0, Math.min(clean.length(), MAX_NAME));
            known.setDirty();
            publish();
        }
    }

    public void toggleMute(ServerPlayer player, int id) {
        Station station = stations.get(id);
        if (station != null && watchers.contains(player.getUUID())) {
            station.entry.muted = !station.entry.muted;
            known.setDirty();
            publish();
        }
    }

    public boolean isAlarm() {
        return alarm;
    }

    public BoardPayload board() {
        return board;
    }
}
