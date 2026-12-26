package io.github.stanis360.lebendeswerk.me;

import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridConnection;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IManagedGridNode;
import appeng.blockentity.networking.ControllerBlockEntity;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.block.Nerves;
import io.github.stanis360.lebendeswerk.logic.Body;
import io.github.stanis360.lebendeswerk.logic.Plan;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Das ME-Netz in den Wänden. Jedes Regalfeld hat einen eigenen Knoten, der alle Maschinen darin verbindet. Ein weiterer Knoten nimmt, was außen
 * am Flügel anliegt. Findet sich im Netz ein Controller, bekommt jedes Feld eine eigene dichte Leitung dorthin, also 32 Kanäle.
 *
 * <p>Alle Verbindungen baut diese Klasse selbst. Würden die Wände sich den Maschinen als Nachbar anbieten, bauten beide Seiten dieselbe Verbindung
 * und AE2 bräche mit einem Fehler ab.
 */
public final class MeNerves implements Nerves {
    private static final int LOOK_AGAIN = 100;
    /** Eine frisch gesetzte Maschine hat erst im nächsten Tick einen Knoten, ein großes Bauwerk braucht etwas länger. */
    private static final int SOON = 12;
    private static final IGridNodeListener<NestBlockEntity> LISTENER = (nest, node) -> {};

    private final NestBlockEntity nest;
    private final List<IManagedGridNode> bays = new ArrayList<>();
    private final List<IGridConnection> lines = new ArrayList<>();
    private final List<BlockPos> outside = new ArrayList<>();
    @Nullable
    private IManagedGridNode hub;
    @Nullable
    private Body wired;
    private int soon;

    public MeNerves(NestBlockEntity nest) {
        this.nest = nest;
    }

    @Override
    public void touch() {
        soon = SOON;
    }

    @Override
    public void tick() {
        Body body = nest.body();
        if (body.plan().bays.isEmpty()) {
            close();
            return;
        }
        if (hub == null) {
            open(body);
            soon = SOON;
        }
        if (!body.equals(wired)) {
            wired = body;
            outside.clear();
            outside(body);
        }
        if (soon > 0 && (--soon == SOON - 2 || soon == 0) || (nest.getLevel().getGameTime() + nest.getBlockPos().hashCode()) % LOOK_AGAIN == 0) {
            connect(body);
        }
    }

    private void open(Body body) {
        hub = node();
        for (int i = 0; i < body.plan().bays.size(); i++) {
            IManagedGridNode bay = node();
            GridHelper.createConnection(hub.getNode(), bay.getNode());
            bays.add(bay);
        }
    }

    private IManagedGridNode node() {
        IManagedGridNode node = GridHelper.createManagedNode(nest, LISTENER).setInWorldNode(false).setFlags(GridFlags.DENSE_CAPACITY).setVisualRepresentation(Content.NEST.get());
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
        hub.destroy();
        hub = null;
        wired = null;
    }

    /** Alle Plätze, die außen an einer Wand des Flügels liegen. */
    private void outside(Body body) {
        for (int y = 0; y <= Plan.WING_HEIGHT + 1; y++) {
            for (int x = Plan.WING_LEFT + 2; x <= Plan.WING_RIGHT; x++) {
                outside.add(body.at(x, y, -1));
                outside.add(body.at(x, y, Plan.WING_BACK + 1));
            }
            for (int d = 0; d <= Plan.WING_BACK; d++) {
                outside.add(body.at(Plan.WING_RIGHT + 1, y, d));
                if (d > body.plan().back + 1) {
                    outside.add(body.at(Plan.WING_LEFT - 1, y, d));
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
        for (BlockPos pos : outside) {
            join(hub.getNode(), pos, false);
        }
        lines();
    }

    private void join(IGridNode node, BlockPos pos, boolean once) {
        Level level = nest.getLevel();
        if (!level.isLoaded(pos) || !level.getBlockState(pos).hasBlockEntity() || GridHelper.getNodeHost(level, pos) == null) {
            return;
        }
        for (Direction side : Direction.values()) {
            IGridNode other = GridHelper.getExposedNode(level, pos, side);
            if (other != null) {
                if (other != node && !(once && other.getGrid() == node.getGrid()) && !connected(node, other)) {
                    GridHelper.createConnection(node, other);
                }
                return;
            }
        }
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
        for (IManagedGridNode bay : bays) {
            IGridNode node = bay.getNode();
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
}
