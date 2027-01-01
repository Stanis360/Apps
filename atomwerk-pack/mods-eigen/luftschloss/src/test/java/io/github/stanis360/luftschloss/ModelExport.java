package io.github.stanis360.luftschloss;

import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.plan.Template;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Schreibt die Reinraum-Vorlagen als JSON für {@code tools/bilder}. Läuft nur, wenn LUFTSCHLOSS_EXPORT einen Ordner nennt. */
@EnabledIfEnvironmentVariable(named = "LUFTSCHLOSS_EXPORT", matches = ".+")
class ModelExport {
    @Test
    void export() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Path folder = Files.createDirectories(Path.of(System.getenv("LUFTSCHLOSS_EXPORT")));
        for (Template template : Template.Group.CLEAN.templates()) {
            Files.writeString(folder.resolve(template.name().toLowerCase() + ".json"), json(Model.of(template.plan)));
        }
    }

    private static String json(Model model) {
        Map<BlockState, Integer> states = new LinkedHashMap<>();
        StringBuilder cells = new StringBuilder();
        model.blocks.long2ObjectEntrySet().stream().filter(e -> !e.getValue().isAir()).forEach(e -> {
            int state = states.computeIfAbsent(e.getValue(), s -> states.size());
            BlockPos pos = BlockPos.of(e.getLongKey());
            cells.append(cells.isEmpty() ? "" : ",").append(pos.getX()).append(',').append(pos.getY()).append(',').append(pos.getZ()).append(',').append(state);
        });
        StringBuilder names = new StringBuilder();
        for (BlockState state : states.keySet()) {
            StringBuilder boxes = new StringBuilder();
            for (AABB b : state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs()) {
                boxes.append(boxes.isEmpty() ? "" : ",").append("[%s,%s,%s,%s,%s,%s]".formatted(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ));
            }
            names.append(names.isEmpty() ? "" : ",").append("{\"name\":\"").append(BuiltInRegistries.BLOCK.getKey(state.getBlock())).append("\",\"light\":")
                    .append(state.getLightEmission()).append(",\"boxes\":[").append(boxes).append("]}");
        }
        return "{\"states\":[" + names + "],\"solid\":" + model.solid + ",\"cells\":[" + cells + "]}";
    }
}
