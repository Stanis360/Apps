package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.data.ProcessRecipe;
import io.github.stanis360.stahlhimmel.data.Recipes;
import io.github.stanis360.stahlhimmel.data.Stock;
import io.github.stanis360.stahlhimmel.menu.Overview;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;

/** Leitstand: zeigt alle geladenen Maschinen, welche steht und warum, und was für einen Kern noch fehlt. */
public final class ControlRoom extends Machine {
    private static final int MAX_ROWS = 512;

    ControlRoom(BlockPos pos, BlockState state) {
        super(Kind.CONTROL_ROOM, pos, state);
    }

    /** Wofür sich die fehlenden Teile anzeigen lassen. */
    private static List<ItemLike> goals() {
        return Stream.<ItemLike>concat(Stream.of("armor_segment", "great_drive", "mainframe").map(ModContent::simple), ModContent.CORES.stream()).toList();
    }

    @Override
    public List<Option> options() {
        return goals().stream().map(goal -> {
            ItemStack stack = new ItemStack(goal);
            return new Option(stack.getDescriptionId(), stack, stack.getHoverName(), Component.empty(), 1);
        }).toList();
    }

    @Override
    protected Status work() {
        return Status.RUNNING;
    }

    /** Alles, worum man sich kümmern muss. Volle Generatoren und Pausen gehören nicht dazu. */
    private static boolean stands(Machine machine) {
        return switch (machine.status) {
            case RUNNING, CHARGING, IDLE, PAUSED -> false;
            default -> true;
        };
    }

    private static long flow(List<Machine> all, Kind.Power power) {
        return all.stream().filter(m -> m.kind.power == power).mapToLong(m -> m.flow).sum();
    }

    /** Was steht, kommt zuerst. */
    private List<Machine> machines() {
        return Machine.loaded().filter(m -> m.kind != Kind.CONTROL_ROOM && m.kind != Kind.WELL && !m.isRemoved() && m.getLevel() != null && m.getLevel().getServer() == level.getServer())
                .sorted(Comparator.comparing((Machine m) -> !stands(m)).thenComparing(m -> m.status == Status.RUNNING).thenComparing(m -> m.kind)
                        .thenComparingInt(m -> -m.tier).thenComparing(Machine::getBlockPos)).toList();
    }

    public Overview overview(int menu, Player viewer) {
        List<Machine> all = machines();
        List<Overview.Row> rows = all.stream().limit(MAX_ROWS).map(m -> new Overview.Row(m.kind, m.tier, m.status, m.needed, m.missingItem, m.missingFluid, m.getBlockPos(),
                m.getLevel().dimension().location())).toList();
        Stock stock = Stock.around(level, worldPosition, viewer);
        ItemStack goal = options().get(choice()).icon();
        List<Overview.Part> parts = new ArrayList<>();
        Recipes.of(level, Kind.ASSEMBLY_HALL).stream().map(r -> r.value()).filter(r -> r.results().stream().anyMatch(s -> s.is(goal.getItem()))).findFirst()
                .map(ProcessRecipe::items).orElse(List.of()).forEach(i -> {
                    ItemStack[] shown = i.ingredient().getItems();
                    parts.add(new Overview.Part(shown.length == 0 ? ItemStack.EMPTY : shown[0].copyWithCount(1), i.count(), stock.count(i.ingredient())));
                });
        return new Overview(menu, rows, parts, (int) all.stream().filter(ControlRoom::stands).count(), all.size(), flow(all, Kind.Power.MAKES), flow(all, Kind.Power.USES));
    }
}
