package io.github.stanis360.ameisenstaat.block;

import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.craft.Blueprint;
import io.github.stanis360.ameisenstaat.craft.Job;
import io.github.stanis360.ameisenstaat.craft.Ovens;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Chamber;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Ein Arbeitsschritt des ganzen Volks. Lebt nur für diesen einen Schritt, damit keine Kiste veraltet. */
final class Labour {
    /** So viele Blöcke sieht sich eine Erntekammer pro Schritt an. */
    private static final int SCAN = 3000;
    private static final int CRAFT_ROUNDS = 8;

    private final NestBlockEntity nest;
    private final ServerLevel level;
    private final Store input;
    private final Store output;
    private final List<Depot> depots;
    private final Set<Item> undeliverable = new HashSet<>();

    Labour(NestBlockEntity nest, ServerLevel level) {
        this.nest = nest;
        this.level = level;
        input = nest.input();
        output = nest.output();
        depots = nest.depots().stream().filter(d -> d.store != null && d.mode != Depot.Mode.OFF).toList();
        depots.forEach(Depot::forgetContents);
    }

    /** Verteilt Arbeit an alle fertigen Kammern. */
    void work(Cell cell, double power) {
        if (cell.ants == 0) {
            cell.state = cell.priority == 0 ? Cell.State.PAUSED : Cell.State.NO_ANTS;
            return;
        }
        double gain = cell.ants * AntMath.rate(cell.chamber) * power;
        cell.work = Math.min(cell.work + gain, Math.max(2, gain * 3));
        switch (cell.chamber) {
            case SMELT -> smelt(cell);
            case CRAFT -> craft(cell);
            case SORT -> sort(cell);
            case GATHER -> gather(cell);
            case HARVEST -> harvest(cell);
            default -> { }
        }
    }

    // ---------------------------------------------------------------- Wege

    /**
     * Legt etwas ab: zuerst wo es ausdrücklich hingehört, dann zu gleichen Sachen, dann irgendwohin und zuletzt in
     * die Ausgabe des Nests. Gibt zurück, was nirgends Platz hat.
     */
    ItemStack deliver(ItemStack stack, boolean simulate) {
        ItemStack rest = toDepots(stack, simulate, null, true);
        return rest.isEmpty() ? rest : output.insert(rest, simulate);
    }

    private ItemStack toDepots(ItemStack stack, boolean simulate, @Nullable Depot except, boolean anywhere) {
        ItemStack rest = stack.copy();
        for (int round = 0; round < (anywhere ? 5 : 4) && !rest.isEmpty(); round++) {
            for (Depot depot : depots) {
                if (depot == except || !depot.mode.gives()) {
                    continue;
                }
                boolean fits = switch (round) {
                    case 0 -> depot.wants(rest);
                    case 1 -> depot.mode == Depot.Mode.GIVE && !depot.filtered() && depot.holds(rest);
                    case 2 -> depot.mode == Depot.Mode.BOTH && !depot.filtered() && depot.holds(rest);
                    case 3 -> depot.mode == Depot.Mode.GIVE && !depot.filtered();
                    default -> depot.mode == Depot.Mode.BOTH && !depot.filtered();
                };
                if (fits) {
                    int before = rest.getCount();
                    rest = depot.store.insert(rest, simulate);
                    if (!simulate && rest.getCount() < before) {
                        depot.remember(stack);
                    }
                    if (rest.isEmpty()) {
                        break;
                    }
                }
            }
        }
        return rest;
    }

    private boolean fits(ItemStack stack) {
        return stack.isEmpty() || deliver(stack, true).isEmpty();
    }

    /** Was fertig ist und keinen Platz mehr findet, fällt vor das Nest, statt zu verschwinden. */
    void deliverOrDrop(ItemStack stack) {
        ItemStack rest = deliver(stack, false);
        while (!rest.isEmpty()) {
            Block.popResourceFromFace(level, nest.getBlockPos(), nest.facing(), rest.split(rest.getMaxStackSize()));
        }
    }

    // ---------------------------------------------------------------- Futter

    void eat() {
        double limit = AntMath.foodLimit(nest.ants());
        if (nest.food() > limit * 0.5) {
            return;
        }
        List<Store> sources = new ArrayList<>(List.of(input));
        if (nest.food() < limit * AntMath.RESERVE) {
            // An die eigene Ernte gehen sie nur in der Not.
            sources.add(output);
        }
        depots.stream().filter(d -> d.mode.takes()).forEach(d -> sources.add(d.store));
        for (Store source : sources) {
            source.visit(stack -> {
                double value = neededForCrafting(stack) ? 0 : ModContent.snack(stack);
                int wanted = value <= 0 ? 0 : (int) Math.min(stack.getCount(), (limit * 0.6 - nest.food()) / value + 1);
                if (wanted > 0) {
                    nest.addFood(source.extract(stack.copy(), wanted, false) * value);
                }
                return nest.food() < limit * 0.6;
            });
        }
    }

