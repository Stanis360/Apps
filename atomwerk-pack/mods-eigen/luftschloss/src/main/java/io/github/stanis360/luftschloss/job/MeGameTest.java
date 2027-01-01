package io.github.stanis360.luftschloss.job;

import appeng.blockentity.storage.DriveBlockEntity;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Eigene Klasse, weil sie ohne AE2 nicht geladen werden darf. */
final class MeGameTest {
    private MeGameTest() {}

    static void networkPays(GameTestHelper helper) {
        BlockPos drive = new BlockPos(2, 2, 2);
        helper.setBlock(drive, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:drive")));
        helper.setBlock(drive.east(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        helper.setBlock(drive.east(2), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:interface")));
        DriveBlockEntity cells = helper.getBlockEntity(drive);
        cells.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
        GlobalPos link = GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(drive.east(2)));
        helper.succeedWhen(() -> {
            Source network = Source.at(helper.getLevel(), link);
            check(network instanceof io.github.stanis360.luftschloss.compat.MeSource, "Netz noch nicht bereit");
            Map<Item, Integer> cost = BuildGameTests.testCost();
            cost.forEach((item, count) -> check(network.give(new ItemStack(item, count)).isEmpty(), "Netz nimmt nichts an"));
            ServerPlayer player = BuildGameTests.testPlayer(helper, 9);
            Site site = BuildGameTests.testSite(player, 9, link);
            check(BuildGameTests.testRun(site, player), "Wird nicht fertig");
            site.undo();
            check(BuildGameTests.testRun(site, player), "Abbau wird nicht fertig");
            // Der Vorrat des Netzes wird einmal pro Tick gezählt, deshalb hier wieder herausnehmen statt nachzählen
            cost.forEach((item, count) -> {
                for (int i = 0; i < count; i++) {
                    check(network.take(item), "Netz hat zu wenig zurückbekommen: " + item);
                }
                check(!network.take(item), "Netz hat zu viel zurückbekommen: " + item);
            });
        });
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new GameTestAssertException(message);
        }
    }
}
