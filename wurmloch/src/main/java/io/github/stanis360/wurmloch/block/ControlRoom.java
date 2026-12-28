package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import io.github.stanis360.wurmloch.data.PressRecipe;
import io.github.stanis360.wurmloch.data.Stock;
import io.github.stanis360.wurmloch.net.OverviewPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;

/** Zeigt alle geladenen Wurmloch-Maschinen, was steht und was für das nächste Ziel noch fehlt. */
public final class ControlRoom extends Machine {
    /** So viele Zeilen passen auf den Bildschirm in der Welt. */
    public static final int LINES = 5;
    private static final int MAX_ROWS = 256;

    /** Kurzfassung für den Bildschirm in der Welt. */
    public record Summary(int running, int standing, long made, long used, int segments, int[] kinds, int[] states) {
        static final Summary EMPTY = new Summary(0, 0, 0, 0, 0, new int[0], new int[0]);

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("running", running);
            tag.putInt("standing", standing);
            tag.putLong("made", made);
            tag.putLong("used", used);
            tag.putInt("segments", segments);
            tag.putIntArray("kinds", kinds);
            tag.putIntArray("states", states);
            return tag;
        }

        static Summary load(CompoundTag tag) {
            return new Summary(tag.getInt("running"), tag.getInt("standing"), tag.getLong("made"), tag.getLong("used"), tag.getInt("segments"),
                    tag.getIntArray("kinds"), tag.getIntArray("states"));
        }
    }

    private Summary summary = Summary.EMPTY;

    ControlRoom(BlockPos pos, BlockState state) {
        super(Kind.CONTROL_ROOM, pos, state);
    }

    public Summary summary() {
        return summary;
    }

    /** Wofür sich die fehlenden Teile anzeigen lassen: acht Segmente, danach die Ziele nach dem Ende. */
    private static List<ItemLike> goals() {
        return Stream.<ItemLike>concat(ModContent.SEGMENTS.stream(), Stream.of(ModContent.ring(Kind.MAX_TIER), ModContent.MACHINES.get(Kind.WORLD_EXCAVATOR),
                ModContent.MACHINES.get(Kind.STAR_HEART))).toList();
    }

    @Override
    public List<Option> options() {
        return goals().stream().map(goal -> {
            ItemStack stack = new ItemStack(goal);
            return new Option(stack, stack.getHoverName(), Component.translatable("option.wurmloch.goal"), 1);
        }).toList();
    }

    @Override
    protected Status work() {
        if (level.getGameTime() % 20 == 0) {
            List<Machine> all = machines();
            List<Machine> first = all.stream().limit(LINES).toList();
            Summary before = summary;
            summary = new Summary((int) all.stream().filter(m -> !stands(m)).count(), (int) all.stream().filter(ControlRoom::stands).count(), flow(all, Kind.Power.MAKES), flow(all, Kind.Power.USES),
                    segments(all), first.stream().mapToInt(m -> m.kind.ordinal()).toArray(), first.stream().mapToInt(m -> m.status.ordinal()).toArray());
            if (!summary.save().equals(before.save())) {
                changed();
            }
        }
        return Status.RUNNING;
    }

    private static boolean stands(Machine machine) {
        return machine.status != Status.RUNNING && machine.status != Status.DONE;
    }

    private static long flow(List<Machine> all, Kind.Power power) {
        return all.stream().filter(m -> m.kind.power == power).mapToLong(m -> m.flow).sum();
    }

    private static int segments(List<Machine> all) {
        int mask = 0;
        for (Machine machine : all) {
            for (int i = 0; machine instanceof EternalWormhole hole && i < 8; i++) {
                mask |= hole.hasSegment(i) ? 1 << i : 0;
            }
        }
        return mask;
    }

    /** Was steht, kommt zuerst. */
    private List<Machine> machines() {
        return Machine.loaded().filter(m -> m.kind != Kind.CONTROL_ROOM && !m.isRemoved() && m.getLevel() != null && m.getLevel().getServer() == level.getServer())
                .sorted(Comparator.comparingInt((Machine m) -> !stands(m) ? 2 : m.status == Status.PAUSED ? 1 : 0).thenComparingInt(m -> m.kind.ordinal())
                        .thenComparingInt(m -> -m.tier).thenComparing(Machine::getBlockPos)).toList();
    }

    public OverviewPayload overview(int menu, Player viewer) {
        List<Machine> all = machines();
        List<OverviewPayload.Row> rows = all.stream().limit(MAX_ROWS).map(m -> new OverviewPayload.Row(m.kind.ordinal(), m.tier, m.status.ordinal(), m.needed(),
                m instanceof EternalWormhole hole && hole.isOpen(), m.getBlockPos(), m.getLevel().dimension().location())).toList();
        Stock stock = Stock.around(level, worldPosition, viewer);
        ItemStack goal = new ItemStack(goals().get(Math.clamp(choice, 0, goals().size() - 1)));
        List<OverviewPayload.Part> parts = new ArrayList<>();
        PressRecipe.of(level, Kind.SPACE_PRESS).filter(r -> r.result().is(goal.getItem())).findFirst().ifPresent(recipe -> recipe.ingredients().forEach(i -> {
            ItemStack[] shown = i.ingredient().getItems();
            parts.add(new OverviewPayload.Part(shown.length == 0 ? ItemStack.EMPTY : shown[0].copyWithCount(1), i.count(), stock.count(i.ingredient())));
        }));
        int mask = segments(all);
        for (int i = 0; i < ModContent.SEGMENTS.size(); i++) {
            mask |= stock.count(ModContent.SEGMENTS.get(i).get()) > 0 ? 1 << i : 0;
        }
        return new OverviewPayload(menu, rows, parts, mask, flow(all, Kind.Power.MAKES), flow(all, Kind.Power.USES), stock.connected());
    }

    @Override
    protected void saveShared(CompoundTag tag) {
        super.saveShared(tag);
        tag.put("summary", summary.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        summary = Summary.load(tag.getCompound("summary"));
    }
}
