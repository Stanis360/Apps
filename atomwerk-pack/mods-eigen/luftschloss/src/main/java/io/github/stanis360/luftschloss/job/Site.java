package io.github.stanis360.luftschloss.job;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.plan.Finish;
import io.github.stanis360.luftschloss.plan.Plan;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

/** Eine Baustelle. Merkt sich, was vorher da war, damit alles rückgängig gemacht werden kann. */
final class Site {
    private static final int UNTOUCHED = -1;
    private static final int FOUNDATION_DEPTH = 8;
    /** Seit 1 hat der Plan Lampen und Betonmuster. */
    private static final int FORMAT = 1;
    /** Ohne Nachbar-Updates, sonst fallen Türen und Laternen ab, bevor ihr Halt steht. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    final UUID owner;
    final GlobalPos origin;
    final boolean paid;
    final int hash;
    private final Plan plan;
    private final Rotation rotation;
    @Nullable
    private final GlobalPos link;
    /** Fundament bis zum Boden, hängt von der Welt ab und wird deshalb gespeichert. */
    private final long[] foundation;
    private final List<Model.Cell> cells;
    private final int[] old;
    private final List<BlockState> palette = new ArrayList<>();
    private final Map<BlockState, Integer> paletteIndex = new HashMap<>();
    private final IntArrayList waiting = new IntArrayList();
    private int index;
    private boolean undoing;
    private int retry;
    private int reminder;

    Site(UUID owner, GlobalPos origin, Rotation rotation, Plan plan, boolean paid, @Nullable GlobalPos link, long[] foundation) {
        this.owner = owner;
        this.origin = origin;
        this.rotation = rotation;
        this.plan = plan;
        this.paid = paid;
        this.link = link;
        this.foundation = foundation;
        cells = new ArrayList<>();
        Model model = Model.of(plan);
        int sum = 1;
        for (long key : foundation) {
            BlockPos pos = BlockPos.of(key);
            BlockState above = model.blocks.get(BlockPos.asLong(pos.getX(), 0, pos.getZ()));
            BlockState ground = model.blocks.get(BlockPos.asLong(pos.getX(), -1, pos.getZ()));
            BlockState state = ground != null && !ground.isAir() ? Blocks.DIRT.defaultBlockState() : above == null ? Blocks.COBBLESTONE.defaultBlockState() : above;
            cells.add(place(pos, state.isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                    ? state : plan.style().plinth.full().defaultBlockState()));
        }
        for (Model.Cell cell : model.buildOrder()) {
            cells.add(place(cell.pos(), cell.state()));
            sum = sum * 31 + cell.pos().hashCode();
            sum = sum * 31 + BuiltInRegistries.BLOCK.getKey(cell.state().getBlock()).hashCode();
        }
        hash = sum;
        old = new int[cells.size()];
        java.util.Arrays.fill(old, UNTOUCHED);
    }

    private Model.Cell place(BlockPos local, BlockState state) {
        return new Model.Cell(origin.pos().offset(local.rotate(rotation)), Model.turn(state, rotation));
    }

    /** Füllt am Hang die Lücke zwischen Haus und Boden. In der Leere bleibt das Haus einfach schweben. */
    static long[] foundation(ServerLevel level, BlockPos origin, Rotation rotation, Plan plan) {
        Model model = Model.of(plan);
        Map<Long, Integer> lowest = new HashMap<>();
        for (var e : model.blocks.long2ObjectEntrySet()) {
            int y = BlockPos.getY(e.getLongKey());
            if (y <= 0 && !e.getValue().isAir() && e.getValue().getFluidState().isEmpty()) {
                lowest.merge(BlockPos.asLong(BlockPos.getX(e.getLongKey()), 0, BlockPos.getZ(e.getLongKey())), y, Math::min);
            }
        }
        List<Long> fill = new ArrayList<>();
        lowest.forEach((column, y) -> {
            List<Long> gap = new ArrayList<>();
            for (int i = 1; i <= FOUNDATION_DEPTH; i++) {
                BlockPos local = new BlockPos(BlockPos.getX(column), y - i, BlockPos.getZ(column));
                BlockPos pos = origin.offset(local.rotate(rotation));
                BlockState state = level.getBlockState(pos);
                if (state.isFaceSturdy(level, pos, Direction.UP)) {
                    fill.addAll(gap);
                    return;
                }
                gap.add(local.asLong());
            }
        });
        fill.sort(java.util.Comparator.<Long>comparingInt(BlockPos::getY).thenComparing(key -> key));
        return fill.stream().mapToLong(Long::longValue).toArray();
    }

