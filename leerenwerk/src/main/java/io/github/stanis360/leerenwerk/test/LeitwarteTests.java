package io.github.stanis360.leerenwerk.test;

import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.AkkuBE;
import io.github.stanis360.leerenwerk.anlage.SchwungradBE;
import io.github.stanis360.leerenwerk.leitwarte.LeitwarteBE;
import io.github.stanis360.leerenwerk.leitwarte.LeitwarteBlock;
import io.github.stanis360.leerenwerk.leitwarte.Leitwarten;
import io.github.stanis360.leerenwerk.leitwarte.Stand;
import io.github.stanis360.leerenwerk.leitwarte.Verzeichnis;
import io.github.stanis360.leerenwerk.leitwarte.Zaehlwerk;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import it.unimi.dsi.fastutil.objects.Reference2LongOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Läuft nur mit {@code gradlew runGameTestServer}. Eigene Gruppen, weil eine Leitwarte sonst die Maschinen anderer Tests mitzählt. */
@GameTestHolder(Leerenwerk.ID)
@PrefixGameTestTemplate(false)
public final class LeitwarteTests {
    /** Von der Mitte aus gerade der ganze Aufbau, aber nicht der nächste. */
    private static final int ENG = 7;
    private static final BlockPos M = new BlockPos(4, 4, 4);

    private LeitwarteTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    private static void gleich(long soll, long ist, String was) {
        pruefe(soll == ist, was + ": erwartet " + soll + ", ist " + ist);
    }

    @SuppressWarnings("unchecked")
    private static <T> T setze(GameTestHelper h, BlockPos p, String id) {
        h.setBlock(p, Register.BLOCK.get(id).get());
        return (T) h.getBlockEntity(p);
    }

    private static LeitwarteBE leitwarte(GameTestHelper h, BlockPos p, int umkreis) {
        LeitwarteBE be = setze(h, p, "leitwarte");
        be.umkreis = umkreis;
        return be;
    }

    private static FakePlayer spieler(GameTestHelper h) {
        return FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pruefer"));
    }

    @GameTest(template = "anlagen")
    public static void verzeichnisLadenUndEntladen(GameTestHelper h) {
        MaschinenBE be = setze(h, M, "brecher");
        AkkuBE akku = setze(h, M.above(), "akku");
        // Eingetragen wird im nächsten Tick, wenn das Spiel die Maschine wirklich lädt.
        h.runAfterDelay(2, () -> {
            pruefe(Verzeichnis.kennt(be) && Verzeichnis.kennt(akku), "Gesetzte Maschinen fehlen im Verzeichnis");
            be.onChunkUnloaded();
            pruefe(!Verzeichnis.kennt(be), "Nach dem Entladen steht die Maschine noch im Verzeichnis");
            be.onLoad();
            pruefe(Verzeichnis.kennt(be), "Nach dem Laden fehlt die Maschine im Verzeichnis");
            h.setBlock(M, Blocks.AIR);
            h.setBlock(M.above(), Blocks.AIR);
            pruefe(!Verzeichnis.kennt(be) && !Verzeichnis.kennt(akku), "Abgebaute Maschinen stehen noch im Verzeichnis");
            h.succeed();
        });
    }

