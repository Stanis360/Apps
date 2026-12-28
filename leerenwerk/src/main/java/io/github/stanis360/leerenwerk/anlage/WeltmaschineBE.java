package io.github.stanis360.leerenwerk.anlage;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Leerenwerk;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.kraftwerk.Leerenwert;
import io.github.stanis360.leerenwerk.maschine.Lager;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/** Das Ziel der Reise: ein Würfel aus Weltgehäuse, der aus Strom jeden Gegenstand macht, von dem eine Vorlage darin liegt. */
public final class WeltmaschineBE extends AnlagenBE implements ICraftingProvider {
    private static final int[] LEISTUNG = {500_000, 2_000_000, 10_000_000, 50_000_000, 250_000_000};
    public static final int OHNE_ENDE = Integer.MAX_VALUE;

    private record Auftrag(Item item, long anzahl) {}

    public final Lager vorlage = new Lager(9, () -> 1, (i, s) -> erlaubt(s), this::vorlageNeu);
    private final Deque<Auftrag> auftraege = new ArrayDeque<>();
    private final Map<AEItemKey, Auftrag> muster = new HashMap<>();
    private boolean gebildet;
    private int pruefpause;
    private int fehltGehaeuse;
    private int fehltGlas;
    private int stoert;
    @Nullable
    private BlockPos falsch;
    /** 0 heißt nur auf Auftrag des Netzes, sonst wird bis zu diesem Vorrat hergestellt. */
    private int vorrat = 1024;
    private int buendel = 1;
    private Item ding = net.minecraft.world.item.Items.AIR;
    private long soll;
    private long gezahlt;
    private boolean auftrag;
    private int reihe;
    private int suchpause;
    private long feJetzt;
    private long hergestellt;

    /** Nur im Client. */
    public boolean gezeigtGebildet;
    @Nullable
    public BlockPos gezeigtFalsch;

    public WeltmaschineBE(BlockPos pos, BlockState state) {
        super("weltmaschine", pos, state, new Mass(0, 9, 0, 0, 0, true, false));
    }

    // ------------------------------------------------------------ Bauform

    /** Die Maschine sitzt mitten in einer Wand und schaut nach außen. */
    public BlockPos mitte() {
        return worldPosition.relative(getBlockState().getValue(MaschinenBlock.FACING).getOpposite(), 2);
    }

    /** 0 Luft im Inneren, 1 Fläche, 2 Kante. */
    private static int art(int x, int y, int z) {
        int n = (Math.abs(x) == 2 ? 1 : 0) + (Math.abs(y) == 2 ? 1 : 0) + (Math.abs(z) == 2 ? 1 : 0);
        return Math.min(n, 2);
    }

    private static Block gehaeuse() {
        return Register.BLOCK.get("weltgehaeuse").get();
    }

    private static Block glas() {
        return Register.BLOCK.get("weltglas").get();
    }

    private boolean richtig(int art, BlockPos p, BlockState s) {
        return switch (art) {
            case 0 -> s.isAir();
            // In den Flächen dürfen auch Kabel, Akkus und andere Anschlüsse sitzen.
            case 1 -> s.is(gehaeuse()) || s.is(glas()) || s.hasBlockEntity();
            default -> s.is(gehaeuse());
        };
    }