    boolean undoing() {
        return undoing;
    }

    void undo() {
        undoing = true;
        waiting.clear();
        index = index >= cells.size() ? cells.size() - 1 : index;
    }

    /** @return true, wenn die Baustelle fertig ist */
    boolean tick(ServerPlayer player, ServerLevel level) {
        int budget = Math.max(4, cells.size() / (Luftschloss.BUILD_SECONDS.get() * 20) + 1);
        List<Source> sources = paid ? Source.of(player, link) : List.of();
        if (undoing) {
            while (budget > 0 && index >= 0) {
                budget -= revert(player, level, sources, index--) ? 1 : 0;
            }
            return index < 0;
        }
        Set<Item> missing = new HashSet<>();
        while (budget > 0 && index < cells.size()) {
            Result result = build(player, level, sources, index, missing);
            if (result == Result.MISSING) {
                waiting.add(index);
            }
            budget -= result == Result.SKIPPED ? 0 : 1;
            index++;
        }
        if (index < cells.size()) {
            return false;
        }
        if (!waiting.isEmpty() && ++retry >= 20) {
            retry = 0;
            // Fehlendes nachholen. Was schon einmal fehlte, wird in dieser Runde nicht erneut gesucht.
            IntArrayList still = new IntArrayList();
            int left = Math.max(200, budget * 20);
            for (int i = 0; i < waiting.size(); i++) {
                int cell = waiting.getInt(i);
                if (left <= 0) {
                    still.add(cell);
                    continue;
                }
                Result result = build(player, level, sources, cell, missing);
                if (result == Result.MISSING) {
                    still.add(cell);
                } else {
                    left--;
                }
            }
            waiting.clear();
            waiting.addAll(still);
            // Sofort und dann alle zehn Sekunden, sonst verdeckt die Meldung dauernd alles andere.
            if (!waiting.isEmpty() && reminder++ % 10 == 0) {
                player.displayClientMessage(missingText(), true);
            }
        }
        return waiting.isEmpty();
    }

    private Component missingText() {
        Map<Item, Integer> need = new LinkedHashMap<>();
        for (int i = 0; i < waiting.size(); i++) {
            need.merge(Model.material(cells.get(waiting.getInt(i)).state()), 1, Integer::sum);
        }
        MutableComponent list = Component.empty();
        List<Map.Entry<Item, Integer>> top = need.entrySet().stream().sorted(Map.Entry.<Item, Integer>comparingByValue().reversed()).limit(3).toList();
        for (int i = 0; i < top.size(); i++) {
            list.append(i == 0 ? "" : ", ").append(top.get(i).getValue() + "× ").append(top.get(i).getKey().getDescription());
        }
        return need.size() > 3 ? Component.translatable("luftschloss.missing_more", list, need.size() - 3) : Component.translatable("luftschloss.missing", list);
    }

    private enum Result { PLACED, SKIPPED, MISSING }

