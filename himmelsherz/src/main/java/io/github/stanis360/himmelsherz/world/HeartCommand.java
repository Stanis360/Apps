package io.github.stanis360.himmelsherz.world;

import com.mojang.brigadier.CommandDispatcher;
import io.github.stanis360.himmelsherz.block.PedestalBlockEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Zum Ausprobieren: {@code /himmelsherz fertig} erledigt beim nächsten Sockel alles, was gerade ansteht. */
public final class HeartCommand {
    private static final int RANGE = 24;

    private HeartCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("himmelsherz").requires(s -> s.hasPermission(2))
                .then(Commands.literal("fertig").executes(context -> {
                    CommandSourceStack source = context.getSource();
                    BlockPos center = BlockPos.containing(source.getPosition());
                    for (BlockPos pos : BlockPos.withinManhattan(center, RANGE, RANGE, RANGE)) {
                        if (source.getLevel().isLoaded(pos) && source.getLevel().getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) {
                            pedestal.finishStep();
                            source.sendSuccess(() -> Component.translatable("command.himmelsherz.done"), false);
                            return 1;
                        }
                    }
                    source.sendFailure(Component.translatable("command.himmelsherz.none"));
                    return 0;
                })));
    }
}