    /** Zucker für den Kuchen fressen sie nicht weg. */
    private boolean neededForCrafting(ItemStack stack) {
        return nest.cells().stream().anyMatch(cell -> cell.chamber == Chamber.CRAFT && cell.lists(stack));
    }

    // ---------------------------------------------------------------- Schmelzen

    @Nullable
    private Ovens.Melt accepts(Cell cell, ItemStack stack, boolean ownChest) {
        boolean listed = cell.lists(stack);
        boolean wanted = cell.mode == Cell.SmeltMode.ORES ? listed || stack.is(ModContent.ORES)
                // In gemeinsamen Kisten liegt auch Fertiges, das soll nicht gleich noch einmal in die Glut.
                : !listed && !stack.isDamageableItem() && !(ownChest && nest.madeHere(stack));
        return wanted ? Ovens.of(level, stack) : null;
    }

    private void smelt(Cell cell) {
        spendOnJobs(cell, true);
        boolean[] found = new boolean[2];
        smeltFrom(cell, input, null, false, found);
        // Gesammeltes Erz liegt ohne Kiste in der Ausgabe, zusammen mit Fertigem.
        smeltFrom(cell, output, null, true, found);
        for (Depot depot : depots) {
            if (depot.mode.takes()) {
                smeltFrom(cell, depot.store, depot.mode == Depot.Mode.TAKE && depot.filtered() ? depot : null, depot.mode == Depot.Mode.BOTH, found);
            }
        }
        cell.state = found[0] ? found[1] ? Cell.State.FULL : Cell.State.WORKING : nest.hasJob(true) ? Cell.State.WORKING : Cell.State.NOTHING_TO_DO;
    }

    /** {@code shared} heißt, dass hier auch Fertiges liegt. {@code found}: es gab etwas, es fehlte Platz. */
    private void smeltFrom(Cell cell, Store source, @Nullable Depot only, boolean shared, boolean[] found) {
        source.visit(stack -> {
            if (only != null && !only.wants(stack)) {
                return true;
            }
            Ovens.Melt melt = accepts(cell, stack, shared);
            if (melt == null) {
                return true;
            }
            found[0] = true;
            int amount = (int) Math.min(stack.getCount(), cell.work / melt.effort());
            if (amount == 0) {
                return false;
            }
            ItemStack made = melt.result().copyWithCount(amount * melt.result().getCount());
            int homeless = deliver(made, true).getCount();
            amount -= (homeless + melt.result().getCount() - 1) / melt.result().getCount();
            if (amount <= 0) {
                found[1] = true;
                return true;
            }
            int taken = source.extract(stack.copy(), amount, false);
            if (taken > 0) {
                cell.work -= taken * melt.effort();
                ItemStack done = melt.result().copyWithCount(taken * melt.result().getCount());
                cell.last = done.copyWithCount(1);
                nest.made(done, taken);
                nest.award("first_smelt");
                deliverOrDrop(done);
            }
            return cell.work >= 0.05;
        });
    }

    // ---------------------------------------------------------------- Bauen

    private List<Store> allStores() {
        List<Store> all = new ArrayList<>(List.of(input, output));
        depots.forEach(d -> all.add(d.store));
        return all;
    }

    private static long count(List<Store> stores, ItemStack like) {
        long[] sum = {0};
        for (Store store : stores) {
            store.visit(stack -> {
                if (ItemStack.isSameItemSameComponents(stack, like)) {
                    sum[0] += stack.getCount();
                }
                return true;
            });
        }
        return sum[0];
    }

    private void craft(Cell cell) {
        spendOnJobs(cell, false);
        Blueprint plan = nest.blueprint(cell);
        if (plan == null) {
            cell.state = nest.hasJob(false) ? Cell.State.WORKING : Cell.State.NO_RECIPE;
            return;
        }
        List<Store> stores = allStores();
        boolean any = false;
        for (int round = 0; round < CRAFT_ROUNDS && cell.work >= 1; round++) {
            int limit = (int) cell.work;
            if (cell.keep > 0) {
                long missing = cell.keep - count(stores, cell.result);
                if (missing <= 0) {
                    if (!any) {
                        cell.state = Cell.State.NOTHING_TO_DO;
                    }
                    return;
                }
                limit = (int) Math.min(limit, (missing + cell.result.getCount() - 1) / cell.result.getCount());
            }
            int made = craftBatch(cell, plan, stores, limit);
            if (made <= 0) {
                if (!any) {
                    cell.state = made < 0 ? Cell.State.FULL : Cell.State.NOTHING_TO_DO;
                }
                return;
            }
            any = true;
            cell.work -= made;
            cell.state = Cell.State.WORKING;
        }
    }

