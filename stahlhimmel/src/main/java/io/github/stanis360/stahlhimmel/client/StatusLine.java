package io.github.stanis360.stahlhimmel.client;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.block.Machine;
import io.github.stanis360.stahlhimmel.block.Status;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/** Der Satz zum Zustand einer Maschine, umbrochen für den Hinweis beim Anschauen. */
public final class StatusLine {
    private StatusLine() {}

    public static List<Component> of(Machine machine) {
        Status status = machine.status();
        if (machine.kind == Kind.CONTROL_ROOM || machine.kind == Kind.WELL) {
            return List.of();
        }
        int color = switch (status) {
            case RUNNING, CHARGING -> Look.GOOD;
            case IDLE, PAUSED -> Look.SOFT;
            default -> Look.BAD;
        } & 0xFFFFFF;
        List<Component> lines = new ArrayList<>();
        Component text = Look.status(machine.kind, status, machine.needed(), machine.missingItem(), machine.missingFluid(), machine.tier());
        for (FormattedText line : Minecraft.getInstance().font.getSplitter().splitLines(text, 200, Style.EMPTY)) {
            lines.add(Component.literal(line.getString()).withColor(color));
        }
        return lines;
    }
}
