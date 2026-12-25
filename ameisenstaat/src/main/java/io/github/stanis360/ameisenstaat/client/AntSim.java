package io.github.stanis360.ameisenstaat.client;

import io.github.stanis360.ameisenstaat.block.Cell;
import io.github.stanis360.ameisenstaat.block.NestBlockEntity;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Die sichtbaren Ameisen einer Wand. Sie verlassen das Glas nie. Reine Anzeige, die Arbeit rechnet der Server. */
final class AntSim {
    private static final int MOST = 110;
    private static final int[][] STEPS = {{0, 1}, {0, -1}, {-1, 0}, {1, 0}};

    static final class Ant {
        /** Lage auf der Rückwand in Pixeln, wie {@link WallMesh}. */
        float x;
        float y;
        float oldX;
        float oldY;
        float angle;
        float oldAngle;
        float speed;
        float size;
        int cell;
        ItemStack load = ItemStack.EMPTY;
        /** Nächste Punkte, die sie anläuft. */
        final ArrayDeque<float[]> way = new ArrayDeque<>();
        int rest;
        float walked;
        float oldWalked;
    }

    final List<Ant> ants = new ArrayList<>();
    private final Random random = new Random();
    private long lastTick = Long.MIN_VALUE;

    void update(NestBlockEntity nest, long time) {
        if (time == lastTick) {
            return;
        }
        // Wer länger nicht hingesehen hat, braucht die Zeit dazwischen nicht.
        long steps = lastTick == Long.MIN_VALUE ? 60 : Math.min(4, Math.max(1, time - lastTick));
        lastTick = time;
        int wanted = nest.queen() == null && nest.ants() == 0 ? 0 : Math.min(Math.min(nest.ants(), MOST), 8 + open(nest) * 4);
        while (ants.size() > wanted) {
            ants.removeLast();
        }
        while (ants.size() < wanted) {
            ants.add(born(nest));
        }
        for (int s = 0; s < steps; s++) {
            for (Ant ant : ants) {
                move(nest, ant);
            }
        }
    }

    private static int open(NestBlockEntity nest) {
        return (int) nest.cells().stream().filter(Cell::open).count();
    }

    private Ant born(NestBlockEntity nest) {
        Ant ant = new Ant();
        List<Integer> places = new ArrayList<>(nest.reachable());
        ant.cell = lastTick == Long.MIN_VALUE || ants.size() < 3 ? places.get(random.nextInt(places.size())) : Cell.key(0, 0);
        float[] spot = spot(nest, ant.cell);
        ant.x = ant.oldX = spot[0];
        ant.y = ant.oldY = spot[1];
        ant.angle = ant.oldAngle = random.nextFloat() * 6.28f;
        ant.speed = 0.28f + random.nextFloat() * 0.2f;
        ant.size = 0.9f + random.nextFloat() * 0.25f;
        ant.rest = random.nextInt(40);
        return ant;
    }

    private static boolean isRoom(NestBlockEntity nest, int key) {
        Cell cell = nest.cell(key);
        return cell == null || cell.chamber != Chamber.TUNNEL;
    }

    /** Ein zufälliger freier Platz in dieser Zelle. */
    private float[] spot(NestBlockEntity nest, int key) {
        float cx = Cell.keyX(key) * WallMesh.CELL;
        float cy = Cell.keyY(key) * WallMesh.CELL;
        if (!isRoom(nest, key)) {
            return new float[] {cx + 7 + random.nextFloat() * 2, cy + 7 + random.nextFloat() * 2};
        }
        double a = random.nextDouble() * Math.PI * 2;
        double r = Math.sqrt(random.nextDouble()) * 0.72;
        return new float[] {cx + WallMesh.ROOM_X + (float) (Math.cos(a) * r * WallMesh.ROOM_RX),
                cy + Math.max(WallMesh.FLOOR + 1.2f, WallMesh.ROOM_Y + (float) (Math.sin(a) * r * WallMesh.ROOM_RY))};
    }

    private void move(NestBlockEntity nest, Ant ant) {
        ant.oldX = ant.x;
        ant.oldY = ant.y;
        ant.oldAngle = ant.angle;
        ant.oldWalked = ant.walked;
        if (ant.rest > 0) {
            ant.rest--;
            if (random.nextInt(12) == 0) {
                ant.angle += (random.nextFloat() - 0.5f) * 0.7f;
            }
            return;
        }
        if (ant.way.isEmpty()) {
            decide(nest, ant);
            return;
        }
        float[] goal = ant.way.peek();
        float dx = goal[0] - ant.x;
        float dy = goal[1] - ant.y;
        float distance = (float) Math.hypot(dx, dy);
        float speed = ant.speed * (nest.hungry() ? 0.4f : 1);
        if (distance <= speed) {
            ant.way.poll();
            return;
        }
        float heading = (float) Math.atan2(dy, dx);
        float turn = (float) Math.atan2(Math.sin(heading - ant.angle), Math.cos(heading - ant.angle));
        ant.angle += Math.clamp(turn, -0.45f, 0.45f);
        ant.x += dx / distance * speed;
        ant.y += dy / distance * speed;
        ant.walked += speed;
    }

