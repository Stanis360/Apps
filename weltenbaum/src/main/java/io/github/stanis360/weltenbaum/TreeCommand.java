package io.github.stanis360.weltenbaum;

import com.mojang.brigadier.CommandDispatcher;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import io.github.stanis360.weltenbaum.block.TreeIndex;
import io.github.stanis360.weltenbaum.data.FruitLoot;
import io.github.stanis360.weltenbaum.item.ScionItem;
import io.github.stanis360.weltenbaum.logic.Sort;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** {@code /weltenbaum fertig} lässt den nächsten Baum sofort auswachsen, {@code /weltenbaum inhalt} listet, was die Früchte in diesem Pack liefern. */
final class TreeCommand {
    private TreeCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("weltenbaum").requires(source -> source.hasPermission(2))
                .then(Commands.literal("fertig").executes(context -> {
                    CommandSourceStack source = context.getSource();
                    HeartBlockEntity heart = TreeIndex.nearest(source.getLevel(), BlockPos.containing(source.getPosition()), 96);
                    if (heart == null) {
                        source.sendFailure(Component.translatable("message.weltenbaum.no_tree"));
                        return 0;
                    }
                    heart.finishNow(source.getLevel());
                    source.sendSuccess(() -> Component.translatable("message.weltenbaum.finished"), false);
                    return 1;
                }))
                .then(Commands.literal("inhalt").executes(context -> {
                    for (Sort sort : Sort.values()) {
                        MutableComponent line = ScionItem.sortName(sort).copy().append(": ");
                        String separator = "";
                        for (FruitLoot.Resolved drop : FruitLoot.INSTANCE.drops(sort)) {
                            line.append(separator + String.format(Locale.ROOT, "%.2f ", drop.average())).append(drop.item().getDescription());
                            separator = ", ";
                        }
                        context.getSource().sendSuccess(() -> line, false);
                    }
                    return Sort.values().length;
                })));
    }
}
