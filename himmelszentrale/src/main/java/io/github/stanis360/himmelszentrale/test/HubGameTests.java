package io.github.stanis360.himmelszentrale.test;

import io.github.stanis360.himmelszentrale.Himmelszentrale;
import io.github.stanis360.himmelszentrale.ModContent;
import io.github.stanis360.himmelszentrale.hub.Hub;
import io.github.stanis360.himmelszentrale.hub.StationView;
import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.read.Readers;
import io.github.stanis360.himmelszentrale.screen.ScreenBlock;
import io.github.stanis360.himmelszentrale.screen.ScreenBlockEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Läuft nur mit {@code gradlew runGameTestServer}. Liegen andere eigene Mods in {@code run/mods}, werden auch ihre
 * Anlagen geprüft, sonst haben diese Tests nichts zu tun.
 */
@GameTestHolder(Himmelszentrale.ID)
@PrefixGameTestTemplate(false)
public final class HubGameTests {
    private HubGameTests() {}

    private static void panel(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, ModContent.SCREEN.get().defaultBlockState().setValue(ScreenBlock.FACING, facing));
    }

    private static ScreenBlockEntity screen(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos);
    }

    // ---------------------------------------------------------------- Bildschirm

    @GameTest(template = "empty")
    public static void panelsJoinInEveryDirection(GameTestHelper helper) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos origin = new BlockPos(8, 5, 8).relative(facing, 3);
            Direction right = facing.getCounterClockWise();
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 4; x++) {
                    panel(helper, origin.relative(right, x).below(y), facing);
                }
            }
            ScreenBlockEntity corner = screen(helper, origin);
            helper.assertTrue(corner.width() == 4 && corner.height() == 3, facing + ": " + corner.width() + "x" + corner.height());
            helper.assertTrue(!screen(helper, origin.relative(right)).isController(), "Nur eine Tafel darf zeichnen");
            var middle = helper.getBlockState(origin.relative(right).below());
            helper.assertTrue(!middle.getValue(ScreenBlock.UP) && !middle.getValue(ScreenBlock.LEFT), "In der Mitte ist kein Rahmen");
            helper.assertTrue(helper.getBlockState(origin).getValue(ScreenBlock.LEFT), "Links fehlt der Rahmen");
            // Fällt eine Ecke weg, bleibt das größte Rechteck.
            helper.setBlock(origin, Blocks.AIR);
            helper.assertTrue(screen(helper, origin.relative(right)).width() == 3, "Nach dem Abbau passt die Größe nicht");
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 4; x++) {
                    helper.setBlock(origin.relative(right, x).below(y), Blocks.AIR);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clickingTheScreenExtendsIt(GameTestHelper helper) {
        BlockPos first = new BlockPos(8, 4, 8);
        panel(helper, first, Direction.NORTH);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = ModContent.SCREEN_ITEM.toStack(3);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos clicked = helper.absolutePos(first);
        Direction right = Direction.NORTH.getCounterClockWise();
        // Zweimal auf die rechte Hälfte derselben Tafel, danach auf die untere.
        Vec3 onRight = Vec3.atCenterOf(clicked).add(right.getStepX() * 0.4, 0, right.getStepZ() * 0.4);
        for (int i = 0; i < 2; i++) {
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(onRight, Direction.NORTH, clicked, false)));
        }
        helper.assertTrue(screen(helper, first).width() == 3, "Breite " + screen(helper, first).width());
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clicked).add(0, -0.4, 0), Direction.NORTH, clicked, false)));
        helper.assertBlockPresent(ModContent.SCREEN.get(), first.below());
        helper.assertTrue(stack.isEmpty(), "Tafeln müssen verbraucht werden");
        helper.succeed();
    }

    // ---------------------------------------------------------------- Andere Mods

    private static Optional<StationView> station(GameTestHelper helper, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        return Hub.get().board().stations().stream()
                .filter(s -> s.pos().filter(p -> p.pos().equals(absolute) && p.dimension() == helper.getLevel().dimension()).isPresent()).findFirst();
    }

    private static void assertTranslated(GameTestHelper helper, String where, Component text) {
        if (text.getContents() instanceof TranslatableContents contents) {
            helper.assertTrue(Language.getInstance().has(contents.getKey()), where + ": Text fehlt: " + contents.getKey());
            for (Object arg : contents.getArgs()) {
                if (arg instanceof Component inner) {
                    assertTranslated(helper, where, inner);
                }
            }
        }
    }

    @GameTest(template = "empty", batch = "anlagen", timeoutTicks = 400)
    public static void everyMachineCanBeRead(GameTestHelper helper) {
        Readers readers = Readers.load();
        BlockPos pos = new BlockPos(8, 2, 8);
        int read = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            var type = BuiltInRegistries.BLOCK_ENTITY_TYPE.stream().filter(t -> readers.kind(t) != null && t.isValid(block.defaultBlockState())).findFirst();
            if (type.isEmpty()) {
                continue;
            }
            String name = BuiltInRegistries.BLOCK.getKey(block).toString();
            helper.setBlock(pos, block);
            Hub.get().refresh();
            StationView view = station(helper, pos).orElseThrow(() -> new IllegalStateException(name + " wird nicht gefunden"));
            helper.assertTrue(!(view.headline().getContents() instanceof TranslatableContents c && c.getKey().endsWith("unreadable")), name + " ist nicht lesbar");
            helper.assertTrue(view.state() != State.ASLEEP, name + " schläft");
            helper.assertTrue(!view.icon().isEmpty(), name + " hat kein Bild");
            assertTranslated(helper, name, view.name());
            assertTranslated(helper, name, view.headline());
            view.notes().forEach(note -> assertTranslated(helper, name, note));
            view.gauges().forEach(gauge -> assertTranslated(helper, name, gauge.label()));
            System.out.println("ANLAGE " + name + " " + view.state() + " " + view.headline().getString() + " " + view.gauges().stream().map(g -> g.key() + "=" + g.value()).toList());
            helper.setBlock(pos, Blocks.AIR);
            Hub.get().refresh();
            helper.assertTrue(station(helper, pos).isEmpty(), name + " bleibt nach dem Abbau stehen");
            read++;
        }
        List<ResourceLocation> kinds = BuiltInRegistries.BLOCK_ENTITY_TYPE.stream().filter(t -> readers.kind(t) != null).map(BuiltInRegistries.BLOCK_ENTITY_TYPE::getKey).toList();
        helper.assertTrue(read >= kinds.size(), "Nur " + read + " von " + kinds);
        helper.succeed();
    }

    /** Viele Schleimgläser nebeneinander sind eine Kachel, und die bleibt, wenn das erste Glas verschwindet. */
    @GameTest(template = "empty", batch = "schwarm", timeoutTicks = 400)
    public static void neighbouringJarsShareOneCard(GameTestHelper helper) {
        Block jar = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("schleimlabor:slime_jar"));
        if (jar == Blocks.AIR) {
            helper.succeed();
            return;
        }
        List<BlockPos> places = List.of(new BlockPos(4, 1, 4), new BlockPos(5, 1, 4), new BlockPos(9, 1, 9));
        places.forEach(pos -> helper.setBlock(pos, jar));
        for (int left = places.size(); left > 0; left--) {
            Hub.get().refresh();
            List<BlockPos> shown = places.stream().filter(pos -> station(helper, pos).isPresent()).toList();
            helper.assertTrue(shown.size() == 1, left + " Gläser ergeben " + shown.size() + " Kacheln");
            helper.setBlock(shown.getFirst(), Blocks.AIR);
        }
        Hub.get().refresh();
        helper.assertTrue(places.stream().noneMatch(pos -> station(helper, pos).isPresent()), "Ohne Gläser bleibt eine Kachel stehen");
        helper.succeed();
    }

    /** Eine Anlage, die nie läuft, macht den Bildschirm sofort rot und das Redstone-Signal an. */
    @GameTest(template = "empty", batch = "alarm", timeoutTicks = 400)
    public static void alarmGivesRedstone(GameTestHelper helper) {
        BlockPos machine = new BlockPos(3, 1, 3);
        BlockPos screen = new BlockPos(8, 2, 8);
        Block anchor = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("miniplanet:anchor"));
        if (anchor == Blocks.AIR) {
            helper.succeed();
            return;
        }
        panel(helper, screen, Direction.NORTH);
        helper.setBlock(machine, anchor);
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(Hub.get().isAlarm(), "Der hungrige Planet löst keinen Alarm aus");
            helper.assertTrue(helper.getLevel().getSignal(helper.absolutePos(screen), Direction.NORTH) == 15, "Kein Redstone-Signal");
            helper.setBlock(machine, Blocks.AIR);
        });
        helper.runAfterDelay(280, () -> {
            helper.assertTrue(!Hub.get().isAlarm(), "Der Alarm geht nicht wieder aus");
            helper.assertTrue(helper.getLevel().getSignal(helper.absolutePos(screen), Direction.NORTH) == 0, "Signal bleibt an");
            helper.succeed();
        });
    }
}
