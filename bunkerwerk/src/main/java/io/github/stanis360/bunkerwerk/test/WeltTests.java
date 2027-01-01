package io.github.stanis360.bunkerwerk.test;

import appeng.api.parts.PartHelper;
import appeng.api.util.AEColor;
import appeng.api.stacks.AEItemKey;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.welt.Bauprobe;
import io.github.stanis360.bunkerwerk.welt.Bunker;
import io.github.stanis360.bunkerwerk.welt.Fortschritt;
import io.github.stanis360.bunkerwerk.welt.HallentuerBE;
import io.github.stanis360.bunkerwerk.welt.TorBE;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Läuft nur mit {@code gradlew runGameTestServer}. */
@GameTestHolder(Bunkerwerk.ID)
@PrefixGameTestTemplate(false)
public final class WeltTests {
    private static final String LEER = "welt_leer";
    private static final BlockPos U = new BlockPos(3200, 40, 3200);

    private WeltTests() {}

    private static void pruefe(boolean gut, String sonst) {
        if (!gut) {
            throw new GameTestAssertException(sonst);
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static Block block(String id) {
        return Register.BLOCK.get(id).get();
    }

    @GameTest(template = LEER, batch = "welt")
    public static void weltdaten(GameTestHelper h) {
        var r = h.getLevel().registryAccess();
        var art = r.registryOrThrow(Registries.DIMENSION_TYPE).get(Bunkerwerk.id("tiefe"));
        pruefe(art != null && art.bedWorks() && !art.hasSkyLight(), "Dimensionstyp fehlt oder Betten gehen nicht");
        var bio = r.registryOrThrow(Registries.BIOME).get(Bunkerwerk.id("tiefe"));
        pruefe(bio != null && java.util.Arrays.stream(net.minecraft.world.entity.MobCategory.values()).allMatch(c -> bio.getMobSettings().getMobs(c).isEmpty()), "Biom fehlt oder hat Mobs");
        var preset = r.registryOrThrow(Registries.WORLD_PRESET).get(ResourceLocation.withDefaultNamespace("normal"));
        var ober = preset.overworld().orElseThrow();
        pruefe(ober.type().is(Bunkerwerk.id("tiefe")), "Die normale Welt ist nicht die Steinwelt");
        for (Inhalt.Halle x : Inhalt.HALLEN) {
            pruefe(h.getLevel().getServer().getAdvancements().get(Bunkerwerk.id("halle_" + x.id())) != null, "Fortschritt fehlt: " + x.id());
        }
        h.succeed();
    }

    @GameTest(template = LEER, batch = "welt")
    public static void panzerHaelt(GameTestHelper h) {
        BlockPos p = new BlockPos(1, 2, 1);
        for (String id : new String[] {"panzerbeton", "panzerglas"}) {
            h.setBlock(p, block(id));
            BlockState s = h.getBlockState(p);
            pruefe(s.getDestroySpeed(h.getLevel(), h.absolutePos(p)) < 0, id + " ist abbaubar");
            pruefe(!s.is(net.minecraft.tags.BlockTags.ENDERMAN_HOLDABLE), id + " lässt sich vom Enderman nehmen");
            Vec3 m = h.absoluteVec(new Vec3(1.5, 3.5, 1.5));
            h.getLevel().explode(null, m.x, m.y, m.z, 12, Level.ExplosionInteraction.TNT);
            h.assertBlockPresent(block(id), p);
            pruefe(!net.minecraft.world.level.block.piston.PistonBaseBlock.isPushable(s, h.getLevel(), h.absolutePos(p), Direction.EAST, true, Direction.EAST), id + " lässt sich schieben");
        }
        h.setBlock(p, Blocks.AIR);
        h.succeed();
    }

    private static void lueckenlos(ServerLevel l, BoundingBox k, String raum) {
        for (BlockPos p : BlockPos.betweenClosed(k.minX(), k.minY(), k.minZ(), k.maxX(), k.maxY(), k.maxZ())) {
            boolean rand = p.getX() == k.minX() || p.getX() == k.maxX() || p.getY() == k.minY() || p.getY() == k.maxY() || p.getZ() == k.minZ() || p.getZ() == k.maxZ();
            pruefe(!rand || l.getBlockState(p).getDestroySpeed(l, p) < 0, "Lücke in der Hülle von " + raum + " bei " + p.subtract(U) + ": " + l.getBlockState(p));
        }
    }

    private static ItemStack rein(IItemHandler h, String id, int n) {
        return h.insertItem(0, new ItemStack(item(id), n), false);
    }

    /** Ein ganzer Bunker weit weg vom Testfeld: Hülle, Einrichtung, erste Tür auf allen drei Wegen, dann alles bis zum Tor. */
    @GameTest(template = LEER, batch = "bunker", timeoutTicks = 1500)
    public static void bunkerVonVornBisHinten(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        MinecraftServer s = l.getServer();
        for (int x = -3; x <= 2; x++) {
            for (int z = -2; z <= 10; z++) {
                l.setChunkForced((U.getX() >> 4) + x, (U.getZ() >> 4) + z, true);
            }
        }
        Bauprobe.bauen(l, U);
        Fortschritt f = Fortschritt.von(s);
        for (Inhalt.Halle x : Inhalt.HALLEN) {
            lueckenlos(l, Bauprobe.kasten(U, x.id()), x.id());
            pruefe(x.id().equals(Bauprobe.gesperrt(s, Bauprobe.tuer(U, x.id()).below(2))), "Halle nicht gesperrt: " + x.id());
        }
        lueckenlos(l, Bauprobe.kasten(U, "tor"), "tor");
        BlockPos ein = Bauprobe.einstieg(U);
        pruefe(l.getBlockState(ein).isAir() && l.getBlockState(ein.above()).isAir() && !l.getBlockState(ein.below()).isAir(), "Einstieg ist nicht frei");
        pruefe(Bauprobe.gesperrt(s, ein) == null, "Einstieg ist gesperrt");
        Set<String> da = new HashSet<>();
        int kiste = 0;
        for (BlockPos p : BlockPos.betweenClosed(U.offset(-31, 0, -21), U.offset(11, 8, -1))) {
            da.add(BuiltInRegistries.BLOCK.getKey(l.getBlockState(p).getBlock()).toString());
            if (l.getBlockEntity(p) instanceof Container c) {
                for (Inhalt.Ware w : Inhalt.STARTKISTE) {
                    kiste += c.countItem(item(w.item())) >= w.anzahl() ? 1 : 0;
                }
            }
        }
        for (String id : new String[] {"bunkerwerk:brecher", "bunkerwerk:lichtbogenofen", "minecraft:water", "minecraft:farmland", "minecraft:oak_sapling", "minecraft:chest", "minecraft:gray_bed",
                "bunkerwerk:kommandopult", "bunkerwerk:grossbildschirm"}) {
            pruefe(da.contains(id), "Im Start fehlt " + id);
        }
        pruefe(kiste >= Inhalt.STARTKISTE.size(), "Startkiste unvollständig: " + kiste);

        // Zweite Tür nimmt noch nichts
        BlockPos zwei = Bauprobe.tuer(U, "schmelzen");
        IItemHandler hz = l.getCapability(Capabilities.ItemHandler.BLOCK, zwei, Direction.EAST);
        Inhalt.Ware w2 = Inhalt.halle("schmelzen").preis().getFirst();
        pruefe(rein(hz, w2.item(), 8).getCount() == 8, "Tür nimmt Ware, obwohl die Halle davor zu ist");

        // Erste Tür: ein Teil über Trichter, ein Teil von Hand, der Rest aus dem ME-Netz
        BlockPos eins = Bauprobe.tuer(U, "zerlegen");
        Inhalt.Ware w = Inhalt.halle("zerlegen").preis().getFirst();
        BlockPos unten = eins.below(3);
        pruefe(rein(l.getCapability(Capabilities.ItemHandler.BLOCK, unten, Direction.EAST), w.item(), 10).isEmpty(), "Trichterweg nimmt nichts");
        ServerPlayer p = new FakePlayer(l, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pruefer"));
        p.setPos(Vec3.atCenterOf(unten.east(2)));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(w.item()), 20));
        l.getBlockState(unten).useItemOn(p.getMainHandItem(), l, p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(unten), Direction.EAST, unten, false));
        pruefe(p.getMainHandItem().isEmpty() && f.fehlt("zerlegen").get(w.item()) == w.anzahl() - 30, "Rechtsklick nimmt nicht richtig: " + f.fehlt("zerlegen"));
        CompoundTag menue = new CompoundTag();
        ((HallentuerBE) l.getBlockEntity(eins)).menueDaten(menue);
        pruefe(menue.getList("waren", Tag.TAG_COMPOUND).size() == Inhalt.halle("zerlegen").preis().size() && menue.getList("knoepfe", Tag.TAG_COMPOUND).size() == 2, "Menü unvollständig");

        // Netz am Rahmen, rechts neben der Tür im Gang
        BlockPos kabel = eins.offset(1, -4, 3);
        pruefe(PartHelper.setPart(l, kabel, null, null, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT)) != null, "Kabel ließ sich nicht setzen");
        l.setBlock(kabel.south(), AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(), 3);
        l.setBlock(kabel.north(), AEBlocks.DRIVE.block().defaultBlockState(), 3);
        ((DriveBlockEntity) l.getBlockEntity(kabel.north())).getInternalInventory().addItems(AEItems.ITEM_CELL_64K.stack());