    /** Wie oft das Rezept in einem Rutsch ging, 0 ohne Material, -1 ohne Platz. */
    private int craftBatch(Cell cell, Blueprint plan, List<Store> stores, int limit) {
        ItemStack[] grid = new ItemStack[Cell.LIST];
        // Sorte und wie oft sie je Rezept gebraucht wird. Ein Rezept hat höchstens neun, eine Liste reicht.
        List<ItemStack> kinds = new ArrayList<>();
        List<Integer> uses = new ArrayList<>();
        Map<Integer, Long> have = new HashMap<>();
        for (int i = 0; i < grid.length; i++) {
            grid[i] = ItemStack.EMPTY;
            var field = plan.fields().get(i);
            if (field.isEmpty()) {
                continue;
            }
            ItemStack chosen = null;
            for (int k = 0; k < kinds.size() && chosen == null; k++) {
                if (field.test(kinds.get(k)) && have.get(k) > uses.get(k)) {
                    uses.set(k, uses.get(k) + 1);
                    chosen = kinds.get(k);
                }
            }
            if (chosen == null) {
                ItemStack fresh = find(stores, field::test, plan.pattern()[i], kinds);
                if (fresh == null) {
                    return 0;
                }
                kinds.add(fresh);
                uses.add(1);
                have.put(kinds.size() - 1, count(stores, fresh));
                chosen = fresh;
            }
            grid[i] = chosen;
        }
        ItemStack result = plan.assemble(level, grid);
        if (result.isEmpty()) {
            return 0;
        }
        int times = limit;
        for (int k = 0; k < kinds.size(); k++) {
            times = (int) Math.min(times, have.get(k) / uses.get(k));
        }
        times = Math.min(times, 1_000_000 / result.getCount());
        if (times <= 0) {
            return 0;
        }
        int homeless = deliver(result.copyWithCount(result.getCount() * times), true).getCount();
        times -= (homeless + result.getCount() - 1) / result.getCount();
        if (times <= 0) {
            return -1;
        }
        List<ItemStack> taken = new ArrayList<>();
        for (int k = 0; k < kinds.size(); k++) {
            int open = uses.get(k) * times;
            for (Store store : stores) {
                open -= open > 0 ? store.extract(kinds.get(k), open, false) : 0;
            }
            int got = uses.get(k) * times - open;
            if (got > 0) {
                taken.add(kinds.get(k).copyWithCount(got));
            }
            if (open > 0) {
                // Eine Kiste hat mehr gezeigt, als sie hergibt. Alles zurück, nichts darf verloren gehen.
                taken.forEach(this::deliverOrDrop);
                return 0;
            }
        }
        for (ItemStack remain : plan.remains(grid)) {
            if (!remain.isEmpty()) {
                deliverOrDrop(remain.copyWithCount(remain.getCount() * times));
            }
        }
        ItemStack done = result.copyWithCount(result.getCount() * times);
        cell.last = done.copyWithCount(1);
        nest.made(done, times);
        nest.award("first_craft");
        deliverOrDrop(done);
        return times;
    }

    /** Sucht eine Zutat, am liebsten genau die ausgelegte. */
    @Nullable
    private static ItemStack find(List<Store> stores, java.util.function.Predicate<ItemStack> test, ItemStack favourite, List<ItemStack> known) {
        ItemStack[] best = new ItemStack[1];
        for (Store store : stores) {
            store.visit(stack -> {
                if (test.test(stack) && known.stream().noneMatch(k -> ItemStack.isSameItemSameComponents(k, stack))
                        && (best[0] == null || stack.is(favourite.getItem()) && !best[0].is(favourite.getItem()))) {
                    best[0] = stack.copyWithCount(1);
                }
                return best[0] == null || !best[0].is(favourite.getItem());
            });
        }
        return best[0];
    }

    // ---------------------------------------------------------------- Aufträge aus dem ME-Netz

    private void spendOnJobs(Cell cell, boolean smelting) {
        for (Job job : nest.jobs()) {
            if (job.smelting == smelting && job.left > 0 && cell.work > 0) {
                double spent = Math.min(cell.work, job.left);
                cell.work -= spent;
                job.left -= spent;
                if (!job.outputs.isEmpty()) {
                    cell.last = job.outputs.getFirst().copyWithCount(1);
                }
            }
        }
    }

