package io.github.stanis360.sternweber.test;

import com.mojang.authlib.GameProfile;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.Star;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.magic.Net;
import io.github.stanis360.sternweber.magic.Storage;
import io.github.stanis360.sternweber.net.LoomPayload;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Der Webstuhl am ME-Netz. Läuft nur, wenn AE2 dabei ist: gradlew runGameTestServer -Pae2 */
@PrefixGameTestTemplate(false)
public final class AeGameTests {
    private static final BlockPos LOOM = new BlockPos(8, 2, 12);
    private static final BlockPos DRIVE = LOOM.east();
    private static final BlockPos CHEST = new BlockPos(4, 2, 6);

    private AeGameTests() {}

    /** Webstuhl, Laufwerk, Strom und Rechenspeicher in einer Reihe. */
    private static LoomBlockEntity build(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 16, 1, 16)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(LOOM, ModContent.LOOM.get());
        helper.setBlock(DRIVE, AEBlocks.DRIVE.block());
        helper.setBlock(DRIVE.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(DRIVE.above(), AEBlocks.CRAFTING_STORAGE_64K.block());
        var drive = (appeng.blockentity.storage.DriveBlockEntity) helper.getBlockEntity(DRIVE);
        drive.getInternalInventory().addItems(AEItems.ITEM_CELL_64K.stack());
        drive.getInternalInventory().addItems(AEItems.FLUID_CELL_64K.stack());
        return helper.getBlockEntity(LOOM);
    }

    private static void ring(LoomBlockEntity loom, StarColor color) {
        int[][] at = {{2, 2}, {4, 2}, {4, 4}, {2, 4}};
        for (int[] p : at) {
            loom.sky().put(new Star(p[0], p[1], color, 4, true));
        }
        for (int i = 0; i < 4; i++) {
            int[] a = at[i];
            int[] b = at[(i + 1) % 4];
            loom.sky().toggleLink(a[1] * 13 + a[0], b[1] * 13 + b[0]);
        }
    }

    private static int stored(LoomBlockEntity loom, net.minecraft.world.item.Item item) {
        Net.Items items = loom.netItems();
        int count = 0;
        for (int i = 0; items != null && i < items.getSlots(); i++) {
            count += items.getStackInSlot(i).is(item) ? items.getStackInSlot(i).getCount() : 0;
        }
        return count;
    }

    private static void finish(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 0, 16, 5, 16)) {
            helper.setBlock(pos, Blocks.AIR);
        }
    }

    @GameTest(templateNamespace = Sternweber.ID, template = "empty", batch = "ae1", timeoutTicks = 600)
    public static void storesLightAndFetchesIt(GameTestHelper helper) {
        LoomBlockEntity loom = build(helper);
        loom.addLight(100_000);
        loom.act(new LoomPayload(LoomPayload.Action.KEEP, 1, 0));
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(loom.linked() && loom.light() <= 1_001 && loom.net().light() >= 98_999,
                "Webstuhl " + loom.light() + ", Netz " + loom.net().light())).thenExecute(() -> {
            helper.assertTrue(loom.spendLight(50_000), "Licht aus dem Netz nicht nutzbar");
            helper.assertTrue(loom.light() < 1, "Rest: " + loom.light());
        }).thenWaitUntil(() -> helper.assertTrue(loom.light() >= 1_000, "Füllt nicht auf")).thenExecute(() -> finish(helper)).thenSucceed();
    }

    @GameTest(templateNamespace = Sternweber.ID, template = "empty", batch = "ae2", timeoutTicks = 1200)
    public static void networkOrdersTransformations(GameTestHelper helper) {
        LoomBlockEntity loom = build(helper);
        ring(loom, StarColor.BLUE);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(loom.linked() && loom.netItems() != null, "Kein Netz")).thenExecuteAfter(25, () -> {
            helper.assertTrue(loom.netItems().put(new ItemStack(Items.COBBLESTONE, 40), false) == 0, "Kein Platz");
            // Sand entsteht erst aus Kies, das Netz muss also zwei Schritte planen.
        }).thenExecuteAfter(5, () -> helper.assertTrue(loom.net().order(helper.getLevel(), new ItemStack(Items.SAND), 30) == Net.Order.ORDERED, "Nicht bestellt"))
                .thenWaitUntil(() -> helper.assertTrue(stored(loom, Items.SAND) == 30, "Sand: " + stored(loom, Items.SAND) + ", Kies: " + stored(loom, Items.GRAVEL)))
                .thenExecute(() -> {
                    helper.assertTrue(stored(loom, Items.COBBLESTONE) == 10 && stored(loom, Items.GRAVEL) == 0 && loom.orders().isEmpty(), "Falsch verbraucht");
                    finish(helper);
                }).thenSucceed();
    }

    @GameTest(templateNamespace = Sternweber.ID, template = "empty", batch = "ae3", timeoutTicks = 2400)
    public static void owlOrdersWhatIsMissing(GameTestHelper helper) {
        LoomBlockEntity loom = build(helper);
        ring(loom, StarColor.RED);
        helper.setBlock(CHEST, Blocks.CHEST);
        loom.addLight(10_000);
        loom.pouch().add(BeastKind.OWL.color, 4);
        Beast owl = loom.beasts().call(BeastKind.OWL, FakePlayerFactory.get(helper.getLevel(), new GameProfile(new UUID(7, 11), "Eulenhirte")));
        helper.assertTrue(loom.beasts().show(helper.getLevel(), owl.id(), helper.absolutePos(CHEST), Direction.UP).equals("owl.give"), "Kiste");
        loom.beasts().wish(owl, 0, new ItemStack(Items.GLASS), 20, false);
        ChestBlockEntity chest = helper.getBlockEntity(CHEST);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(owl.status().equals("no_ingredients"), "Ohne Sand: " + owl.status()))
                .thenExecute(() -> loom.netItems().put(new ItemStack(Items.SAND, 50), false))
                .thenWaitUntil(() -> helper.assertTrue(chest.countItem(Items.GLASS) == 20, "Glas: " + chest.countItem(Items.GLASS) + ", " + owl.status()))
                .thenExecuteAfter(100, () -> {
                    helper.assertTrue(chest.countItem(Items.GLASS) == 20 && stored(loom, Items.SAND) == 30 && stored(loom, Items.GLASS) == 0,
                            "Zu viel bestellt: Sand " + stored(loom, Items.SAND) + ", Glas " + stored(loom, Items.GLASS));
                    finish(helper);
                }).thenSucceed();
    }

    @GameTest(templateNamespace = Sternweber.ID, template = "empty", batch = "ae4", timeoutTicks = 400)
    public static void anyNetworkBlockIsStorage(GameTestHelper helper) {
        LoomBlockEntity loom = build(helper);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(loom.linked(), "Kein Netz")).thenExecuteAfter(25, () -> {
            var storage = Storage.at(helper.getLevel().getServer(), GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(DRIVE)));
            helper.assertTrue(storage instanceof Net.Items, "Laufwerk ist kein Netz");
            helper.assertTrue(Storage.put(storage, new ItemStack(Items.DIAMOND, 5)).isEmpty(), "Nimmt nichts an");
        }).thenExecuteAfter(3, () -> {
            helper.assertTrue(stored(loom, Items.DIAMOND) == 5, "Diamanten: " + stored(loom, Items.DIAMOND));
            helper.assertTrue(Storage.takeOne(loom.netItems(), s -> s.is(Items.DIAMOND)).getCount() == 1, "Gibt nichts heraus");
            finish(helper);
        }).thenSucceed();
    }
}