        h.startSequence().thenExecuteAfter(40, () -> {
            var grid = ((HallentuerBE) l.getBlockEntity(eins)).netz();
            pruefe(grid != null && grid.size() > 2, "Tür hängt nicht am Kabel");
            Inhalt.halle("zerlegen").preis().forEach(x -> grid.getStorageService().getInventory().insert(AEItemKey.of(item(x.item())), 10_000, Actionable.MODULATE, IActionSource.empty()));
        }).thenExecuteAfter(30, () -> {
            pruefe(f.offen("zerlegen"), "Tür holt sich nichts aus dem ME-Netz: " + f.fehlt("zerlegen"));
            var grid = ((HallentuerBE) l.getBlockEntity(eins)).netz();
            long rest = grid.getStorageService().getInventory().extract(AEItemKey.of(item(w.item())), 100_000, Actionable.SIMULATE, IActionSource.empty());
            pruefe(rest == 10_000 - (w.anzahl() - 30), "Tür hat falsch viel genommen, übrig " + rest);
        }).thenExecuteAfter(130, () -> {
            pruefe(l.getBlockState(unten).isAir(), "Durchgang ist noch zu");
            pruefe(l.getBlockState(eins).is(block("hallentuer")), "Rahmen ist weg");
            // Ein Kabel in der Ecke berührt zwei Teile des Rahmens, eins am Rahmen bekommt ein Gerät: beides darf AE2 nicht zum Absturz bringen
            pruefe(PartHelper.setPart(l, eins.offset(0, -1, 2), null, null, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT)) != null, "Kabel in der Türecke ließ sich nicht setzen");
            pruefe(PartHelper.setPart(l, kabel, Direction.UP, null, AEParts.TERMINAL.asItem()) != null, "Terminal am Kabel ließ sich nicht setzen");
            BoundingBox k = Bauprobe.kasten(U, "zerlegen");
            for (BlockPos q : BlockPos.betweenClosed(k.minX(), k.minY(), k.minZ(), k.maxX(), k.maxY(), k.maxZ())) {
                BlockState b = l.getBlockState(q);
                pruefe(!b.is(block("panzerbeton")) && !b.is(block("panzerglas")), "Noch Panzerung in der offenen Halle bei " + q.subtract(U));
            }
            lueckenlos(l, Bauprobe.kasten(U, "schmelzen"), "schmelzen");
            pruefe(Bauprobe.gesperrt(s, unten.west(4)) == null, "Offene Halle gilt noch als gesperrt");
            pruefe(rein(hz, w2.item(), 8).isEmpty(), "Zweite Tür nimmt nichts, obwohl die erste offen ist");
            // Bauplan gibt es einmal
            for (BlockPos q : BlockPos.betweenClosed(k.minX(), k.minY(), k.minZ(), k.maxX(), k.maxY(), k.maxZ())) {
                if (l.getBlockState(q).is(block("bauplanpult"))) {
                    for (int i = 0; i < 2; i++) {
                        l.getBlockState(q).useWithoutItem(l, p, new BlockHitResult(Vec3.atCenterOf(q), Direction.EAST, q, false));
                    }
                }
            }
            pruefe(p.getInventory().countItem(item("bunkerwerk:bauplan_zerlegen")) == 1, "Bauplanpult gibt nicht genau einen Bauplan");
            Inhalt.HALLEN.forEach(x -> Bunker.halleOeffnen(s, x.id()));
            IItemHandler tor = l.getCapability(Capabilities.ItemHandler.BLOCK, Bauprobe.tor(U).below(7), Direction.NORTH);
            pruefe(rein(tor, "minecraft:stone", 1).getCount() == 1, "Tor nimmt Falsches");
            for (Inhalt.Halle x : Inhalt.HALLEN) {
                pruefe(rein(tor, "bunkerwerk:meister_" + x.id(), 2).getCount() == 1, "Riegel nimmt sein Meisterstück nicht: " + x.id());
            }
            pruefe(f.riegel() == 9, "Riegel gezählt: " + f.riegel());
        }).thenExecuteAfter(60, () -> pruefe(f.torOffen(), "Tor geht nicht auf")).thenExecuteAfter(260 + 23 * 9 * 3, () -> {
            BlockPos m = Bauprobe.tor(U).below(5);
            pruefe(((TorBE) l.getBlockEntity(Bauprobe.tor(U))).offen(), "Tor bewegt sich nicht");
            for (int z = 0; z <= 9; z++) {
                pruefe(l.getBlockState(m.offset(0, -3, z)).isAir(), "Weg zur Weltmaschine versperrt bei " + z);
            }
            BoundingBox k = Bauprobe.kasten(U, "tor");
            int maschine = 0;
            for (BlockPos q : BlockPos.betweenClosed(k.minX(), k.minY(), k.minZ(), k.maxX(), k.maxY(), k.maxZ())) {
                maschine += l.getBlockState(q).is(block("weltmaschine")) ? 1 : 0;
                pruefe(!l.getBlockState(q).is(block("panzerbeton")), "Noch Panzerbeton am Torraum bei " + q.subtract(U));
            }
            pruefe(maschine == 1, "Weltmaschine fehlt");
            Bauprobe.vergessen(s);
            for (int x = -3; x <= 2; x++) {
                for (int z = -2; z <= 10; z++) {
                    l.setChunkForced((U.getX() >> 4) + x, (U.getZ() >> 4) + z, false);
                }
            }
        }).thenSucceed();
    }
}
