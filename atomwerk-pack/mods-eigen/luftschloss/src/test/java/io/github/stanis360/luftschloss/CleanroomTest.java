package io.github.stanis360.luftschloss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.stanis360.luftschloss.build.Model;
import io.github.stanis360.luftschloss.job.Inspector;
import io.github.stanis360.luftschloss.plan.BuildKind;
import io.github.stanis360.luftschloss.plan.Clean;
import io.github.stanis360.luftschloss.plan.Lamp;
import io.github.stanis360.luftschloss.plan.Plan;
import io.github.stanis360.luftschloss.plan.Style;
import io.github.stanis360.luftschloss.plan.Template;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CleanroomTest {
    @BeforeAll
    static void start() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @ParameterizedTest
    @EnumSource(value = Template.class, names = "CLEAN_.*", mode = EnumSource.Mode.MATCH_ALL)
    void templateIsReadyForMachines(Template template) {
        Model model = Model.of(template.plan);
        assertEquals(List.of(), Inspector.cleanroom(model));
        assertEquals(List.of(), Inspector.dark(model));
        assertTrue(template.plan.kind() == BuildKind.CLEAN_HOME || !model.pads.isEmpty() && !model.cables.isEmpty());
        // Der Kabelkanal kommt vorne heraus
        assertTrue(model.cables.isEmpty() || template.plan.kind() == BuildKind.CLEAN_COMPLEX || model.cables.stream().mapToInt(BlockPos::getZ).max().orElse(0) >= model.max.getZ() - 1);
    }

    @Test
    void starterHallIsCheap() {
        Map<Item, Integer> cost = Model.of(Template.CLEAN_STARTER.plan).materials();
        assertTrue(cost.values().stream().mapToInt(Integer::intValue).sum() < 800, cost.toString());
        Set<Item> simple = Set.of(Items.IRON_DOOR, Items.STONE_PRESSURE_PLATE);
        List<Item> own = java.util.Arrays.stream(Clean.values()).map(part -> part.block().asItem()).toList();
        assertTrue(cost.keySet().stream().allMatch(item -> own.contains(item) || simple.contains(item)), cost.toString());
    }

    @Test
    void specialPlacesHaveTheirSize() {
        assertTrue(fits(Template.CLEAN_WORLD, 15, 15, 15));
        assertTrue(fits(Template.CLEAN_POWER, 7, 7, 9));
        assertTrue(fits(Template.CLEAN_DATACENTER, 7, 7, 7));
        assertTrue(fits(Template.CLEAN_DRILL, 3, 3, 15));
        assertTrue(Model.of(Template.CLEAN_ORE.plan).pads.size() >= 5);
        Model drill = Model.of(Template.CLEAN_DRILL.plan);
        Model.Pad hole = drill.pads.getFirst();
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                for (int y = drill.min.getY(); y < 1; y++) {
                    var state = drill.blocks.get(new BlockPos(hole.pos().getX() + x, y, hole.pos().getZ() + z).asLong());
                    assertTrue(state == null || state.isAir());
                }
            }
        }
    }

    private static boolean fits(Template template, int width, int depth, int height) {
        return Model.of(template.plan).pads.stream().anyMatch(pad -> pad.width() >= width && pad.depth() >= depth && pad.height() >= height);
    }

    /** Neue Einträge stehen hinten. Alte Nummern gehen übers Netz und stehen in gespeicherten Plänen. */
    @Test
    void oldPlansStayValid() {
        assertEquals(29, BuildKind.SKETCH.ordinal());
        assertEquals(14, Style.MAGIC.ordinal());
        assertEquals(8, Lamp.CLASSIC.ordinal());
        assertEquals(100, Template.BUILD_ISLAND.ordinal());
        assertEquals(Template.Group.CLEAN, Template.Group.SHOWN.getFirst());
        assertEquals(Template.Group.values().length, Template.Group.SHOWN.size());
        for (Template template : Template.values()) {
            assertEquals(template.plan, Plan.CODEC.parse(JsonOps.INSTANCE, Plan.CODEC.encodeStart(JsonOps.INSTANCE, template.plan).getOrThrow()).getOrThrow());
            ByteBuf buffer = Unpooled.buffer();
            Plan.STREAM_CODEC.encode(buffer, template.plan);
            assertEquals(template.plan, Plan.STREAM_CODEC.decode(buffer));
        }
    }
}