    void finishJobs() {
        nest.jobs().removeIf(job -> job.left <= 1e-6 && giveBack(job));
    }

    private boolean giveBack(Job job) {
        if (!level.isLoaded(job.from)) {
            return false;
        }
        IItemHandler target = level.getCapability(Capabilities.ItemHandler.BLOCK, job.from, job.side);
        for (int i = job.outputs.size() - 1; i >= 0; i--) {
            ItemStack stack = job.outputs.get(i);
            ItemStack rest = target == null ? deliver(stack, false) : ItemHandlerHelper.insertItem(target, stack.copy(), false);
            nest.made(stack, stack.getCount() - rest.getCount());
            if (rest.isEmpty()) {
                job.outputs.remove(i);
            } else {
                job.outputs.set(i, rest.copy());
            }
        }
        return job.outputs.isEmpty();
    }

    // ---------------------------------------------------------------- Sortieren

    /** Ob eine Schmelzkammer das hier noch haben will. */
    private boolean wantedForSmelting(ItemStack stack, boolean ownChest) {
        for (Cell cell : nest.cells()) {
            if (cell.chamber == Chamber.SMELT && cell.ants > 0 && accepts(cell, stack, ownChest) != null) {
                return true;
            }
        }
        return false;
    }

    private void sort(Cell cell) {
        boolean[] did = new boolean[2];
        List<Depot> places = new ArrayList<>();
        places.add(null);
        depots.stream().filter(d -> d.mode == Depot.Mode.TAKE).forEach(places::add);
        for (Depot place : places) {
            Store source = place == null ? input : place.store;
            source.visit(stack -> {
                if (cell.work < 1) {
                    return false;
                }
                if (undeliverable.contains(stack.getItem()) || !cell.listEmpty() && !cell.lists(stack)
                        || place != null && place.filtered() && !place.wants(stack) || wantedForSmelting(stack, false)) {
                    return true;
                }
                ItemStack part = stack.copyWithCount((int) Math.min(stack.getCount(), cell.work));
                int fits = part.getCount() - toDepots(part, true, place, true).getCount();
                if (fits <= 0) {
                    undeliverable.add(stack.getItem());
                    did[1] = true;
                    return true;
                }
                int taken = source.extract(part, fits, false);
                if (taken > 0) {
                    ItemStack rest = toDepots(part.copyWithCount(taken), false, place, true);
                    if (!rest.isEmpty()) {
                        deliverOrDrop(rest);
                    }
                    cell.work -= taken;
                    cell.last = part.copyWithCount(1);
                    nest.carried(taken);
                    did[0] = true;
                }
                return true;
            });
        }
        cell.state = did[0] ? Cell.State.WORKING : did[1] ? Cell.State.FULL : Cell.State.NOTHING_TO_DO;
    }

    // ---------------------------------------------------------------- Draußen, ohne dass jemand das Glas verlässt

