package io.github.stanis360.lebendeswerk.work;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.WorkConfig;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Growth;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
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
import net.minecraft.world.item.crafting.Ingredient;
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
        /** Schalter, die nur für den Einkaufszettel an sind. */
        final Set<String> lent = new HashSet<>();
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
        /** Dasselbe als {@link Guide.Goal#key}, damit das Menü zeigen kann, wie man es macht. */
        public String missingKey = "";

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

    public final Orders orders = new Orders();
    public final Growth growth = new Growth();
    /** Säfte, aus denen die Organe hier am Ende einen Gegenstand machen, mit den Wegen dorthin. */
    private final Map<String, List<Way>> useful = new HashMap<>();
    private final Map<String, Double> rests = new HashMap<>();
    /** Was von außen bestellt werden kann. Die Zahl ändert sich mit jedem Umbau. */
    public List<Recipe> offers = List.of();
    public int offered;

    private Cell[] cells = new Cell[WorkMath.CHAMBERS];
    private final Map<Item, Boolean> accepted = new IdentityHashMap<>();
    private final Set<String> reserved = new HashSet<>();
    private double fat;

    // Der Einkaufszettel: wie oft welcher Weg noch läuft, was dafür im Haus bleibt und was es dafür annimmt.
    private final Set<String> wished = new HashSet<>();
    private final Map<String, Integer> left = new HashMap<>();
    private final Map<Item, Integer> keep = new HashMap<>();
    private final Map<String, Integer> keepJuices = new HashMap<>();
    private final List<Shopping.Line> wanted = new ArrayList<>();
    /** Das Ziel selbst nimmt das Haus nicht von außen an, sonst wäre es im Nu erreicht. */
    @Nullable
    private Item shut;
    /** Ob seit dem letzten Nachsehen Gas entwichen ist. */
    public boolean vented;

    private int roomy(int cap) {
        return (int) Math.min(Integer.MAX_VALUE / 2, cap * Growth.room(growth.spent(Growth.Branch.HOUSE)));
    }

    public int itemCap() {
        return roomy(WorkMath.itemCap(fat));
    }

    public int juiceCap() {
        return roomy(WorkMath.juiceCap(fat));
    }

    public long energyCap() {
        return (long) (WorkMath.energyCap(fat) * Growth.room(growth.spent(Growth.Branch.HOUSE)));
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
    public void rebuild(Level level, IntFunction<ItemStack> organs, int stage, Orders.Mode mode) {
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
                boolean own = OrganItem.enabled(stack, program);
                if (own || program.ways.stream().anyMatch(way -> wished.contains(way.id()))) {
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
                if (!OrganItem.enabled(stack, program)) {
                    cell.lent.add(program.id);
                    continue;
                }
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
        orders.resolve(ways);
        offers = offers(ways, mode);
        offered++;
        stock.version++;
    }

    /** Alles, was die Organe herstellen können. Gibt es mehrere Wege zum selben Ziel, gilt der beste, der mit Wasser auskommt. */
    private List<Recipe> offers(Ways ways, Orders.Mode mode) {
        useful.clear();
        Map<String, Way> promises = new LinkedHashMap<>();
        for (Cell cell : cells) {
            if (cell == null || !cell.organ.works || cell.pulse <= 0) {
                continue;
            }
            for (Ways.Program program : ways.programs(cell.organ)) {
                boolean main = cell.organ == Organ.LIVER || cell.organ == Organ.ARMS || cell.organ == Organ.MARROW || program.id.equals(Ways.ORE) || program.id.equals(Ways.INGOTS);
                for (Way way : program.ways) {
                    if (!way.allowed(cell.neighbours)) {
                        continue;
                    }
                    if (way.items().isEmpty()) {
                        useful.computeIfAbsent(way.mainJuice(), k -> new ArrayList<>()).add(way);
                    } else if (!way.makes().isEmpty() && (mode == Orders.Mode.ALL || main && mode == Orders.Mode.MAIN)) {
                        promises.merge(Recipe.goal(way), way, (x, y) -> y.rank() > x.rank() ? y : x);
                    }
                }
            }
        }
        // Saft hilft nur weiter, wenn am Ende ein Organ einen Gegenstand daraus macht.
        boolean less = true;
        while (less) {
            less = useful.values().removeIf(list -> list.stream().noneMatch(way -> !way.makes().isEmpty() || way.juices().keySet().stream().anyMatch(useful::containsKey)));
        }
        List<Recipe> out = new ArrayList<>();
        for (Way promise : promises.values()) {
            out.add(Recipe.find(ways, promise.id()));
        }
        return List.copyOf(out);
    }

    /** Nimmt eine Portion an. Ihre Zutaten sind schon bezahlt. */
    public void order(Recipe recipe) {
        orders.add(recipe);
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

    /** Übernimmt den Einkaufszettel, null heißt keiner. Wahr, wenn sich dadurch Schalter ändern. */
    public boolean wish(@Nullable Shopping list, @Nullable Item shut) {
        left.clear();
        keep.clear();
        keepJuices.clear();
        wanted.clear();
        this.shut = shut;
        if (list == null) {
            boolean had = !wished.isEmpty();
            wished.clear();
            return had;
        }
        left.putAll(list.times);
        keep.putAll(list.keep);
        keepJuices.putAll(list.keepJuices);
        wanted.addAll(list.lines);
        return wished.addAll(list.times.keySet());
    }

    /** Wie viel davon noch auf dem Einkaufszettel steht. */
    public int wanted(ItemStack stack) {
        if (keep.isEmpty() || stack.is(shut)) {
            return 0;
        }
        for (Shopping.Line line : wanted) {
            if (line.ingredient.test(stack)) {
                return Math.max(0, line.need - stock.count(line.ingredient));
            }
        }
        return Math.max(0, keep.getOrDefault(stack.getItem(), 0) - stock.count(stack.getItem()));
    }

    public int kept(ItemStack stack) {
        return keep.getOrDefault(stack.getItem(), 0);
    }

    /** Was für den Einkaufszettel liegen bleibt. */
    private int kept(Ingredient ingredient) {
        int most = 0;
        if (!keep.isEmpty()) {
            for (ItemStack stack : ingredient.getItems()) {
                most = Math.max(most, keep.getOrDefault(stack.getItem(), 0));
            }
        }
        return most;
    }

    private boolean wished(Way way) {
        return left.getOrDefault(way.id(), 0) > 0;
    }

    /** Ob irgendein Organ das gerade gebrauchen kann. */
    public boolean accepts(ItemStack stack) {
        return accepted.containsKey(stack.getItem()) || wanted(stack) > 0;
    }

    /** Wie viel von einem Eintrag nach draußen darf. */
    public int spare(Stock.Entry entry) {
        Boolean auto = accepted.get(entry.item.getItem());
        int free = auto == null ? entry.made : auto ? 0 : Math.min(entry.made, Math.max(0, entry.count - WorkMath.RESERVE));
        return Math.min(free, Math.max(0, entry.count - keep.getOrDefault(entry.item.getItem(), 0)));
    }

    public int insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !accepts(stack)) {
            return 0;
        }
        int n = Math.min(stack.getCount(), stock.space(stack, itemCap(), WorkMath.KINDS_IN));
        if (!accepted.containsKey(stack.getItem())) {
            n = Math.min(n, wanted(stack));
        }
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
        double pace = WorkConfig.speed() * Growth.pace(growth.spent(Growth.Branch.PACE));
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
            cell.charge = Math.min(cell.charge + cell.speed * pace / 20, Math.max(cell.wanted, cell.speed * pace / 10));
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
        cell.missingKey = "";
        for (int i = 0; i < orders.list.size(); i++) {
            Orders.Order order = orders.list.get(i);
            if (order.recipe == null) {
                continue;
            }
            // Was im Topf ist zuerst, damit Angefangenes fertig wird.
            for (String juice : List.copyOf(order.pot.keySet())) {
                Way best = null;
                for (Way way : useful.getOrDefault(juice, List.of())) {
                    if (way.organ() == cell.organ && way.allowed(cell.neighbours) && (best == null || way.rank() > best.rank()) && possible(cell, way, order) > 0) {
                        best = way;
                    }
                }
                if (best != null) {
                    return work(cell, best, possible(cell, best, order), 1, order);
                }
            }
            for (Way way : order.left > 0 && order.recipe.promise().organ() == cell.organ ? order.recipe.routes() : List.<Way>of()) {
                if (way.allowed(cell.neighbours) && (!way.makes().isEmpty() || way.juices().keySet().stream().anyMatch(useful::containsKey))) {
                    int times = order.recipe.times(way);
                    int possible = possible(cell, way, order) / times;
                    if (possible > 0) {
                        return work(cell, way, possible, times, order);
                    }
                }
            }
        }
        List<Way> tasks = new ArrayList<>();
        for (Ways.Program program : cell.programs) {
            if (!program.byItem.isEmpty()) {
                for (Stock.Entry entry : stock.entries) {
                    Way way = best(program.of(entry.item.getItem()), cell.neighbours);
                    if (way != null && !tasks.contains(way) && (!cell.lent.contains(program.id) || wished(way))) {
                        tasks.add(way);
                    }
                }
            }
            if (!program.byJuice.isEmpty()) {
                for (String juice : juices.keySet()) {
                    Way way = best(program.of(juice), cell.neighbours);
                    if (way != null && (!cell.lent.contains(program.id) || wished(way))) {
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
            cell.missingKey = "";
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

    private void blocked(Cell cell, Status status, @Nullable Guide.Goal missing) {
        if (status.ordinal() > cell.status.ordinal()) {
            cell.status = status;
            cell.missing = missing == null ? null : missing.name();
            cell.missingKey = missing == null ? "" : missing.key();
        }
    }

    /** Macht von {@code possible} Portionen so viele, wie das Organ schafft. Jede braucht {@code times} Vorgänge. */
    private boolean work(Cell cell, Way way, int possible, int times, Orders.Order order) {
        cell.status = Status.WORKING;
        cell.missing = null;
        cell.missingKey = "";
        double work = way.work() * times;
        int n = (int) Math.min(possible, cell.charge / work + 1e-6);
        if (n == 0) {
            cell.wanted = work;
            cell.busy = Math.max(cell.busy, 5);
            return false;
        }
        if (!way.items().isEmpty()) {
            order.left -= n;
        }
        finish(cell, way, n * times, order);
        return true;
    }

    /** Wie oft der Vorgang für diesen Auftrag geht. Saft aus dem Topf gehört dem Auftrag, alles andere kommt aus dem Haus. */
    private int possible(Cell cell, Way way, Orders.Order order) {
        long n = way.items().isEmpty() ? 1 << 18 : order.left * order.recipe.times(way);
        String own = way.items().isEmpty() ? way.mainJuice() : null;
        for (Map.Entry<String, Integer> drink : way.drinks().entrySet()) {
            boolean mine = drink.getKey().equals(own);
            int here = (mine ? order.pot.getOrDefault(own, 0) : juice(drink.getKey())) / drink.getValue();
            if (here == 0) {
                if (!mine) {
                    blocked(cell, Status.MISSING, Guide.Goal.of(drink.getKey()));
                }
                return 0;
            }
            n = Math.min(n, here);
        }
        double cost = price(way);
        if (cost > 0) {
            n = (long) Math.min(n, energy / cost);
            if (n == 0) {
                blocked(cell, Status.ENERGY, null);
            }
        }
        return (int) Math.min(n, 1 << 18);
    }

    private void finish(Cell cell, Way way, int n, Orders.Order order) {
        cell.charge -= n * way.work();
        energy = Math.max(0, energy - (long) Math.ceil(price(way) * n));
        String own = way.items().isEmpty() ? way.mainJuice() : null;
        way.drinks().forEach((juice, amount) -> (juice.equals(own) ? order.pot : juices).computeIfPresent(juice, (k, v) -> v - amount * n <= 0 ? null : v - amount * n));
        way.juices().forEach((juice, amount) -> {
            if (useful.containsKey(juice)) {
                order.pot.merge(juice, amount * n, Integer::sum);
            } else {
                vented |= pour(juice, amount * n, false) < amount * n;
            }
        });
        for (ItemStack made : way.makes()) {
            orders.out.add(made, made.getCount() * n + extra(way, made.getCount() * n), true);
        }
        if (order.left == 0) {
            // Ein Rest, der für nichts mehr reicht, geht ins Haus.
            order.pot.entrySet().removeIf(rest -> {
                boolean small = useful.getOrDefault(rest.getKey(), List.of()).stream().allMatch(next -> next.drinks().get(rest.getKey()) > rest.getValue());
                if (small && useful.containsKey(rest.getKey())) {
                    pour(rest.getKey(), rest.getValue(), false);
                    return true;
                }
                return false;
            });
            if (order.pot.isEmpty()) {
                orders.list.remove(order);
            }
        }
        stock.version++;
        if (listener != null) {
            listener.accept(way);
        }
    }

    private int possible(Cell cell, Way way) {
        boolean wished = wished(way);
        int n = cell.lent.contains(way.program()) ? left.getOrDefault(way.id(), 0) : Integer.MAX_VALUE;
        for (int i = 0; i < way.items().size(); i++) {
            Way.Need need = way.items().get(i);
            int here = Math.max(0, stock.count(need.ingredient()) - (wished ? 0 : kept(need.ingredient()))) / need.count();
            if (here == 0) {
                // Ein halbes erstes Stück ist kein Mangel, sondern nur ein Rest.
                if (i > 0) {
                    blocked(cell, Status.MISSING, Guide.Goal.of(need.ingredient().getItems()[0]));
                }
                return 0;
            }
            n = Math.min(n, here);
        }
        for (Map.Entry<String, Integer> drink : way.drinks().entrySet()) {
            int spare = way.auto() && reserved.contains(drink.getKey()) ? WorkMath.JUICE_RESERVE : 0;
            spare = Math.max(spare, wished ? 0 : keepJuices.getOrDefault(drink.getKey(), 0));
            int here = Math.max(0, juice(drink.getKey()) - spare) / drink.getValue();
            if (here == 0) {
                if (!way.items().isEmpty() || !drink.getKey().equals(way.mainJuice())) {
                    blocked(cell, Status.MISSING, Guide.Goal.of(drink.getKey()));
                }
                return 0;
            }
            n = Math.min(n, here);
        }
        for (ItemStack made : way.makes()) {
            int space = stock.space(made, itemCap(), WorkMath.KINDS) / made.getCount();
            if (space == 0) {
                blocked(cell, Status.FULL, Guide.Goal.of(made));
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
            blocked(cell, Status.FULL, Guide.Goal.of(way.juices().keySet().iterator().next()));
            return 0;
        }
        n = Math.min(n, most);
        if (cell.organ == Organ.ARMS) {
            n = Math.min(n, 1);
        }
        double cost = price(way);
        if (cost > 0) {
            n = (int) Math.min(n, energy / cost);
            if (n == 0) {
                blocked(cell, Status.ENERGY, null);
            }
        }
        return n;
    }

    /** Was ein Vorgang in diesem Haus kostet. */
    private double price(Way way) {
        return cost(way) * Growth.thrift(growth.spent(Growth.Branch.HOUSE));
    }

    /** Was die Ausbeute an ganzen Stücken dazugibt. Der Rest zählt beim nächsten Mal mit. */
    private int extra(Way way, int count) {
        int level = growth.spent(Growth.Branch.YIELD);
        double bonus = level == 0 ? 0 : switch (way.gain()) {
            case NONE -> 0;
            case ORE -> Growth.oreYield(level);
            case FULL -> Growth.yield(level);
        };
        if (bonus == 0) {
            return 0;
        }
        double sum = rests.getOrDefault(way.id(), 0.0) + count * bonus;
        int whole = (int) (sum + 1e-9);
        rests.put(way.id(), sum - whole);
        return whole;
    }

    public static double cost(Way way) {
        return way.work() * WorkConfig.energy();
    }

    private void finish(Cell cell, Way way, int n) {
        cell.charge -= n * way.work();
        energy = Math.max(0, energy - (long) Math.ceil(price(way) * n));
        for (Way.Need need : way.items()) {
            stock.take(need.ingredient(), need.count() * n);
        }
        way.drinks().forEach((juice, amount) -> juices.computeIfPresent(juice, (k, v) -> v - amount * n <= 0 ? null : v - amount * n));
        for (ItemStack made : way.makes()) {
            stock.add(made, made.getCount() * n + extra(way, made.getCount() * n), true);
        }
        way.juices().forEach((juice, amount) -> {
            int kept = pour(juice, amount * n, false);
            vented |= kept < amount * n;
        });
        stock.version++;
        if (wished(way)) {
            left.merge(way.id(), -n, Integer::sum);
            for (Way.Need need : way.items()) {
                int used = need.count() * n;
                wanted.stream().filter(line -> line.ingredient.equals(need.ingredient())).forEach(line -> line.need -= used);
                for (ItemStack stack : need.ingredient().getItems()) {
                    keep.computeIfPresent(stack.getItem(), (k, v) -> Math.max(0, v - used));
                }
            }
        }
        if (cell.organ == Organ.ARMS && once != null && !cell.lent.contains(way.program())) {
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
