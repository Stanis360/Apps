package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.WorkConfig;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Der Stoffwechsel: Was die Organe mit dem Vorrat, den Säften und dem Strom machen. */
public final class Metabolism {
    /** Was ein Organ gerade tut. Die Reihenfolge ist auch die Rangfolge, wenn mehreres zutrifft. */
    public enum Status { EMPTY, IDLE, OFF, MISSING, FULL, ENERGY, BLOODLESS, WORKING, PASSIVE }

    /** Ein Organ an seinem Platz mit allem, was sich nur beim Umbauen ändert. */
    public static final class Cell {
        public final int chamber;
        public final Organ organ;
        public final int level;
        public final double pulse;
        public final double speed;
        public final Set<Organ> neighbours;
        final List<Ways.Program> programs;
        double charge;
        /** Wie viel Arbeit der angefangene Vorgang braucht. */
        double wanted = 1;
        int turn;
        int sleep;
        int seen = -1;
        /** Restliche Ticks, in denen das Organ als arbeitend gilt. */
        public int busy;
        public Status status = Status.IDLE;
        @Nullable
        public Component missing;

        Cell(int chamber, Organ organ, int level, double pulse, double speed, Set<Organ> neighbours, List<Ways.Program> programs) {
            this.chamber = chamber;
            this.organ = organ;
            this.level = level;
            this.pulse = pulse;
            this.speed = speed;
            this.neighbours = neighbours;
            this.programs = programs;
        }
    }

    public final Stock stock = new Stock();
    public final Map<String, Integer> juices = new LinkedHashMap<>();
    public long energy;
    /** Verbrauch, über die letzte Sekunde gemittelt, in FE pro Tick. */
    public double usage;

    private Cell[] cells = new Cell[WorkMath.CHAMBERS];
    private final Map<Item, Boolean> accepted = new IdentityHashMap<>();
    private final Set<String> reserved = new HashSet<>();
    private double fat;
    /** Ob seit dem letzten Nachsehen Gas entwichen ist. */
    public boolean vented;

    public int itemCap() {
        return WorkMath.itemCap(fat);
    }

    public int juiceCap() {
        return WorkMath.juiceCap(fat);
    }

    public long energyCap() {
        return WorkMath.energyCap(fat);
    }

    @Nullable
    public Cell cell(int chamber) {
        return cells[chamber];
    }

    // ---------------------------------------------------------------- Aufbau

