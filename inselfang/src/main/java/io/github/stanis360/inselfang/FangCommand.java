package io.github.stanis360.inselfang;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.stanis360.inselfang.block.WinchBlockEntity;
import io.github.stanis360.inselfang.block.WinchIndex;
import io.github.stanis360.inselfang.island.Island;
import io.github.stanis360.inselfang.island.IslandKind;
import io.github.stanis360.inselfang.logic.FangMath;
import io.github.stanis360.inselfang.logic.Rarity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Zum Ausprobieren im Kreativmodus: {@code /inselfang fertig} zieht die Insel am Haken sofort heran,
 * {@code /inselfang insel <art> <größe>} lässt eine bestimmte Insel vor der nächsten Winde auftauchen.
 */
final class FangCommand {
    private FangCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> island = Commands.literal("insel");
        for (IslandKind kind : IslandKind.values()) {
            island.then(Commands.literal(kind.id()).then(Commands.argument("size", IntegerArgumentType.integer(1, FangMath.MAX_SIZE))
                    .executes(context -> with(context.getSource(), winch -> {
                        int size = IntegerArgumentType.getInteger(context, "size");
                        winch.offer(new Island(kind, size, Rarity.EPIC, context.getSource().getLevel().random.nextLong()), 0, 80 + size * 5, 12);
                    }))));
        }
        dispatcher.register(Commands.literal("inselfang").requires(source -> source.hasPermission(2))
                .then(Commands.literal("fertig").executes(context -> with(context.getSource(), WinchBlockEntity::finishHaul)))
                .then(island));
    }

    private static int with(CommandSourceStack source, java.util.function.Consumer<WinchBlockEntity> action) {
        WinchBlockEntity winch = WinchIndex.nearest(source.getLevel(), BlockPos.containing(source.getPosition()), 128);
        if (winch == null) {
            source.sendFailure(Component.translatable("message.inselfang.no_winch"));
            return 0;
        }
        action.accept(winch);
        source.sendSuccess(() -> Component.translatable("message.inselfang.command_done"), false);
        return 1;
    }
}