    /** Von vorn gesehen geht rechts nach Westen. */
    @GameTest(template = "anlagen")
    public static void verbundWaechstUndZerfaellt(GameTestHelper h) {
        BlockPos ecke = new BlockPos(6, 5, 4);
        for (int i = 0; i < 6; i++) {
            h.setBlock(ecke.west(i % 3).below(i / 3), Leitwarten.BLOCK.get());
        }
        LeitwarteBE oben = h.getBlockEntity(ecke);
        LeitwarteBE unten = h.getBlockEntity(ecke.west(2).below());
        pruefe(oben.steuert() && oben.breite() == 3 && oben.hoehe() == 2, "Aus 3 mal 2 wird " + oben.breite() + " mal " + oben.hoehe());
        pruefe(!unten.steuert() && unten.steuerung() == oben, "Unten rechts kennt die Steuerung nicht");
        pruefe(h.getBlockState(ecke).getValue(LeitwarteBlock.OBEN) && h.getBlockState(ecke).getValue(LeitwarteBlock.LINKS) && !h.getBlockState(ecke).getValue(LeitwarteBlock.RECHTS)
                && !h.getBlockState(ecke).getValue(LeitwarteBlock.UNTEN), "Der Rahmen sitzt falsch");
        oben.signalart(LeitwarteBE.SIGNAL_VOLL);
        h.setBlock(ecke, Blocks.AIR);
        LeitwarteBE neu = h.getBlockEntity(ecke.west());
        gleich(2, neu.breite(), "Breite nach dem Abbau");
        gleich(2, neu.hoehe(), "Höhe nach dem Abbau");
        LeitwarteBE rest = h.getBlockEntity(ecke.below());
        pruefe(rest.steuert() && rest.breite() == 1 && rest.hoehe() == 1, "Das übrige Stück steht nicht für sich");
        gleich(LeitwarteBE.SIGNAL_VOLL, neu.signalart(), "Einstellung nach dem Abbau");
        // Größer als erlaubt gibt zwei Bildschirme.
        for (int i = 0; i < 9; i++) {
            h.setBlock(new BlockPos(8 - i, 1, 2), Leitwarten.BLOCK.get());
        }
        gleich(8, ((LeitwarteBE) h.getBlockEntity(new BlockPos(8, 1, 2))).breite(), "Größte Breite");
        pruefe(((LeitwarteBE) h.getBlockEntity(new BlockPos(0, 1, 2))).steuert(), "Der neunte steht für sich");
        h.succeed();
    }