    public static double pulse(IntFunction<ItemStack> organs, int stage, int chamber) {
        double sum = 0;
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            if (WorkMath.open(stage, c) && OrganItem.organ(organs.apply(c)) == Organ.HEART) {
                sum += WorkMath.pulse(WorkMath.distance(c, chamber), OrganItem.level(organs.apply(c)));
            }
        }
        return Math.min(2, sum);
    }

    /** Summe aller Nachbarn in Prozent. */
    public static int influence(IntFunction<ItemStack> organs, int stage, int chamber, Organ self) {
        int sum = 0;
        for (int n : WorkMath.neighbours(stage, chamber)) {
            Organ other = n < 0 ? null : OrganItem.organ(organs.apply(n));
            if (other != null) {
                sum += self.influence(other, OrganItem.level(organs.apply(n)));
            }
        }
        return sum;
    }

    public static Set<Organ> neighbours(IntFunction<ItemStack> organs, int stage, int chamber) {
        Set<Organ> out = EnumSet.noneOf(Organ.class);
        for (int n : WorkMath.neighbours(stage, chamber)) {
            Organ other = n < 0 ? null : OrganItem.organ(organs.apply(n));
            if (other != null) {
                out.add(other);
            }
        }
        return out;
    }

    public static double speed(IntFunction<ItemStack> organs, int stage, int chamber, Organ self, int level) {
        double pulse = pulse(organs, stage, chamber);
        return WorkMath.speed(level) * pulse * Math.max(0.1, 1 + influence(organs, stage, chamber, self) / 100.0);
    }

    /** Nach jedem Umbau, Wachsen, Umschalten und Neuladen der Rezepte. */
    public void rebuild(Level level, IntFunction<ItemStack> organs, int stage) {
        Ways ways = Ways.of(level);
        Cell[] old = cells;
        cells = new Cell[WorkMath.CHAMBERS];
        accepted.clear();
        reserved.clear();
        fat = 0;
        for (int c = 0; c < WorkMath.CHAMBERS; c++) {
            ItemStack stack = organs.apply(c);
            Organ organ = OrganItem.organ(stack);
            if (organ == null || !WorkMath.open(stage, c)) {
                continue;
            }
            int lvl = OrganItem.level(stack);
            if (organ == Organ.FAT) {
                fat += WorkMath.speed(lvl);
            }
            List<Ways.Program> on = new ArrayList<>();
            for (Ways.Program program : ways.programs(organ)) {
                if (OrganItem.enabled(stack, program)) {
                    on.add(program);
                }
            }
            Set<Organ> near = neighbours(organs, stage, c);
            Cell cell = new Cell(c, organ, lvl, pulse(organs, stage, c), organ.works ? speed(organs, stage, c, organ, lvl) : 0, near, on);
            if (old[c] != null && old[c].organ == organ) {
                cell.charge = old[c].charge;
                cell.busy = old[c].busy;
            }
            cells[c] = cell;
            for (Ways.Program program : on) {
                program.byItem.forEach((item, list) -> {
                    Way way = best(list, near);
                    if (way != null) {
                        accepted.merge(item, way.auto(), Boolean::logicalOr);
                        for (int i = 1; i < way.items().size(); i++) {
                            for (ItemStack extra : way.items().get(i).ingredient().getItems()) {
                                accepted.merge(extra.getItem(), way.auto(), Boolean::logicalOr);
                            }
                        }
                        if (!way.auto()) {
                            reserved.addAll(way.drinks().keySet());
                        }
                    }
                });
            }
        }
        stock.version++;
    }

    @Nullable
    public static Way best(List<Way> ways, Set<Organ> near) {
        for (Way way : ways) {
            if (way.allowed(near)) {
                return way;
            }
        }
        return null;
    }

    /** Ob irgendein Organ das gerade gebrauchen kann. */
    public boolean accepts(ItemStack stack) {
        return accepted.containsKey(stack.getItem());
    }

    /** Wie viel von einem Eintrag nach draußen darf. */
    public int spare(Stock.Entry entry) {
        Boolean auto = accepted.get(entry.item.getItem());
        return auto == null ? entry.made : auto ? 0 : Math.min(entry.made, Math.max(0, entry.count - WorkMath.RESERVE));
    }

    public int insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !accepts(stack)) {
            return 0;
        }
        int n = Math.min(stack.getCount(), stock.space(stack, itemCap(), WorkMath.KINDS_IN));
        if (!simulate) {
            stock.add(stack, n, false);
        }
        return n;
    }

    public int juice(String juice) {
        return juices.getOrDefault(juice, 0);
    }

    public int pour(String juice, int amount, boolean simulate) {
        int n = Math.max(0, Math.min(amount, juiceCap() - juice(juice)));
        if (!simulate && n > 0) {
            juices.merge(juice, n, Integer::sum);
            stock.version++;
        }
        return n;
    }

    // ---------------------------------------------------------------- Arbeit

    public void tick() {
        double used = 0;
        for (Cell cell : cells) {
            if (cell == null) {
                continue;
            }
            cell.busy = Math.max(0, cell.busy - 1);
            if (!cell.organ.works) {
                cell.status = Status.PASSIVE;
                continue;
            }
            if (cell.pulse <= 0) {
                cell.status = Status.BLOODLESS;
                continue;
            }
            cell.charge = Math.min(cell.charge + cell.speed * WorkConfig.speed() / 20, Math.max(cell.wanted, cell.speed * WorkConfig.speed() / 10));
            if (cell.sleep > 0 && cell.seen == stock.version) {
                cell.sleep--;
                continue;
            }
            long before = energy;
            boolean ran = false;
            for (int i = 0; i < 6 && run(cell); i++) {
                ran = true;
            }
            used += before - energy;
            if (ran) {
                cell.busy = 20;
            }
            if (cell.status != Status.WORKING) {
                cell.sleep = 10;
                cell.seen = stock.version;
            }
        }
        usage += (used - usage) / 20;
        if (usage < 0.5 && used == 0) {
            usage = 0;
        }
    }

    /** Ein Versuch, etwas zu tun. Wahr, wenn etwas entstanden ist. */
    private boolean run(Cell cell) {
        cell.status = cell.programs.isEmpty() ? Status.OFF : Status.IDLE;
        cell.missing = null;
        List<Way> tasks = new ArrayList<>();
        for (Ways.Program program : cell.programs) {
            if (!program.byItem.isEmpty()) {
                for (Stock.Entry entry : stock.entries) {
                    Way way = best(program.of(entry.item.getItem()), cell.neighbours);
                    if (way != null && !tasks.contains(way)) {
                        tasks.add(way);
                    }
                }
            }
            if (!program.byJuice.isEmpty()) {
                for (String juice : juices.keySet()) {
                    Way way = best(program.of(juice), cell.neighbours);
                    if (way != null) {
                        tasks.add(way);
                    }
                }
            }
        }
        for (int i = 0; i < tasks.size(); i++) {
            Way way = tasks.get((cell.turn + i) % tasks.size());
            int possible = possible(cell, way);
            if (possible <= 0) {
                continue;
            }
            // Ab hier hat das Organ zu tun, auch wenn der Vorgang noch nicht fertig ist.
            cell.status = Status.WORKING;
            cell.missing = null;
            int n = (int) Math.min(possible, cell.charge / way.work() + 1e-6);
            if (n > 0) {
                finish(cell, way, n);
                cell.turn = (cell.turn + i + 1) % tasks.size();
                return true;
            }
            cell.wanted = way.work();
            cell.busy = Math.max(cell.busy, 5);
            return false;
        }
        return false;
    }

    private void blocked(Cell cell, Status status, @Nullable Component missing) {
        if (status.ordinal() > cell.status.ordinal()) {
            cell.status = status;
            cell.missing = missing;
        }
    }

    private int possible(Cell cell, Way way) {
        int n = Integer.MAX_VALUE;
        for (int i = 0; i < way.items().size(); i++) {
            Way.Need need = way.items().get(i);
            int here = stock.count(need.ingredient()) / need.count();
            if (here == 0) {
                // Ein halbes erstes Stück ist kein Mangel, sondern nur ein Rest.
                if (i > 0) {
                    blocked(cell, Status.MISSING, need.ingredient().getItems()[0].getHoverName());
                }
                return 0;
            }
            n = Math.min(n, here);
        }
        for (Map.Entry<String, Integer> drink : way.drinks().entrySet()) {
            int spare = way.auto() && reserved.contains(drink.getKey()) ? WorkMath.JUICE_RESERVE : 0;
            int here = Math.max(0, juice(drink.getKey()) - spare) / drink.getValue();
            if (here == 0) {
                if (!way.items().isEmpty() || !drink.getKey().equals(way.mainJuice())) {
                    blocked(cell, Status.MISSING, Juices.name(drink.getKey()));
                }
                return 0;
            }
            n = Math.min(n, here);
        }
        for (ItemStack made : way.makes()) {
            int space = stock.space(made, itemCap(), WorkMath.KINDS) / made.getCount();
            if (space == 0) {
                blocked(cell, Status.FULL, made.getHoverName());
                return 0;
            }
            n = Math.min(n, space);
        }
        // Entstehen zwei Säfte auf einmal, reicht Platz für einen. Der Rest des anderen entweicht, sonst stünde alles still.
        int most = way.juices().isEmpty() ? n : 0;
        for (Map.Entry<String, Integer> made : way.juices().entrySet()) {
            most = Math.max(most, (juiceCap() - juice(made.getKey())) / made.getValue());
        }
        if (most == 0) {
            blocked(cell, Status.FULL, Juices.name(way.juices().keySet().iterator().next()));
            return 0;
        }
        n = Math.min(n, most);
        if (cell.organ == Organ.ARMS) {
            n = Math.min(n, 1);
        }
        double cost = cost(way);
        if (cost > 0) {
            n = (int) Math.min(n, energy / cost);
            if (n == 0) {
                blocked(cell, Status.ENERGY, null);
            }
        }
        return n;
    }

    public static double cost(Way way) {
        return way.work() * WorkConfig.energy();
    }

    private void finish(Cell cell, Way way, int n) {
        cell.charge -= n * way.work();
        energy = Math.max(0, energy - (long) Math.ceil(cost(way) * n));
        for (Way.Need need : way.items()) {
            stock.take(need.ingredient(), need.count() * n);
        }
        way.drinks().forEach((juice, amount) -> juices.computeIfPresent(juice, (k, v) -> v - amount * n <= 0 ? null : v - amount * n));
        for (ItemStack made : way.makes()) {
            stock.add(made, made.getCount() * n, true);
        }
        way.juices().forEach((juice, amount) -> {
            int kept = pour(juice, amount * n, false);
            vented |= kept < amount * n;
        });
        stock.version++;
        if (cell.organ == Organ.ARMS && once != null) {
            // Die Arme bauen ein Stück und hören auf, sonst wäre bald alles Material verbaut.
            cell.programs.removeIf(p -> p.id.equals(way.program()));
            once.accept(cell.chamber, way.program());
        }
        if (listener != null) {
            listener.accept(way);
        }
    }

    /** Erfährt, in welchem Raum ein Auftrag erledigt ist, der nicht wiederholt wird. */
    @Nullable
    public java.util.function.BiConsumer<Integer, String> once;

    /** Erfährt von jedem fertigen Vorgang, für die Fortschritte. */
    @Nullable
    public java.util.function.Consumer<Way> listener;
}
