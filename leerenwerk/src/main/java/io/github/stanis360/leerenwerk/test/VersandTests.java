package io.github.stanis360.leerenwerk.test;

import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.WeltmaschineBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import io.github.stanis360.leerenwerk.versand.Auftragsliste;
import io.github.stanis360.leerenwerk.versand.VersandrampeBE;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Großaufträge: liefern, abschließen, Rang, Speichern. */
@GameTestHolder(Leerenwerk.ID)
@PrefixGameTestTemplate(false)
public final class VersandTests {
    private VersandTests() {}

    private static void pruefe(boolean ok, String sonst) {
        if (!ok) {
            throw new GameTestAssertException(sonst);
        }
    }

    private static VersandrampeBE rampe(GameTestHelper h) {
        BlockPos p = new BlockPos(3, 2, 3);
        h.setBlock(p, Register.BLOCK.get("versandrampe").get().defaultBlockState().setValue(MaschinenBlock.STUFE, 5));
        VersandrampeBE be = h.getBlockEntity(p);
        be.strom.setzen(be.strom.getMaxEnergyStored());
        return be;
    }

    /** Alle Waren gibt es wirklich, und die Mengen passen auch auf Rang 10 noch in eine Zahl. */
    @GameTest(template = "anlagen")
    public static void auftraegeStimmen(GameTestHelper h) {
        pruefe(Auftragsliste.ALLE.size() >= 20, "Zu wenige Aufträge");
        pruefe(Auftragsliste.ALLE.stream().filter(a -> a.rang() == 1).count() > VersandrampeBE.PLAETZE + 1, "Am Anfang gäbe es nichts zu tauschen");
        for (Auftragsliste.Auftrag a : Auftragsliste.ALLE) {
            pruefe(a.posten().size() <= 3, a.id() + " hat zu viele Waren für das Menü");
            for (Auftragsliste.Posten p : a.posten()) {
                pruefe(p.item() != Items.AIR, p.id() + " gibt es nicht");
                pruefe(Auftragsliste.menge(p, 10) > Auftragsliste.menge(p, 1), "Menge wächst nicht: " + p.id());
            }
        }
        for (String id : new String[] {"sternsiegel", "leerenstern", "sternenherz", "modul_stern", "sternakku"}) {
            pruefe(!WeltmaschineBE.erlaubt(new ItemStack(Register.item(id))), "Die Weltmaschine darf " + id + " nicht kopieren");
        }
        h.succeed();
    }

    /** Ein Auftrag über Rohre: Erst eingeschaltet nimmt die Rampe Ware an, nie zu viel, am Ende liegen die Siegel im Ausgang. */
    @GameTest(template = "anlagen", timeoutTicks = 1200)
    public static void auftragErledigen(GameTestHelper h) {
        VersandrampeBE be = rampe(h);
        Auftragsliste.Auftrag a = Auftragsliste.von("funknetz");
        h.runAfterDelay(5, () -> {
            be.setzen(0, a, 1);
            var rohr = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), null);
            ItemStack probe = new ItemStack(a.posten().getFirst().item(), 64);
            pruefe(ItemHandlerHelper.insertItem(rohr, probe, true).getCount() == 64, "Ausgeschaltet darf nichts hinein");
            be.einschalten(0, true);
            pruefe(ItemHandlerHelper.insertItem(rohr, new ItemStack(Items.DIRT, 64), true).getCount() == 64, "Erde will niemand");
        });
        boolean[] verbraucht = {false};
        h.succeedWhen(() -> {
            pruefe(h.getTick() > 6, "gleich");
            verbraucht[0] |= be.strom.getEnergyStored() < be.strom.getMaxEnergyStored();
            be.strom.setzen(be.strom.getMaxEnergyStored());
            var rohr = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, be.getBlockPos(), null);
            for (Auftragsliste.Posten p : a.posten()) {
                if (be.erledigt() == 0) {
                    ItemHandlerHelper.insertItem(rohr, new ItemStack(p.item()).copyWithCount(4096), false);
                }
            }
            pruefe(be.erledigt() == 1, "Noch nicht fertig");
            Item siegel = Register.item("sternsiegel");
            int n = be.raus.alles().stream().filter(s -> s.is(siegel)).mapToInt(ItemStack::getCount).sum();
            pruefe(n == Auftragsliste.siegel(a, 1), "Siegel im Ausgang: " + n);
            pruefe(be.gesucht(a.posten().getFirst().item()) == 0, "Der nächste Auftrag muss ausgeschaltet beginnen");
            pruefe(verbraucht[0], "Verschicken kostet Strom");
        });
    }

    /** Fortschritt und Rang überstehen Speichern und Laden, unbekannte Aufträge werden ersetzt. */
    @GameTest(template = "anlagen", timeoutTicks = 60)
    public static void auftragSpeichern(GameTestHelper h) {
        VersandrampeBE be = rampe(h);
        h.runAfterDelay(5, () -> {
            var reg = h.getLevel().registryAccess();
            be.setzen(1, Auftragsliste.von("werft"), 4);
            be.einschalten(1, true);
            long vorher = be.gesucht(Register.item("motor"));
            CompoundTag t = be.saveWithoutMetadata(reg);
            t.putInt("erledigt", 7);
            t.getList("plaetze", 10).getCompound(2).putString("id", "gibt_es_nicht");
            be.loadWithComponents(t, reg);
            pruefe(be.gesucht(Register.item("motor")) == vorher && vorher > 1000, "Menge nach dem Laden falsch");
            pruefe(be.rang() == 3, "Rang nach sieben Aufträgen: " + be.rang());
        });
        h.runAfterDelay(20, () -> {
            pruefe(be.saveWithoutMetadata(h.getLevel().registryAccess()).getList("plaetze", 10).stream().allMatch(x -> Auftragsliste.von(((CompoundTag) x).getString("id")) != null), "Leerer Platz nach dem Laden");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen", timeoutTicks = 60)
    public static void sternenherzSpeist(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 2, 3), Register.BLOCK.get("sternenherz").get());
        h.setBlock(new BlockPos(4, 2, 3), Register.BLOCK.get("versandrampe").get());
        h.succeedWhen(() -> {
            VersandrampeBE be = h.getBlockEntity(new BlockPos(4, 2, 3));
            pruefe(be.strom.getEnergyStored() == be.strom.getMaxEnergyStored(), "Der Nachbar ist noch nicht voll");
        });
    }
}
