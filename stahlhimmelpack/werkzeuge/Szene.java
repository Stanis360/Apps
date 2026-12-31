// Nur zum Entwickeln, gehört in keine fertige Mod: Zum Fotografieren nach stahlhimmel/src/main/java/.../test/ kopieren.
package io.github.stanis360.stahlhimmel.test;

import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.cable.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = "stahlhimmel")
public final class Szene {
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("szene").then(Commands.argument("f", StringArgumentType.word()).executes(c -> {
            var source = c.getSource().withSuppressedOutput().withPermission(4);
            var level = source.getLevel();
            List<BlockPos> cables = new ArrayList<>();
            List<String[]> ends = new ArrayList<>();
            try {
                for (String line : Files.readAllLines(Path.of("/tmp/" + c.getArgument("f", String.class) + ".txt"))) {
                    if (line.startsWith("K ")) {
                        String[] p = line.split(" ");
                        BlockPos pos = new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                        if (!level.getBlockState(pos).is(ModContent.CABLE.get())) {
                            level.setBlockAndUpdate(pos, ModContent.CABLE.get().defaultBlockState());
                        }
                        ((CableBlockEntity) level.getBlockEntity(pos)).add(Lane.ALL[Integer.parseInt(p[4])], Integer.parseInt(p[5]), Direction.DOWN);
                        cables.add(pos);
                    } else if (line.startsWith("E ")) {
                        ends.add(line.split(" "));
                    } else {
                        source.getServer().getCommands().performPrefixedCommand(source, line);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            for (BlockPos pos : cables) {
                if (level.getBlockEntity(pos) instanceof CableBlockEntity cable) {
                    cable.refresh();
                }
            }
            for (String[] p : ends) {
                var cable = (CableBlockEntity) level.getBlockEntity(new BlockPos(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])));
                cable.endAt(Integer.parseInt(p[4]), Direction.valueOf(p[5])).config.mode = EndConfig.Mode.TAKE;
                cable.settingsChanged();
                cable.setChanged();
            }
            return cables.size();
        })));
    }
}
