package io.github.stanis360.leerenwerk.test;

import appeng.api.config.Actionable;
import appeng.api.implementations.items.IAEItemPowerStorage;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.storage.DriveBlockEntity;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.anlage.AkkuBE;
import io.github.stanis360.leerenwerk.ausruestung.Anzug;
import io.github.stanis360.leerenwerk.ausruestung.Ausruestung;
import io.github.stanis360.leerenwerk.ausruestung.BohrerItem;
import io.github.stanis360.leerenwerk.ausruestung.Einbau;
import io.github.stanis360.leerenwerk.ausruestung.Geraet;
import io.github.stanis360.leerenwerk.ausruestung.Modul;
import io.github.stanis360.leerenwerk.ausruestung.Werkstattblick;
import io.github.stanis360.leerenwerk.maschine.MaschinenBE;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Reinraumanzug und Akkubohrer. */
@GameTestHolder(Leerenwerk.ID)
@PrefixGameTestTemplate(false)
public final class AusruestungTests {
    private static final BlockPos WAND = new BlockPos(4, 4, 5);

    private AusruestungTests() {}

    private static void pruefe(boolean ok, String text) {
        if (!ok) {
            throw new GameTestAssertException(text);
        }
    }

    private static ServerPlayer spieler(GameTestHelper h) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "pruefer"));
        p.setGameMode(GameType.SURVIVAL);
        // Steht drei Blöcke vor der Wand und schaut mitten darauf.
        BlockPos o = h.absolutePos(WAND.north(3));
        p.moveTo(o.getX() + 0.5, o.getY() + 0.5 - p.getEyeHeight(), o.getZ() + 0.5, 0, 0);
        p.setOnGround(true);
        return p;
    }

    private static ItemStack teil(String id, int stufe, boolean voll, Modul... module) {
        ItemStack s = new ItemStack(Register.item(id));
        if (stufe > 1) {
            s.set(Register.STUFE.get(), stufe);
        }
        for (Modul m : module) {
            pruefe(Geraet.einbauen(s, m), m + " geht nicht in " + id);
        }
        if (voll) {
            Geraet.setzen(s, Integer.MAX_VALUE);
        }
        return s;
    }

    /** Klickt wie im Inventar mit etwas am Zeiger auf das Teil und gibt zurück, was danach am Zeiger hängt. */
    private static ItemStack klick(ServerPlayer p, ItemStack s, ItemStack zeiger, ClickAction art) {
        SimpleContainer c = new SimpleContainer(s);
        ItemStack[] hand = {zeiger};
        s.overrideOtherStackedOnMe(zeiger, new Slot(c, 0, 0, 0), art, p, new SlotAccess() {
            @Override
            public ItemStack get() {
                return hand[0];
            }

            @Override
            public boolean set(ItemStack neu) {
                hand[0] = neu;
                return true;
            }
        });
        return hand[0];
    }

    private static ItemStack modul(Modul m) {
        return new ItemStack(Register.item(m.id()));
    }

    // ------------------------------------------------------------ Strom

    @GameTest(template = "anlagen")
    public static void geraetLaedtUndEntlaedt(GameTestHelper h) {
        for (String id : Ausruestung.GERAETE) {
            ItemStack s = teil(id, 1, false);
            IEnergyStorage z = s.getCapability(Capabilities.EnergyStorage.ITEM);
            pruefe(z != null && z.getMaxEnergyStored() == 100_000 && z.canReceive(), id + " hat keinen Speicher");
            pruefe(z.receiveEnergy(30_000, true) == 30_000 && z.getEnergyStored() == 0, "Die Probe darf nichts laden");
            pruefe(z.receiveEnergy(30_000, false) == 30_000 && Geraet.strom(s) == 30_000, id + " lädt nicht");
            pruefe(z.receiveEnergy(1_000_000, false) == 70_000 && z.receiveEnergy(1, false) == 0, "Mehr als voll geht nicht");
            pruefe(z.extractEnergy(1000, false) == 0, "Herausziehen darf niemand");
            // Die Ladestation von AE2 rechnet in AE, eines davon sind zwei FE.
            Geraet.setzen(s, 0);
            IAEItemPowerStorage ae = (IAEItemPowerStorage) s.getItem();
            pruefe(ae.injectAEPower(s, 100, Actionable.MODULATE) == 0 && Geraet.strom(s) == 200 && ae.getAEMaxPower(s) == 50_000, "AE2 lädt " + id + " falsch");
            pruefe(Geraet.zahle(s, 150) && Geraet.strom(s) == 50 && !Geraet.zahle(s, 51) && Geraet.strom(s) == 50, "Bezahlen stimmt nicht");
            Geraet.verbrauche(s, 80);
            pruefe(Geraet.strom(s) == 0 && !s.has(Ausruestung.STROM.get()), "Leer heißt ohne Eintrag");
        }
        h.succeed();
    }

    @GameTest(template = "anlagen")
    public static void akkuLaedtPerKlick(GameTestHelper h) {
        h.setBlock(WAND, Register.BLOCK.get("akku").get());
        AkkuBE akku = h.getBlockEntity(WAND);
        akku.stromAussen(null).receiveEnergy(130_000, false);
        ServerPlayer p = spieler(h);
        ItemStack s = teil("akkubohrer", 1, false);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        BlockPos ort = h.absolutePos(WAND);
        UseOnContext ctx = new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ort), Direction.NORTH, ort, false));
        s.onItemUseFirst(ctx);
        pruefe(Geraet.strom(s) == 100_000 && akku.da() == 30_000, "Bohrer hat " + Geraet.strom(s) + ", Akku " + akku.da());
        pruefe(!s.onItemUseFirst(ctx).consumesAction(), "Voll geladen soll der Klick das Menü öffnen");
        h.succeed();
    }

    // ------------------------------------------------------------ Module und Stufen

    @GameTest(template = "anlagen")
    public static void moduleReinUndRaus(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        ItemStack helm = teil("reinraumhelm", 1, true);
        ItemStack zeiger = modul(Modul.NACHTSICHT).copyWithCount(3);
        klick(p, helm, zeiger, ClickAction.PRIMARY);
        pruefe(zeiger.getCount() == 2 && Geraet.an(helm, Modul.NACHTSICHT), "Nachtsicht ist nicht drin");
        klick(p, helm, zeiger, ClickAction.PRIMARY);
        klick(p, helm, modul(Modul.ATMUNG), ClickAction.PRIMARY);
        pruefe(zeiger.getCount() == 2 && Geraet.einbau(helm).plaetze().size() == 1, "Stufe 1 hat nur einen Platz");
        // Ausbauen im Inventar, nur mit dem nächsten Satz
        ItemStack satz3 = new ItemStack(Register.item("ausbau_3"));
        klick(p, helm, satz3, ClickAction.PRIMARY);
        pruefe(Geraet.stufe(helm) == 1 && satz3.getCount() == 1, "Stufe 2 darf man nicht überspringen");
        for (int n = 2; n <= 5; n++) {
            ItemStack satz = new ItemStack(Register.item("ausbau_" + n));
            klick(p, helm, satz, ClickAction.PRIMARY);
            pruefe(Geraet.stufe(helm) == n && satz.isEmpty() && Geraet.speicher(helm) == Geraet.SPEICHER[n - 1], "Ausbau auf Stufe " + n);
        }
        klick(p, helm, zeiger, ClickAction.PRIMARY);
        klick(p, helm, modul(Modul.TEMPO), ClickAction.PRIMARY);
        pruefe(Geraet.einbau(helm).plaetze().size() == 1, "Doppelt oder falsch darf nichts hinein");
        klick(p, helm, modul(Modul.ZUSATZAKKU), ClickAction.PRIMARY);
        klick(p, helm, modul(Modul.ZUSATZAKKU), ClickAction.SECONDARY);
        pruefe(Geraet.speicher(helm) == 3 * Geraet.SPEICHER[4], "Zwei Zusatzakkus verdreifachen den Speicher");
        Geraet.setzen(helm, Integer.MAX_VALUE);
        pruefe(klick(p, helm, ItemStack.EMPTY, ClickAction.PRIMARY).isEmpty(), "Linksklick nimmt das Teil, nicht das Modul");
        pruefe(klick(p, helm, ItemStack.EMPTY, ClickAction.SECONDARY).is(Register.item("zusatzakku")) && Geraet.strom(helm) == 2 * Geraet.SPEICHER[4], "Zu viel Strom muss mit dem Akku weg");
        klick(p, helm, ItemStack.EMPTY, ClickAction.SECONDARY);
        pruefe(klick(p, helm, ItemStack.EMPTY, ClickAction.SECONDARY).is(Register.item("anzugmodul_nachtsicht")) && !helm.has(Ausruestung.EINBAU.get()), "Nachtsicht kommt nicht heraus");
        // Glück und Behutsam schließen sich aus
        ItemStack bohrer = teil("akkubohrer", 3, true, Modul.GLUECK);
        pruefe(!Geraet.einbauen(bohrer, Modul.BEHUTSAM), "Glück und Behutsam zusammen");
        for (Modul m : Modul.values()) {
            pruefe(Register.ITEM.containsKey(m.id()) && Modul.von(m.id()) == m, "Kein Gegenstand für " + m);
        }
        h.succeed();
    }

    @GameTest(template = "anlagen")
    public static void stufenSchutzUndLeererAkku(GameTestHelper h) {
        double[] vorher = {0, 0, 0, 0};
        String[] ids = {"reinraumhelm", "reinraumjacke", "reinraumhose", "reinraumstiefel"};
        for (int n = 1; n <= 5; n++) {
            for (int i = 0; i < 4; i++) {
                double[] wert = {0};
                teil(ids[i], n, true).getAttributeModifiers().forEach(PLAETZE[i], (a, m) -> wert[0] += a.is(Attributes.ARMOR) ? m.amount() : 0);
                double[] leer = {0};
                teil(ids[i], n, false).getAttributeModifiers().forEach(PLAETZE[i], (a, m) -> leer[0] += a.is(Attributes.ARMOR) ? m.amount() : 0);
                pruefe(wert[0] >= vorher[i] && leer[0] > 0 && leer[0] < wert[0], ids[i] + " Stufe " + n + ": " + wert[0] + ", leer " + leer[0]);
                vorher[i] = wert[0];
            }
        }
        ServerPlayer p = spieler(h);
        ItemStack helm = teil("reinraumhelm", 2, true, Modul.NACHTSICHT);
        p.setItemSlot(EquipmentSlot.HEAD, helm);
        Anzug.sekunde(p);
        pruefe(p.hasEffect(MobEffects.NIGHT_VISION) && Geraet.strom(helm) < Geraet.speicher(helm), "Nachtsicht wirkt nicht oder kostet nichts");
        Ausruestung.schalten(p, 0, 0);
        pruefe(!p.hasEffect(MobEffects.NIGHT_VISION) && !Geraet.an(helm, Modul.NACHTSICHT), "Ausgeschaltet muss sie sofort weg sein");
        Ausruestung.schalten(p, 0, 0);
        pruefe(p.hasEffect(MobEffects.NIGHT_VISION), "Wieder an");
        Geraet.setzen(helm, 0);
        Anzug.sekunde(p);
        pruefe(!p.hasEffect(MobEffects.NIGHT_VISION), "Ohne Strom keine Nachtsicht");
        ItemStack bohrer = teil("akkubohrer", 3, false);
        pruefe(bohrer.getDestroySpeed(Blocks.STONE.defaultBlockState()) == 1 && !bohrer.isCorrectToolForDrops(Blocks.STONE.defaultBlockState()), "Ein leerer Bohrer bohrt nicht");
        pruefe(!helm.isDamageableItem() && !bohrer.isDamageableItem(), "Nichts davon geht kaputt");
        h.succeed();
    }

    private static final EquipmentSlot[] PLAETZE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @GameTest(template = "anlagen")
    public static void moduleAlsAttribute(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        double lauf = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        ItemStack hose = teil("reinraumhose", 1, true, Modul.TEMPO);
        hose.getAttributeModifiers().forEach(EquipmentSlot.LEGS, (a, m) -> {
            if (a.is(Attributes.MOVEMENT_SPEED)) {
                p.getAttribute(a).addTransientModifier(m);
            }
        });
        pruefe(p.getAttributeValue(Attributes.MOVEMENT_SPEED) > lauf * 1.25, "Tempo wirkt nicht");
        hose.set(Ausruestung.EINBAU.get(), new Einbau(java.util.List.of(new Einbau.Platz("gibt_es_nicht", true))));
        boolean[] tempo = {false};
        hose.getAttributeModifiers().forEach(EquipmentSlot.LEGS, (a, m) -> tempo[0] |= a.is(Attributes.MOVEMENT_SPEED));
        pruefe(!tempo[0], "Unbekannte Module dürfen nichts tun");
        h.succeed();
    }

    // ------------------------------------------------------------ Schild, Dämpfer, Versorger, Lader

    private static float schaden(ServerPlayer p, float menge) {
        LivingDamageEvent.Pre e = new LivingDamageEvent.Pre(p, new DamageContainer(p.damageSources().generic(), menge));
        NeoForge.EVENT_BUS.post(e);
        return e.getNewDamage();
    }

    @GameTest(template = "anlagen")
    public static void schildUndDaempfer(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        pruefe(schaden(p, 10) == 10, "Ohne Schild kommt alles durch");
        ItemStack jacke = teil("reinraumjacke", 1, true, Modul.KRAFTSCHILD);
        p.setItemSlot(EquipmentSlot.CHEST, jacke);
        float rest = schaden(p, 10);
        int weg = Geraet.speicher(jacke) - Geraet.strom(jacke);
        pruefe(Math.abs(rest - 5) < 0.01 && weg >= 2000 && weg < 3000, "Es bleiben " + rest + " für " + weg + " FE");
        Geraet.setzen(jacke, 400);
        pruefe(Math.abs(schaden(p, 10) - 9) < 0.01 && Geraet.strom(jacke) == 0, "Fast leer fängt er nur, was der Strom hergibt");
        pruefe(schaden(p, 10) == 10, "Leer fängt er nichts");
        ItemStack stiefel = teil("reinraumstiefel", 1, true, Modul.DAEMPFER);
        p.setItemSlot(EquipmentSlot.FEET, stiefel);
        LivingFallEvent f = new LivingFallEvent(p, 30, 1);
        NeoForge.EVENT_BUS.post(f);
        pruefe(f.getDamageMultiplier() == 0 && Geraet.strom(stiefel) < Geraet.speicher(stiefel), "Der Dämpfer dämpft nicht");
        h.succeed();
    }

    @GameTest(template = "anlagen")
    public static void versorgerUndRueckenlader(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        ItemStack jacke = teil("reinraumjacke", 2, true, Modul.VERSORGER, Modul.RUECKENLADER);
        p.setItemSlot(EquipmentSlot.CHEST, jacke);
        ItemStack bohrer = teil("akkubohrer", 1, false);
        p.getInventory().setItem(5, bohrer);
        p.getFoodData().setFoodLevel(10);
        Anzug.sekunde(p);
        pruefe(p.getFoodData().getFoodLevel() == 20, "Noch hungrig: " + p.getFoodData().getFoodLevel());
        pruefe(Geraet.strom(bohrer) == 80_000, "Im Bohrer sind " + Geraet.strom(bohrer));
        pruefe(Geraet.strom(jacke) == 400_000 - 80_000 - 10 * 1800, "In der Jacke sind " + Geraet.strom(jacke));
        h.succeed();
    }

    // ------------------------------------------------------------ Bohrer

    private static void wand(GameTestHelper h) {
        BlockPos.betweenClosed(WAND.offset(-3, -3, 0), WAND.offset(3, 3, 0)).forEach(q -> h.setBlock(q, Blocks.STONE));
    }

    private static int steine(GameTestHelper h) {
        int[] n = {0};
        BlockPos.betweenClosed(WAND.offset(-3, -3, 0), WAND.offset(3, 3, 0)).forEach(q -> n[0] += h.getBlockState(q).is(Blocks.STONE) ? 1 : 0);
        return n[0];
    }

    @GameTest(template = "anlagen")
    public static void flaechenabbau(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        ItemStack bohrer = teil("akkubohrer", 4, true);
        p.setItemInHand(InteractionHand.MAIN_HAND, bohrer);
        BlockPos mitte = h.absolutePos(WAND);
        wand(h);
        p.gameMode.destroyBlock(mitte);
        pruefe(steine(h) == 48, "1x1 lässt " + steine(h));
        wand(h);
        Ausruestung.schalten(p, Ausruestung.FLAECHE_WEITER, 1);
        // Eine Kiste und Grundgestein mitten in der Fläche bleiben stehen
        h.setBlock(WAND.east(), Blocks.CHEST);
        h.setBlock(WAND.west(), Blocks.BEDROCK);
        int vorher = Geraet.strom(bohrer);
        p.gameMode.destroyBlock(mitte);
        pruefe(steine(h) == 40 && h.getBlockState(WAND.east()).is(Blocks.CHEST) && h.getBlockState(WAND.west()).is(Blocks.BEDROCK), "3x3 lässt " + steine(h));
        pruefe(vorher - Geraet.strom(bohrer) == 7 * Geraet.kosten(bohrer, 70), "Sieben Blöcke kosten " + (vorher - Geraet.strom(bohrer)));
        Ausruestung.schalten(p, Ausruestung.FLAECHE_WEITER, 1);
        wand(h);
        p.gameMode.destroyBlock(mitte);
        pruefe(steine(h) == 24, "5x5 lässt " + steine(h));
        // Wer einen Block schützt, schützt ihn auch in der Fläche
        wand(h);
        BlockPos geschuetzt = h.absolutePos(WAND.above());
        Consumer<BlockEvent.BreakEvent> schutz = e -> {
            if (e.getPos().equals(geschuetzt)) {
                e.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.BreakEvent.class, schutz);
        p.gameMode.destroyBlock(mitte);
        NeoForge.EVENT_BUS.unregister(schutz);
        pruefe(steine(h) == 25 && h.getBlockState(WAND.above()).is(Blocks.STONE), "Der geschützte Block ist weg");
        // Geht der Strom aus, hört die Fläche auf
        wand(h);
        Geraet.setzen(bohrer, 2 * Geraet.kosten(bohrer, 70));
        p.gameMode.destroyBlock(mitte);
        pruefe(steine(h) == 47 && Geraet.strom(bohrer) == 0, "Mit Strom für zwei Blöcke fehlen " + (49 - steine(h)));
        h.succeed();
    }

    @GameTest(template = "anlagen")
    public static void glueckUndBehutsam(GameTestHelper h) {
        var alle = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack glueck = teil("akkubohrer", 3, true, Modul.GLUECK);
        pruefe(glueck.getEnchantmentLevel(alle.getOrThrow(Enchantments.FORTUNE)) == 3 && !glueck.isEnchanted(), "Glück fehlt");
        ServerPlayer p = spieler(h);
        ItemStack behutsam = teil("akkubohrer", 3, true, Modul.BEHUTSAM);
        p.setItemInHand(InteractionHand.MAIN_HAND, behutsam);
        h.setBlock(WAND, Blocks.STONE);
        p.gameMode.destroyBlock(h.absolutePos(WAND));
        h.assertItemEntityPresent(Items.STONE, WAND, 2);
        pruefe(teil("akkubohrer", 1, true).isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()) && !teil("akkubohrer", 1, true).isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState())
                && teil("akkubohrer", 2, true).isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "Abbaustufen stimmen nicht");
        h.succeed();
    }

    @GameTest(template = "anlagen", timeoutTicks = 400)
    public static void senderLegtInsNetz(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        BlockPos maschine = new BlockPos(1, 2, 1);
        h.setBlock(maschine, Register.BLOCK.get("brecher").get());
        h.setBlock(maschine.above(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        h.setBlock(maschine.above(2), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:drive")));
        DriveBlockEntity laufwerk = h.getBlockEntity(maschine.above(2));
        laufwerk.getInternalInventory().addItems(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_64k"))));
        ItemStack bohrer = teil("akkubohrer", 2, true, Modul.ME_SENDER);
        bohrer.set(Ausruestung.FLAECHE.get(), 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, bohrer);
        p.setShiftKeyDown(true);
        BlockPos ort = h.absolutePos(maschine);
        bohrer.onItemUseFirst(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ort), Direction.NORTH, ort, false)));
        p.setShiftKeyDown(false);
        pruefe(GlobalPos.of(h.getLevel().dimension(), ort).equals(bohrer.get(Ausruestung.NETZ.get())), "Nicht verknüpft");
        MaschinenBE be = h.getBlockEntity(maschine);
        wand(h);
        boolean[] los = {false};
        h.succeedWhen(() -> {
            pruefe(be.me().verbunden(), "Netz noch nicht bereit");
            if (!los[0]) {
                los[0] = true;
                p.gameMode.destroyBlock(h.absolutePos(WAND));
            }
            long n = be.me().knoten().getGrid().getStorageService().getInventory().extract(AEItemKey.of(Items.COBBLESTONE), 100, Actionable.SIMULATE, IActionSource.ofMachine(be.me()));
            pruefe(n == 9, "Im Netz liegen " + n);
            h.assertItemEntityNotPresent(Items.COBBLESTONE, WAND, 4);
        });
    }

    @GameTest(template = "anlagen")
    public static void maschineBehaeltDatenBeimAbbau(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        ItemStack bohrer = teil("akkubohrer", 2, true);
        p.setItemInHand(InteractionHand.MAIN_HAND, bohrer);
        h.setBlock(WAND, Register.BLOCK.get("brecher").get().defaultBlockState().setValue(MaschinenBlock.STUFE, 3));
        MaschinenBE be = h.getBlockEntity(WAND);
        be.strom.setzen(4321);
        pruefe(be.getBlockState().getDestroyProgress(p, h.getLevel(), h.absolutePos(WAND)) > 0.5f, "Eine Maschine soll in zwei Ticks weg sein");
        p.gameMode.destroyBlock(h.absolutePos(WAND));
        ItemStack da = p.getInventory().items.stream().filter(s -> s.is(Register.item("brecher"))).findFirst().orElse(ItemStack.EMPTY);
        pruefe(!da.isEmpty() && da.get(Register.STUFE.get()) == 3 && da.get(DataComponents.BLOCK_ENTITY_DATA).copyTag().getInt("strom") == 4321, "Im Inventar liegt nicht die ganze Maschine");
        h.succeed();
    }

    // ------------------------------------------------------------ Werkstattblick

    @GameTest(template = "anlagen", timeoutTicks = 200)
    public static void werkstattblickNenntDenGrund(GameTestHelper h) {
        ServerPlayer p = spieler(h);
        h.setBlock(WAND, Register.BLOCK.get("brecher").get());
        h.setBlock(WAND.east(2), Register.BLOCK.get("brecher").get());
        MaschinenBE ohneStrom = h.getBlockEntity(WAND);
        ohneStrom.rein.insertItem(0, new ItemStack(Items.RAW_IRON, 4), false);
        h.succeedWhen(() -> {
            var halte = Werkstattblick.suche(p).stream().filter(x -> x.ort().closerThan(h.absolutePos(WAND), 4)).toList();
            pruefe(halte.size() == 1 && halte.getFirst().ort().equals(h.absolutePos(WAND)) && halte.getFirst().art() == Werkstattblick.Art.STROM, "Gesehen: " + halte);
        });
    }
}
