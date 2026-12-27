package io.github.stanis360.leviathan;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.github.stanis360.leviathan.block.CraneEntity;
import io.github.stanis360.leviathan.block.MachineIndex;
import io.github.stanis360.leviathan.block.NestEntity;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.item.PearlItem;
import io.github.stanis360.leviathan.logic.LevMath;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Zum Ausprobieren im Kreativmodus: {@code /leviathan fertig} überspringt die Wartezeit von Kran und Brutnest in der Nähe,
 * {@code /leviathan perle <art> <stufe>} gibt einen zahmen Leviathan.
 */
final class LevCommand {
    private LevCommand() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> pearl = Commands.literal("perle");
        for (Species species : Species.values()) {
            pearl.then(Commands.literal(species.id()).then(Commands.argument("level", IntegerArgumentType.integer(1, LevMath.MAX_LEVEL)).executes(context -> {
                Creature creature = new Creature(species, 0, IntegerArgumentType.getInteger(context, "level"), 0, 5, 5, 5, 0);
                context.getSource().getPlayerOrException().getInventory().placeItemBackInInventory(PearlItem.of(creature));
                return 1;
            })));
        }
        dispatcher.register(Commands.literal("leviathan").requires(source -> source.hasPermission(2)).then(pearl)
                .then(Commands.literal("fertig").executes(context -> {
                    CommandSourceStack source = context.getSource();
                    BlockPos pos = BlockPos.containing(source.getPosition());
                    var cranes = MachineIndex.near(source.getLevel(), pos, 48, CraneEntity.class);
                    var nests = MachineIndex.near(source.getLevel(), pos, 48, NestEntity.class);
                    cranes.forEach(CraneEntity::hurry);
                    nests.forEach(NestEntity::hurry);
                    source.sendSuccess(() -> Component.translatable("message.leviathan.command_done", cranes.size() + nests.size()), false);
                    return cranes.size() + nests.size();
                })));
    }
}
