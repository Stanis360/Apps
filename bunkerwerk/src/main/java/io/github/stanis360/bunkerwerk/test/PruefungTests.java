package io.github.stanis360.bunkerwerk.test;

import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.anlage.Anlagen;
import io.github.stanis360.bunkerwerk.anlage.AnlagenRegister;
import io.github.stanis360.bunkerwerk.anlage.SchwungradBE;
import io.github.stanis360.bunkerwerk.anlage.TankBE;
import io.github.stanis360.bunkerwerk.leitung.LeitungBE;
import io.github.stanis360.bunkerwerk.leitung.Modus;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Fehler, bei denen etwas verloren ging. */
@GameTestHolder(Bunkerwerk.ID)
@PrefixGameTestTemplate(false)
public final class PruefungTests {
    private static final String LEER = "anlagen";

    private PruefungTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    private static void rohre(GameTestHelper h, BlockPos... orte) {
        for (BlockPos p : orte) {
            h.setBlock(p, AnlagenRegister.LEITUNG.get());
        }
    }

    private static MaschinenBE brecher(GameTestHelper h, BlockPos p) {
        h.setBlock(p, Register.MASCHINEN.get("brecher").get());
        return h.getBlockEntity(p);
    }

    /** Zifferntaste und Tausch mit der Maus über einem Fach mit mehr als einem Stapel. */
    @GameTest(template = LEER)
    public static void zifferntasteNimmtEinenStapel(GameTestHelper h) {
        MaschinenBE m = brecher(h, new BlockPos(6, 2, 6));
        m.stufe(5);
        m.aus.setStackInSlot(0, new ItemStack(Items.GRAVEL, 500));
        m.ein.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 300));
        var p = new FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pruefer"));
        var b = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        b.writeBlockPos(m.getBlockPos()).writeVarInt(Block.getId(m.getBlockState())).writeBoolean(false).writeNbt(new CompoundTag());
        WerksMenu menue = new WerksMenu(1, p.getInventory(), b);
        menue.clicked(MaschinenBE.EIN, 0, ClickType.SWAP, p);
        pruefe(p.getInventory().getItem(0).getCount() == 64 && m.aus.getStackInSlot(0).getCount() == 436, "Taste 1: " + p.getInventory().getItem(0) + ", Fach " + m.aus.getStackInSlot(0));
        menue.setCarried(new ItemStack(Items.RAW_IRON, 10));
        menue.clicked(0, 0, ClickType.PICKUP, p);
        pruefe(menue.getCarried().getCount() == 10 && m.ein.getStackInSlot(0).getCount() == 300, "Tausch mit der Maus: " + menue.getCarried());
        h.succeed();
    }

    /** Zwei Enden an demselben, fast vollen Tank. */
    @GameTest(template = LEER, timeoutTicks = 100)
    public static void leitungVerliertKeineFluessigkeit(GameTestHelper h) {
        TankBE von = (TankBE) Anlagen.aufstellen(h.getLevel(), "tank", h.absolutePos(new BlockPos(3, 2, 6)), Direction.NORTH);
        TankBE nach = (TankBE) Anlagen.aufstellen(h.getLevel(), "tank", h.absolutePos(new BlockPos(6, 2, 6)), Direction.NORTH);
        von.fluide().fill(new FluidStack(Fluids.WATER, 10_000), FluidAction.EXECUTE);
        nach.fluide().fill(new FluidStack(Fluids.WATER, 63_900), FluidAction.EXECUTE);
        rohre(h, new BlockPos(4, 2, 6), new BlockPos(5, 2, 6), new BlockPos(5, 2, 7), new BlockPos(6, 2, 7));
        ((LeitungBE) h.getBlockEntity(new BlockPos(4, 2, 6))).modus(Direction.WEST, Modus.HERAUS);
        h.runAfterDelay(40, () -> {
            pruefe(nach.inhaltFluid().getAmount() == 64_000 && von.inhaltFluid().getAmount() == 9_900, "Von " + von.inhaltFluid().getAmount() + ", nach " + nach.inhaltFluid().getAmount());
            h.succeed();
        });
    }

    /** Zwei Enden an einer fast vollen Doppelkiste: nichts darf auf den Boden fallen. */
    @GameTest(template = LEER, timeoutTicks = 100)
    public static void leitungAnDoppelkiste(GameTestHelper h) {
        BlockPos quelle = new BlockPos(3, 2, 5);
        h.setBlock(quelle, Blocks.BARREL);
        BlockPos links = new BlockPos(6, 2, 5);
        BlockPos rechts = new BlockPos(5, 2, 5);
        var kiste = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
        // Von Norden gesehen liegt links bei großem x
        h.setBlock(links, kiste.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        h.setBlock(rechts, kiste.setValue(ChestBlock.TYPE, ChestType.LEFT));
        for (BlockPos p : new BlockPos[] {links, rechts}) {
            pruefe(h.getBlockState(p).getValue(ChestBlock.TYPE) != ChestType.SINGLE, "Keine Doppelkiste");
            ChestBlockEntity c = h.getBlockEntity(p);
            for (int i = 0; i < 27; i++) {
                c.setItem(i, new ItemStack(Items.STICK, p == links && i == 0 ? 54 : 64));
            }
        }
        rohre(h, new BlockPos(3, 2, 6), new BlockPos(4, 2, 6), new BlockPos(5, 2, 6), new BlockPos(6, 2, 6));
        ((LeitungBE) h.getBlockEntity(new BlockPos(3, 2, 6))).modus(Direction.NORTH, Modus.HERAUS);
        var fass = (net.minecraft.world.level.block.entity.BarrelBlockEntity) h.getBlockEntity(quelle);
        fass.setItem(0, new ItemStack(Items.STICK, 64));
        h.runAfterDelay(40, () -> {
            pruefe(fass.countItem(Items.STICK) == 54, "In der Quelle bleiben " + fass.countItem(Items.STICK));
            h.assertItemEntityNotPresent(Items.STICK);
            h.succeed();
        });
    }

    /** Ohne Kabel, Leitung und Akku: das Schwungrad versorgt, was es berührt. */
    @GameTest(template = LEER, timeoutTicks = 100)
    public static void kraftwerkVersorgtNachbarn(GameTestHelper h) {
        BlockPos k = new BlockPos(5, 3, 6);
        SchwungradBE rad = (SchwungradBE) Anlagen.aufstellen(h.getLevel(), "schwungrad", h.absolutePos(k), Direction.NORTH);
        MaschinenBE m = brecher(h, k.east(2));
        rad.brennstoff.insertItem(0, new ItemStack(Items.COAL, 4), false);
        h.succeedWhen(() -> pruefe(m.strom.menge() > 0, "Der Brecher bekommt keinen Strom"));
    }

    /** Ducken lässt Setzling, Weizen und Zuckerrohr wachsen, Gras bleibt Gras. */
    @GameTest(template = LEER, timeoutTicks = 100)
    public static void duckenLaesstWachsen(GameTestHelper h) {
        BlockPos m = new BlockPos(6, 2, 6);
        BlockPos setzling = m.west(2);
        BlockPos weizen = m.east(2);
        BlockPos rohr = m.south(2);
        BlockPos gras = m.north(2);
        h.setBlock(weizen.below(), Blocks.FARMLAND);
        h.setBlock(weizen, Blocks.WHEAT);
        h.setBlock(rohr.below().east(), Blocks.WATER);
        h.setBlock(rohr.below(), Blocks.DIRT);
        h.setBlock(rohr, Blocks.SUGAR_CANE);
        h.setBlock(gras.below(), Blocks.GRASS_BLOCK);
        h.setBlock(gras, Blocks.SHORT_GRASS);
        for (int i = 0; i < 150; i++) {
            io.github.stanis360.bunkerwerk.welt.Duckwuchs.ducken(h.getLevel(), h.absolutePos(m));
        }
        h.assertBlockProperty(weizen, net.minecraft.world.level.block.CropBlock.AGE, 7);
        h.assertBlockPresent(Blocks.SUGAR_CANE, rohr.above(2));
        h.assertBlockNotPresent(Blocks.SUGAR_CANE, rohr.above(3));
        h.assertBlockPresent(Blocks.SHORT_GRASS, gras);
        // Der Baum kommt zuletzt, seine Blätter nähmen dem Rohr den Platz
        h.setBlock(setzling.below(), Blocks.DIRT);
        h.setBlock(setzling, Blocks.OAK_SAPLING);
        for (int i = 0; i < 150; i++) {
            io.github.stanis360.bunkerwerk.welt.Duckwuchs.ducken(h.getLevel(), h.absolutePos(m));
        }
        h.assertBlockPresent(Blocks.OAK_LOG, setzling);
        h.succeed();
    }
}