    private void decide(NestBlockEntity nest, Ant ant) {
        Map<Integer, Integer> from = search(nest, ant.cell);
        if (!from.containsKey(ant.cell) || random.nextInt(3) == 0) {
            // Noch ein bisschen am Platz herumwuseln
            ant.way.add(spot(nest, ant.cell));
            ant.rest = random.nextInt(25);
            return;
        }
        int target = target(nest, from);
        Cell here = nest.cell(ant.cell);
        if (target == ant.cell) {
            ant.way.add(spot(nest, ant.cell));
            return;
        }
        Cell there = nest.cell(target);
        boolean digging = there != null && !there.open();
        if (here != null && !here.last().isEmpty() && here.ants() > 0 && random.nextInt(4) > 0) {
            ant.load = here.last();
        } else if (there != null && there.chamber == Chamber.FUNGUS && random.nextBoolean()) {
            ant.load = new ItemStack(Items.OAK_LEAVES);
        } else if (here != null && !here.open()) {
            ant.load = new ItemStack(Items.DIRT);
        } else {
            ant.load = ItemStack.EMPTY;
        }
        ArrayDeque<Integer> path = new ArrayDeque<>();
        for (int at = target; at != ant.cell; at = from.get(at)) {
            path.push(at);
        }
        int last = ant.cell;
        float lane = (random.nextFloat() - 0.5f) * 1.8f;
        for (int next : path) {
            boolean end = next == target && digging;
            walk(ant, last, next, lane, end);
            last = next;
        }
        if (digging) {
            // Bis an die Erde und mit einem Klumpen wieder zurück
            ant.load = ItemStack.EMPTY;
            ant.cell = last == target && path.size() > 1 ? before(path) : ant.cell;
            ant.way.add(center(ant.cell, lane));
            ant.rest = 4;
            return;
        }
        ant.cell = target;
        ant.way.add(spot(nest, target));
    }

    private static int before(ArrayDeque<Integer> path) {
        Integer[] all = path.toArray(new Integer[0]);
        return all[all.length - 2];
    }

    private static float[] center(int key, float lane) {
        return new float[] {Cell.keyX(key) * WallMesh.CELL + 8 + lane, Cell.keyY(key) * WallMesh.CELL + 8 + lane};
    }

    private static void walk(Ant ant, int from, int to, float lane, boolean onlyToTheDoor) {
        int dx = Cell.keyX(to) - Cell.keyX(from);
        int dy = Cell.keyY(to) - Cell.keyY(from);
        for (int i = 0; i <= (onlyToTheDoor ? 3 : 4); i++) {
            float along = i * 4;
            boolean second = along > 8;
            int cell = second ? to : from;
            // Punkte liegen auf der Mitte des Gangs, die Biegung ist dieselbe wie beim Graben.
            float local = dx + dy > 0 ? (along + 8) % 16 : 16 - (along + 8) % 16;
            float bend = along == 8 || local == 8 || local == 16 ? 0 : WallMesh.bend(dx != 0 ? Cell.keyY(cell) : Cell.keyX(cell), local);
            float x = Cell.keyX(from) * WallMesh.CELL + 8 + dx * along + (dy != 0 ? bend + lane * 0.6f : 0);
            float y = Cell.keyY(from) * WallMesh.CELL + 8 + dy * along + (dx != 0 ? bend + lane * 0.6f : 0);
            ant.way.add(new float[] {x, y});
        }
    }

    /** Kammern mit viel Arbeit ziehen mehr Ameisen an, die Königin wird immer besucht. */
    private int target(NestBlockEntity nest, Map<Integer, Integer> reachable) {
        int queen = Cell.key(0, 0);
        double sum = 0;
        int chosen = queen;
        for (int key : reachable.keySet()) {
            Cell cell = nest.cell(key);
            double weight = key == queen ? 2 : cell == null ? 0 : !cell.open() ? 9 : cell.chamber == Chamber.TUNNEL ? 0.15 : 1 + Math.sqrt(cell.ants());
            sum += weight;
            if (random.nextDouble() * sum < weight) {
                chosen = key;
            }
        }
        return chosen;
    }

    /** Alle erreichbaren Zellen und von wo man dorthin kommt. Halb gegrabene sind nur Ziel, nie Durchgang. */
    private static Map<Integer, Integer> search(NestBlockEntity nest, int start) {
        Map<Integer, Integer> from = new HashMap<>();
        if (!nest.linked().contains(start)) {
            return from;
        }
        ArrayDeque<Integer> next = new ArrayDeque<>();
        from.put(start, start);
        next.add(start);
        while (!next.isEmpty()) {
            int at = next.poll();
            if (at != start && !WallMesh.isOpen(nest, Cell.keyX(at), Cell.keyY(at))) {
                continue;
            }
            for (int[] step : STEPS) {
                int key = Cell.key(Cell.keyX(at) + step[0], Cell.keyY(at) + step[1]);
                Cell cell = nest.cell(key);
                boolean usable = key == Cell.key(0, 0) || cell != null && cell.dug() > 0 && nest.linked().contains(key);
                if (usable && !from.containsKey(key)) {
                    from.put(key, at);
                    next.add(key);
                }
            }
        }
        return from;
    }
}