    private Result build(ServerPlayer player, ServerLevel level, List<Source> sources, int i, Set<Item> missing) {
        BlockPos pos = cells.get(i).pos();
        BlockState wanted = cells.get(i).state();
        if (level.isOutsideBuildHeight(pos) || !level.mayInteract(player, pos)) {
            return Result.SKIPPED;
        }
        BlockState now = level.getBlockState(pos);
        if (now == wanted || wanted.isAir() && now.isAir() || now.hasBlockEntity() || now.getDestroySpeed(level, pos) < 0) {
            return Result.SKIPPED;
        }
        if (!now.canBeReplaced() && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, now).isCanceled()) {
            return Result.SKIPPED;
        }
        Item cost = Items.AIR;
        if (paid && !wanted.isAir()) {
            Item first = Model.material(wanted);
            if (first != Items.AIR) {
                if (missing.contains(first)) {
                    return Result.MISSING;
                }
                BlockState paidFor = pay(sources, wanted, first);
                if (paidFor == null) {
                    missing.add(first);
                    return Result.MISSING;
                }
                wanted = paidFor;
                cost = Model.material(wanted);
            }
        }
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, wanted, FLAGS);
        if (!wanted.isAir() && EventHooks.onBlockPlace(player, before, Direction.UP)) {
            level.setBlock(pos, now, FLAGS);
            refund(player, sources, cost);
            return Result.SKIPPED;
        }
        old[i] = paletteIndex.computeIfAbsent(now, state -> {
            palette.add(state);
            return palette.size() - 1;
        });
        return Result.PLACED;
    }

    @Nullable
    private static BlockState pay(List<Source> sources, BlockState wanted, Item first) {
        for (Source source : sources) {
            if (source.take(first)) {
                return wanted;
            }
        }
        for (Block carved : Model.carved(wanted)) {
            for (Source source : sources) {
                if (source.take(carved.asItem())) {
                    return wanted;
                }
            }
        }
        for (Block other : Model.substitutes(wanted)) {
            for (Source source : sources) {
                if (source.take(other.asItem())) {
                    return other.withPropertiesOf(wanted);
                }
            }
        }
        return null;
    }

    private static void refund(ServerPlayer player, List<Source> sources, Item item) {
        if (item == Items.AIR || sources.isEmpty()) {
            return;
        }
        ItemStack rest = new ItemStack(item);
        for (Source source : sources) {
            rest = rest.isEmpty() ? rest : source.give(rest);
        }
        if (!rest.isEmpty()) {
            player.drop(rest, false);
        }
    }

    private boolean revert(ServerPlayer player, ServerLevel level, List<Source> sources, int i) {
        if (old[i] == UNTOUCHED) {
            return false;
        }
        Model.Cell cell = cells.get(i);
        BlockState now = level.getBlockState(cell.pos());
        // Was inzwischen umgebaut wurde, gehört dem Spieler und bleibt stehen
        if (now.is(cell.state().getBlock()) || now.isAir() && cell.state().isAir() || Model.substitutes(cell.state()).contains(now.getBlock())) {
            level.setBlock(cell.pos(), palette.get(old[i]), FLAGS);
            refund(player, sources, Model.material(now));
        }
        old[i] = UNTOUCHED;
        return true;
    }

    // ---------------------------------------------------------------- Speichern

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("format", FORMAT);
        tag.putUUID("owner", owner);
        tag.put("origin", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, origin).getOrThrow());
        tag.putInt("rotation", rotation.ordinal());
        tag.put("plan", Plan.CODEC.encodeStart(NbtOps.INSTANCE, plan).getOrThrow());
        tag.putBoolean("paid", paid);
        if (link != null) {
            tag.put("link", GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, link).getOrThrow());
        }
        tag.putLongArray("foundation", foundation);
        tag.putInt("hash", hash);
        tag.putInt("index", index);
        tag.putBoolean("undoing", undoing);
        tag.putIntArray("waiting", waiting.toIntArray());
        tag.putIntArray("old", old.clone());
        ListTag states = new ListTag();
        palette.forEach(state -> states.add(NbtUtils.writeBlockState(state)));
        tag.put("palette", states);
        return tag;
    }

    /** Liefert null, wenn die Mod inzwischen andere Gebäude erzeugt und die Aufzeichnung nicht mehr passt. */
    @Nullable
    static Site load(CompoundTag tag, HolderGetter<Block> blocks) {
        Plan plan = Plan.CODEC.parse(NbtOps.INSTANCE, tag.get("plan")).result().orElse(null);
        GlobalPos origin = GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("origin")).result().orElse(null);
        if (plan == null || origin == null) {
            return null;
        }
        if (tag.getInt("format") < FORMAT) {
            plan = plan.withFinish(Finish.CLASSIC);
        }
        GlobalPos link = tag.contains("link") ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("link")).result().orElse(null) : null;
        Site site = new Site(tag.getUUID("owner"), origin, Rotation.values()[tag.getInt("rotation") & 3], plan, tag.getBoolean("paid"), link, tag.getLongArray("foundation"));
        int[] saved = tag.getIntArray("old");
        if (site.hash != tag.getInt("hash") || saved.length != site.old.length) {
            return null;
        }
        System.arraycopy(saved, 0, site.old, 0, saved.length);
        for (Tag state : tag.getList("palette", Tag.TAG_COMPOUND)) {
            BlockState read = NbtUtils.readBlockState(blocks, (CompoundTag) state);
            site.paletteIndex.putIfAbsent(read, site.palette.size());
            site.palette.add(read);
        }
        site.index = tag.getInt("index");
        site.undoing = tag.getBoolean("undoing");
        site.waiting.addAll(IntArrayList.wrap(tag.getIntArray("waiting")));
        return site;
    }
}