    @GameTest(template = "anlagen", batch = "leitwarteA", timeoutTicks = 400)
    public static void zahlenStimmen(GameTestHelper h) {
        LeitwarteBE l = leitwarte(h, M, ENG);
        MaschinenBE laeuft = setze(h, new BlockPos(1, 2, 1), "lichtbogenofen");
        laeuft.strom.setzen(laeuft.strom.getMaxEnergyStored());
        laeuft.rein.dazu(new ItemStack(Items.RAW_IRON, 64), false);
        MaschinenBE ohneStrom = setze(h, new BlockPos(3, 2, 1), "lichtbogenofen");
        ohneStrom.rein.dazu(new ItemStack(Items.RAW_IRON, 64), false);
        MaschinenBE voll = setze(h, new BlockPos(5, 2, 1), "lichtbogenofen");
        voll.strom.setzen(voll.strom.getMaxEnergyStored());
        voll.rein.dazu(new ItemStack(Items.RAW_IRON, 64), false);
        for (int i = 0; i < voll.raus.getSlots(); i++) {
            voll.raus.setStackInSlot(i, new ItemStack(Items.STICK));
        }
        setze(h, new BlockPos(7, 2, 1), "brecher");
        AkkuBE akku = setze(h, new BlockPos(1, 2, 7), "akku");
        akku.stromAussen(null).receiveEnergy(12345, false);
        SchwungradBE rad = setze(h, new BlockPos(5, 2, 7), "schwungrad");
        rad.anstossen(spieler(h));
        h.runAfterDelay(10, l::messen);
        h.runAfterDelay(50, () -> {
            l.zentrale().offen(h.getLevel().getGameTime());
            Stand s = l.messen();
            // Rad und Ofen laufen, der Brecher hat nichts zu tun. Das Rad steht auf „läuft aus“, bringt aber noch Strom.
            gleich(2, s.laufen(), "laufen");
            gleich(1, s.warten(), "warten");
            gleich(2, s.stehen(), "stehen");
            gleich(5, s.alle(), "alle");
            pruefe(s.stehend().stream().anyMatch(g -> g.grund().equals("leerenwerk.lage.strom") && g.anzahl() == 1), "Strommangel fehlt: " + s.stehend());
            pruefe(s.stehend().stream().anyMatch(g -> g.grund().equals("leerenwerk.lage.voll") && g.anzahl() == 1), "Voller Ausgang fehlt: " + s.stehend());
            gleich(12345, s.strom().speicher(), "Akku");
            gleich(akku.platz(), s.strom().platz(), "Platz im Akku");
            // Der Test liest an anderer Stelle im Tick ab als die Leitwarte selbst, darum darf ein Tick fehlen oder zu viel sein.
            long soll = laeuft.art().fe();
            pruefe(Math.abs(s.strom().verbraucht() - soll) <= soll / 10, "Der Ofen braucht " + s.strom().verbraucht() + " statt " + soll + " FE je Tick");
            pruefe(s.strom().erzeugt() > 5 && s.strom().erzeugt() < 16, "Das Rad bringt " + s.strom().erzeugt() + " FE je Tick");
            Stand kopie = Stand.lesen(s.nbt(true));
            pruefe(kopie.stehend().equals(s.stehend()) && kopie.posten().equals(s.posten()) && kopie.maschinen().equals(s.maschinen()) && kopie.stoffe().equals(s.stoffe())
                    && kopie.alle() == s.alle() && kopie.strom().verbraucht() == s.strom().verbraucht(), "Beim Verschicken geht etwas verloren");
        });
        // Nach 120 Ticks ist der erste Barren fertig. Gezählt wird er, sobald sein Abschnitt vorbei ist.
        h.runAfterDelay(330, () -> {
            Stand s = l.messen();
            pruefe(s.stoffe().size() == 1 && s.stoffe().getFirst().was() == Items.IRON_INGOT && s.stoffe().getFirst().menge() >= 1 && s.stoffe().getFirst().menge() <= 2, "Produktion: " + s.stoffe());
            h.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
            gleich(4, l.messen().alle(), "alle nach dem Abbau");
            pruefe(l.messen().stoffe().isEmpty(), "Eine abgebaute Maschine zählt noch");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen")
    public static void zaehlwerkIstEineMinute(GameTestHelper h) {
        Zaehlwerk z = new Zaehlwerk();
        long start = 200 * 1000;
        for (long t = start; t < start + 4000; t += 10) {
            z.dazu(Items.IRON_INGOT, 3, t);
        }
        Reference2LongOpenHashMap<Object> summe = new Reference2LongOpenHashMap<>();
        z.sammeln(summe, start + 4000);
        gleich(360, summe.getLong(Items.IRON_INGOT), "Barren je Minute");
        summe.clear();
        z.sammeln(summe, start + 4600);
        gleich(180, summe.getLong(Items.IRON_INGOT), "Barren je Minute nach einer halben Minute Pause");
        summe.clear();
        z.sammeln(summe, start + 9000);
        gleich(0, summe.getLong(Items.IRON_INGOT), "Barren je Minute nach langer Pause");
        h.succeed();
    }

    /** Am Netz zählt auch, was weit weg ist. Was kein Netz hat, zählt nur in der Nähe. */
    @GameTest(template = "anlagen", batch = "leitwarteB", timeoutTicks = 200)
    public static void meNetzZaehltMit(GameTestHelper h) {
        LeitwarteBE l = leitwarte(h, new BlockPos(1, 2, 1), 2);
        for (int i = 2; i < 7; i++) {
            h.setBlock(new BlockPos(i, 2, 1), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        }
        setze(h, new BlockPos(7, 2, 1), "brecher");
        setze(h, new BlockPos(1, 2, 8), "muehle");
        setze(h, new BlockPos(1, 4, 1), "walzwerk");
        h.succeedWhen(() -> {
            Stand s = l.messen();
            pruefe(s.netz(), "Die Leitwarte hängt nicht am Netz");
            gleich(2, s.alle(), "Maschinen am Netz und daneben");
        });
    }

    @GameTest(template = "anlagen", batch = "leitwarteC", timeoutTicks = 200)
    public static void signalBeiStrommangel(GameTestHelper h) {
        h.setBlock(M.west(), Leitwarten.BLOCK.get());
        LeitwarteBE l = leitwarte(h, M, ENG);
        MaschinenBE be = setze(h, new BlockPos(1, 2, 1), "lichtbogenofen");
        be.rein.dazu(new ItemStack(Items.RAW_IRON, 64), false);
        h.runAfterDelay(5, () -> {
            BlockPos neben = h.absolutePos(M.west());
            pruefe(l.breite() == 2, "Der Bildschirm ist nicht zwei breit");
            l.messen();
            gleich(15, h.getLevel().getSignal(neben, Direction.WEST), "Signal bei Strommangel");
            l.signalart(LeitwarteBE.SIGNAL_VOLL);
            gleich(0, h.getLevel().getSignal(neben, Direction.WEST), "Signal, wenn Strommangel nicht zählt");
            l.signalart(LeitwarteBE.SIGNAL_ALLES);
            gleich(15, h.getLevel().getSignal(neben, Direction.WEST), "Signal nach dem Einschalten");
            be.strom.setzen(be.strom.getMaxEnergyStored());
        });
        h.runAfterDelay(10, () -> {
            l.messen();
            gleich(0, h.getLevel().getSignal(h.absolutePos(M), Direction.WEST), "Signal, wenn alles läuft");
            h.succeed();
        });
    }

    @GameTest(template = "anlagen")
    public static void tablettKoppeln(GameTestHelper h) {
        h.setBlock(M, Leitwarten.BLOCK.get());
        h.setBlock(M.west(), Leitwarten.BLOCK.get());
        ItemStack tablett = new ItemStack(Register.item("leittablett"));
        FakePlayer p = spieler(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, tablett);
        BlockPos dort = h.absolutePos(M.west());
        tablett.onItemUseFirst(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(dort), Direction.NORTH, dort, false)));
        pruefe(((LeitwarteBE) h.getBlockEntity(M)).ort().equals(tablett.get(Leitwarten.ZIEL.get())), "Das Tablett kennt die Steuerung nicht");
        h.succeed();
    }

    /** 300 Maschinen auf einmal: Eine Abfrage mit ganzer Liste und das Verpacken bleiben zusammen weit unter einer Millisekunde. */
    @GameTest(template = "anlagen", batch = "leitwarteD", timeoutTicks = 200)
    public static void rechenzeitBei300(GameTestHelper h) {
        List<MaschinenBE> alle = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            MaschinenBE be = setze(h, new BlockPos(i % 9, 2 + i / 81, i / 9 % 9), Inhalt.ALLES.maschinen().get(i % 30).id());
            be.zaehlwerk().dazu(Register.item("barren_zinn"), 5, h.getLevel().getGameTime());
            be.zaehlwerk().dazu(Items.IRON_INGOT, 5, h.getLevel().getGameTime());
            alle.add(be);
        }
        LeitwarteBE l = leitwarte(h, new BlockPos(4, 8, 4), 10);
        h.runAfterDelay(20, () -> {
            l.zentrale().offen(h.getLevel().getGameTime());
            gleich(300, l.messen().maschinen().size(), "Maschinen in der Liste");
            long dauer = 0;
            long packen = 0;
            int groesse = 0;
            for (int i = 0; i < 1500; i++) {
                // Sonst würden die Stromzähler im selben Tick kein zweites Mal gelesen.
                l.zentrale().ruhen();
                long a = System.nanoTime();
                Stand s = l.messen();
                long b = System.nanoTime();
                CompoundTag t = s.nbt(true);
                groesse = t.sizeInBytes();
                if (i >= 500) {
                    dauer += b - a;
                    packen += System.nanoTime() - b;
                }
            }
            double mikro = dauer / 1_000_000d;
            double mikroPacken = packen / 1_000_000d;
            Leerenwerk.LOG.info("LEITWARTE 300 Maschinen: Abfrage {} Mikrosekunden, Verpacken {} Mikrosekunden, {} Byte", mikro, mikroPacken, groesse);
            pruefe(mikro + mikroPacken < 1000, "Eine Abfrage dauert " + (mikro + mikroPacken) + " Mikrosekunden");
            alle.forEach(be -> h.getLevel().removeBlock(be.getBlockPos(), false));
            gleich(0, l.messen().alle(), "Maschinen nach dem Abbau");
            h.succeed();
        });
    }
}