    private void gather(Cell cell) {
        int range = AntMath.range(cell.level);
        cell.state = Cell.State.NOTHING_TO_DO;
        AABB area = new AABB(nest.getBlockPos()).inflate(range, 8, range);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, area, e -> e.isAlive() && !e.hasPickUpDelay()
                && !e.getPersistentData().getBoolean("PreventRemoteMovement"))) {
            if (cell.work < 1) {
                break;
            }
            ItemStack stack = entity.getItem();
            if (!cell.listEmpty() && !cell.lists(stack)) {
                continue;
            }
            ItemStack part = stack.copyWithCount((int) Math.min(stack.getCount(), cell.work));
            int moved = part.getCount() - deliver(part, false).getCount();
            if (moved == 0) {
                cell.state = Cell.State.FULL;
                continue;
            }
            cell.work -= moved;
            cell.last = part.copyWithCount(1);
            cell.state = Cell.State.WORKING;
            nest.carried(moved);
            puff(entity.getX(), entity.getY() + 0.2, entity.getZ());
            if (moved == stack.getCount()) {
                entity.discard();
            } else {
                entity.setItem(stack.copyWithCount(stack.getCount() - moved));
            }
        }
    }

    private void puff(double x, double y, double z) {
        level.sendParticles(ParticleTypes.POOF, x, y, z, 2, 0.1, 0.05, 0.1, 0.01);
    }

    private void harvest(Cell cell) {
        if (cell.work < 1) {
            return;
        }
        int range = AntMath.range(cell.level);
        int side = 2 * range + 1;
        BlockPos center = nest.getBlockPos();
        int low = center.getY() + nest.bottom() - 4;
        int height = nest.top() - nest.bottom() + 8;
        int volume = side * side * height;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean did = false;
        boolean full = false;
        for (int i = 0; i < Math.min(SCAN, volume) && cell.work >= 1; i++) {
            cell.cursor = (cell.cursor + 1) % volume;
            int at = cell.cursor;
            pos.set(center.getX() - range + at % side, low + at / (side * side), center.getZ() - range + at / side % side);
            if (at % side == 0 && !level.isLoaded(pos) || level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !ripe(state, pos)) {
                continue;
            }
            if (cut(cell, state, pos.immutable())) {
                cell.work -= 1;
                did = true;
            } else {
                full = true;
            }
        }
        if (did || full) {
            cell.state = full ? Cell.State.FULL : Cell.State.WORKING;
            nest.lastHarvest(level.getGameTime());
        } else if (level.getGameTime() - nest.lastHarvest() > 600) {
            cell.state = Cell.State.NOTHING_TO_DO;
        }
    }

    private boolean ripe(BlockState state, BlockPos pos) {
        Block block = state.getBlock();
        if (state.is(ModContent.NO_HARVEST)) {
            return false;
        }
        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        if (isColumn(block)) {
            return level.getBlockState(pos.below()).is(block) && !level.getBlockState(pos.below(2)).is(block);
        }
        if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState stem = level.getBlockState(pos.relative(side));
                if (stem.getBlock() instanceof AttachedStemBlock && stem.getValue(AttachedStemBlock.FACING) == side.getOpposite()) {
                    return true;
                }
            }
            return false;
        }
        IntegerProperty age = age(state);
        return age != null && state.getValue(age) == max(age);
    }

    private static boolean isColumn(Block block) {
        return block instanceof SugarCaneBlock || block instanceof CactusBlock || block instanceof BambooStalkBlock;
    }

    /** Alles, was nach dem Ernten von vorne wächst, auch aus anderen Mods. */
    @Nullable
    private static IntegerProperty age(BlockState state) {
        Block block = state.getBlock();
        boolean plant = block instanceof BushBlock && !(block instanceof SaplingBlock) && !(block instanceof StemBlock)
                && !(block instanceof AttachedStemBlock) && !(block instanceof DoublePlantBlock) || block instanceof CocoaBlock || state.is(BlockTags.CROPS)
                && !(block instanceof StemBlock) && !(block instanceof AttachedStemBlock) && !(block instanceof DoublePlantBlock);
        if (plant) {
            for (Property<?> property : state.getProperties()) {
                if (property instanceof IntegerProperty number && property.getName().equals("age")) {
                    return number;
                }
            }
        }
        return null;
    }

    private static int max(IntegerProperty property) {
        return property.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
    }

    private boolean cut(Cell cell, BlockState state, BlockPos pos) {
        Block block = state.getBlock();
        BlockPos top = pos;
        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, pos, null));
        if (isColumn(block)) {
            while (level.getBlockState(top.above()).is(block)) {
                top = top.above();
                drops.addAll(Block.getDrops(level.getBlockState(top), level, top, null));
            }
        }
        BlockState next = Blocks.AIR.defaultBlockState();
        if (!isColumn(block) && !state.is(Blocks.MELON) && !state.is(Blocks.PUMPKIN)) {
            IntegerProperty age = block instanceof CropBlock crop ? null : age(state);
            next = block instanceof CropBlock crop ? crop.getStateForAge(0)
                    : state.setValue(age, block instanceof SweetBerryBushBlock || block.getClass().getSuperclass() == SweetBerryBushBlock.class ? 1 : 0);
            if (!(block instanceof SweetBerryBushBlock)) {
                // Ein Samen bleibt zum Nachpflanzen da.
                for (ItemStack drop : drops) {
                    if (drop.getItem() instanceof BlockItem seed && seed.getBlock() == block) {
                        drop.shrink(1);
                        break;
                    }
                }
            }
        }
        drops.removeIf(ItemStack::isEmpty);
        if (!drops.stream().allMatch(this::fits)) {
            return false;
        }
        for (BlockPos p = top; p.getY() > pos.getY(); p = p.below()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.setBlock(pos, next, Block.UPDATE_ALL);
        if (!drops.isEmpty()) {
            cell.last = drops.getFirst().copyWithCount(1);
        }
        nest.harvested();
        puff(pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5);
        drops.forEach(this::deliverOrDrop);
        return true;
    }
}
