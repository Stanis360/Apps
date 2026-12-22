package io.github.stanis360.weltenbaum;

import com.mojang.brigadier.CommandDispatcher;
import io.github.stanis360.weltenbaum.block.HeartBlockEntity;
import io.github.stanis360.weltenbaum.block.TreeIndex;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** {@code /weltenbaum fertig} lässt den nächsten Baum sofort auswachsen, zum Ausprobieren im Kreativmodus. */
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
                })));
    }
}