    public void pruefen() {
        pruefpause = gebildet ? 40 : 15;
        BlockPos m = mitte();
        fehltGehaeuse = 0;
        fehltGlas = 0;
        stoert = 0;
        falsch = null;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos p = m.offset(x, y, z);
                    if (p.equals(worldPosition)) {
                        continue;
                    }
                    if (!level.isLoaded(p)) {
                        return;
                    }
                    BlockState s = level.getBlockState(p);
                    int art = art(x, y, z);
                    if (richtig(art, p, s)) {
                        continue;
                    }
                    falsch = falsch == null ? p : falsch;
                    if (art == 0 || !s.canBeReplaced()) {
                        stoert++;
                    } else if (art == 1) {
                        fehltGlas++;
                    } else {
                        fehltGehaeuse++;
                    }
                }
            }
        }
        boolean neu = falsch == null;
        if (neu != gebildet) {
            gebildet = neu;
            me.musterNeu();
            merken();
            if (neu) {
                level.playSound(null, m, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2, 0.7f);
                ((ServerLevel) level).sendParticles(ParticleTypes.END_ROD, m.getX() + 0.5, m.getY() + 0.5, m.getZ() + 0.5, 200, 2.5, 2.5, 2.5, 0.05);
            } else {
                level.playSound(null, m, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2, 0.7f);
            }
        }
    }

    public boolean gebildet() {
        return gebildet;
    }

    /** Setzt fehlende Blöcke aus dem Inventar. In die Flächen kommt zuerst Glas, solange welches da ist. */
    public int bauen(ServerPlayer p) {
        BlockPos m = mitte();
        int gesetzt = 0;
        for (int y = -2; y <= 2; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos hier = m.offset(x, y, z);
                    int art = art(x, y, z);
                    BlockState da = level.getBlockState(hier);
                    if (art == 0 || hier.equals(worldPosition) || richtig(art, hier, da) || !da.canBeReplaced() || !level.isInWorldBounds(hier) || !level.mayInteract(p, hier)) {
                        continue;
                    }
                    Block was = art == 1 && hat(p, glas()) ? glas() : hat(p, gehaeuse()) ? gehaeuse() : null;
                    if (was == null || !level.isUnobstructed(was.defaultBlockState(), hier, CollisionContext.empty())) {
                        continue;
                    }
                    level.setBlock(hier, was.defaultBlockState(), 3);
                    if (!p.hasInfiniteMaterials()) {
                        p.getInventory().clearOrCountMatchingItems(s -> s.is(was.asItem()), 1, p.inventoryMenu.getCraftSlots());
                    }
                    gesetzt++;
                }
            }
        }
        if (gesetzt > 0) {
            level.playSound(null, worldPosition, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1, 1);
        }
        p.displayClientMessage(Component.translatable(gesetzt > 0 ? "leerenwerk.welt.gebaut" : "leerenwerk.welt.nichts", gesetzt), true);
        pruefen();
        return gesetzt;
    }

    private static boolean hat(ServerPlayer p, Block b) {
        return p.hasInfiniteMaterials() || p.getInventory().contains(new ItemStack(b));
    }

    // ------------------------------------------------------------ Preis

    /** Gegenstände mit eigenen Daten, etwa gefüllte Behälter, lassen sich nicht kopieren. */
    /** Die Belohnungen der Großaufträge muss man sich verdienen. */
    private static final java.util.Set<String> STERNE = java.util.Set.of("sternsiegel", "leerenstern", "sternenherz", "sternakku", "modul_stern");

    public static boolean erlaubt(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return !s.isEmpty() && s.getComponentsPatch().isEmpty() && !(s.getItem() instanceof GameMasterBlockItem) && !id.contains("creative") && !id.equals("bedrock") && !id.equals("weltmaschine") && !STERNE.contains(id);
    }

    /** FE für ein Stück. Nie weniger, als an Strom darin steckt, sonst würden gepresste Blöcke im Leerenkraftwerk zur Stromquelle. */
    public static long preis(Level level, Item item) {
        return Math.max(preis(item), (long) Math.ceil(Leerenwert.aufwand(level, item)));
    }

    private static long preis(Item item) {
        long f = switch (new ItemStack(item).getRarity()) {
            case COMMON -> 1;
            case UNCOMMON -> 5;
            case RARE -> 25;
            case EPIC -> 100;
        };
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (id.getNamespace().equals(Leerenwerk.ID)) {
            String gruppe = Inhalt.ALLES.gruppen().getOrDefault(id.getPath(), "");
            char ende = id.getPath().charAt(id.getPath().length() - 1);
            if (gruppe.equals("welt")) {
                f *= 1000;
            } else if (id.getPath().equals("nullkern")) {
                f *= 200;
            } else if (id.getPath().equals("quantenkern")) {
                f *= 40;
            } else if ((gruppe.equals("elektronik") || gruppe.equals("technik")) && ende >= '3' && ende <= '5') {
                f *= ende == '3' ? 4 : ende == '4' ? 20 : 100;
            }
        }
        return f * 1_000_000;
    }

    @Override
    protected long stromPlatz() {
        return Math.max(4_000_000L, LEISTUNG[stufe() - 1] * 8L);
    }

    private void vorlageNeu() {
        suchpause = 0;
        me.musterNeu();
        merken();
    }

    // ------------------------------------------------------------ Arbeit

    @Override
    protected boolean arbeiten() {
        if (pruefpause-- <= 0) {
            pruefen();
        }
        feJetzt = 0;
        if (!gebildet) {
            lage = "bau";
            if (falsch != null && level.getGameTime() % 10 == 0) {
                ((ServerLevel) level).sendParticles(ParticleTypes.END_ROD, falsch.getX() + 0.5, falsch.getY() + 0.5, falsch.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.01);
            }
            return false;
        }
        if (!fertig.isEmpty()) {
            lage = "voll";
            return false;
        }
        if (soll <= 0 && suchpause-- <= 0) {
            suchpause = 10;
            waehlen();
        }
        if (soll <= 0) {
            return false;
        }
        long preis = preis(level, ding);
        feJetzt = strom.weg((int) Math.min(LEISTUNG[stufe() - 1], soll * preis - gezahlt), false);
        gezahlt += feJetzt;
        lage = feJetzt == 0 && gezahlt < preis ? "strom" : "laeuft";
        int n = (int) Math.min(soll, gezahlt / preis);
        if (n > 0) {
            gezahlt -= n * preis;
            soll -= n;
            hergestellt += n;
            fuersNetz = auftrag;
            fertig.add(new ItemStack(ding, n));
            zaehlwerk.dazu(ding, n, level.getGameTime());
            if (soll <= 0) {
                gezahlt = 0;
                suchpause = 0;
            }
            liefern();
        }
        merken();
        return feJetzt > 0;
    }

    /** Aufträge gehen vor, danach kommen die Vorlagen reihum dran. */
    private void waehlen() {
        Auftrag a = auftraege.poll();
        if (a != null) {
            ding = a.item();
            soll = a.anzahl();
            auftrag = true;
            return;
        }
        lage = "vorlage";
        for (int i = 0; i < 9; i++) {
            ItemStack v = vorlage.getStackInSlot((reihe + i) % 9);
            if (v.isEmpty()) {
                continue;
            }
            lage = "wartet";
            if (vorrat == 0) {
                continue;
            }
            boolean netz = insNetz && me.verbunden();
            // Je Runde höchstens Arbeit für eine Sekunde, damit alle Vorlagen drankommen.
            long n = Math.min(4096, Math.max(1, LEISTUNG[stufe() - 1] * 20L / preis(level, v.getItem())));
            if (netz) {
                n = Math.min(n, vorrat - me.bestand(v));
            } else {
                int liegt = raus.alles().stream().filter(s -> s.is(v.getItem())).mapToInt(ItemStack::getCount).sum();
                n = Math.min(Math.min(n, vorrat - liegt), n - raus.dazu(new ItemStack(v.getItem(), (int) n), true).getCount());
            }
            if (n > 0) {
                ding = v.getItem();
                soll = n;
                auftrag = false;
                reihe = (reihe + i + 1) % 9;
                return;
            }
        }
    }

    // ------------------------------------------------------------ Muster fürs ME-Netz

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        muster.clear();
        List<IPatternDetails> liste = new ArrayList<>();
        if (gebildet) {
            List<GenericStack> ein = List.of(new GenericStack(AEItemKey.of(Register.item("leerenstaub")), 1));
            for (ItemStack v : vorlage.alles()) {
                if (v.isEmpty()) {
                    continue;
                }
                IPatternDetails d = PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(ein, List.of(new GenericStack(AEItemKey.of(v), buendel))), level);
                if (d != null && muster.put(d.getDefinition(), new Auftrag(v.getItem(), buendel)) == null) {
                    liste.add(d);
                }
            }
        }
        return liste;
    }

    @Override
    public boolean pushPattern(IPatternDetails d, KeyCounter[] zutaten) {
        Auftrag a = muster.get(d.getDefinition());
        if (a == null || !gebildet || !me.verbunden() || isBusy()) {
            return false;
        }
        Auftrag letzter = auftraege.peekLast();
        if (letzter != null && letzter.item() == a.item()) {
            auftraege.pollLast();
            a = new Auftrag(a.item(), a.anzahl() + letzter.anzahl());
        }
        auftraege.add(a);
        suchpause = 0;
        merken();
        return true;
    }

    @Override
    public boolean isBusy() {
        return offen() >= 4096;
    }

    private long offen() {
        return auftraege.stream().mapToLong(Auftrag::anzahl).sum() + (auftrag ? soll : 0);
    }

    // ------------------------------------------------------------ Menü

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        switch (was) {
            case "bauen" -> bauen(p);
            case "vorrat" -> {
                vorrat = Math.max(0, wert);
                suchpause = 0;
                merken();
            }
            case "buendel" -> {
                buendel = Math.clamp(wert, 1, 1024);
                vorlageNeu();
            }
            default -> { }
        }
    }

    @Override
    public void faecher(AnlagenMenu m) {
        for (int i = 0; i < 9; i++) {
            m.fach(vorlage, i, 24 + i % 3 * 18, 34 + i / 3 * 18, true);
        }
        for (int i = 0; i < 9; i++) {
            m.fach(raus, i, 166 + i % 3 * 18, 34 + i / 3 * 18, false);
        }
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putBoolean("gebildet", gebildet);
        t.putInt("fehltGehaeuse", fehltGehaeuse);
        t.putInt("fehltGlas", fehltGlas);
        t.putInt("stoert", stoert);
        if (falsch != null) {
            t.putIntArray("falsch", new int[] {falsch.getX(), falsch.getY(), falsch.getZ()});
        }
        t.putInt("vorrat", vorrat);
        t.putInt("buendel", buendel);
        t.putLong("fe", feJetzt);
        t.putLong("feMax", LEISTUNG[stufe() - 1]);
        t.putString("ding", soll > 0 ? BuiltInRegistries.ITEM.getKey(ding).toString() : "");
        t.putLong("soll", soll);
        t.putFloat("fortschritt", soll > 0 ? (float) ((double) gezahlt / preis(level, ding)) : 0);
        t.putLong("offen", offen());
        t.putLong("hergestellt", hergestellt);
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putBoolean("gebildet", gebildet);
        if (falsch != null) {
            t.put("falsch", NbtUtils.writeBlockPos(falsch));
        }
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigtGebildet = t.getBoolean("gebildet");
        gezeigtFalsch = NbtUtils.readBlockPos(t, "falsch").orElse(null);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.put("vorlage", vorlage.serializeNBT(p));
        t.putInt("vorrat", vorrat);
        t.putInt("buendel", buendel);
        t.putLong("hergestellt", hergestellt);
        ListTag l = new ListTag();
        if (soll > 0) {
            t.putLong("gezahlt", gezahlt);
        }
        if (soll > 0 && auftrag) {
            l.add(schreiben(new Auftrag(ding, soll)));
        }
        auftraege.forEach(a -> l.add(schreiben(a)));
        t.put("auftraege", l);
    }

    private static CompoundTag schreiben(Auftrag a) {
        CompoundTag c = new CompoundTag();
        c.putString("item", BuiltInRegistries.ITEM.getKey(a.item()).toString());
        c.putLong("anzahl", a.anzahl());
        return c;
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        vorlage.deserializeNBT(p, t.getCompound("vorlage"));
        vorrat = t.contains("vorrat") ? t.getInt("vorrat") : 1024;
        buendel = Math.max(1, t.getInt("buendel"));
        hergestellt = t.getLong("hergestellt");
        // Der laufende Vorgang beginnt neu, was dafür schon bezahlt war, zählt weiter.
        gezahlt = t.getLong("gezahlt");
        soll = 0;
        auftraege.clear();
        for (Tag tag : t.getList("auftraege", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) tag;
            auftraege.add(new Auftrag(BuiltInRegistries.ITEM.get(ResourceLocation.parse(c.getString("item"))), c.getLong("anzahl")));
        }
    }
}
