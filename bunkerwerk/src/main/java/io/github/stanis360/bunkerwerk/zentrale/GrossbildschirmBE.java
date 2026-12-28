package io.github.stanis360.bunkerwerk.zentrale;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Ein Stück Bildwand. Gleich ausgerichtete Nachbarn teilen sich in Rechtecke auf; der Block oben links (von vorn gesehen) führt und zeichnet das ganze Bild.
 */
public final class GrossbildschirmBE extends WerksBE {
    public static final int BREITESTE = 9;
    public static final int HOECHSTE = 5;
    /** Reichweite des Bildes in Blöcken. */
    public static final int WEITE = 48;

    /** Was die Wand zeigt. Texte: {@code text.bunkerwerk.wand.<name>}. */
    public enum Ansicht {
        UEBERSICHT, STROM, MASCHINEN, HALLEN, STOERUNGEN, WARE;

        public Component text() {
            return Component.translatable("text.bunkerwerk.wand." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    private boolean pruefen = true;
    /** Der führende Block, zunächst man selbst. */
    private BlockPos fuehrung;
    private int breite = 1;
    private int hoehe = 1;
    private Ansicht ansicht = Ansicht.UEBERSICHT;
    @Nullable
    private AEKey ware;
    private CompoundTag gesendet = new CompoundTag();
    private long gesendetUm;

    /** Nur auf dem Client: letztes Bild, wann es kam und wann das erste kam. */
    public CompoundTag bild = new CompoundTag();
    public long bildUm = Long.MIN_VALUE / 2;
    public long hochgefahren = Long.MIN_VALUE / 2;

    public GrossbildschirmBE(BlockPos pos, BlockState s) {
        super(ZentralenRegister.GROSSBILDSCHIRM_BE.get(), pos, s);
        fuehrung = pos;
    }

    public boolean fuehrt() {
        return fuehrung.equals(worldPosition);
    }

    public int breite() {
        return breite;
    }

    public int hoehe() {
        return hoehe;
    }

    public Ansicht ansicht() {
        return ansicht;
    }

    public Direction seite() {
        return getBlockState().getValue(ZentralenBlock.SEITE);
    }

    /** Nach rechts, wenn man davor steht. */
    public static Direction rechts(Direction seite) {
        return seite.getCounterClockWise();
    }

    // ------------------------------------------------------------ Bildwand

    void wandPruefen() {
        pruefen = true;
    }

    @Nullable
    private static GrossbildschirmBE teil(Level l, BlockPos p, Direction seite) {
        return l.isLoaded(p) && l.getBlockEntity(p) instanceof GrossbildschirmBE b && !b.isRemoved() && b.seite() == seite ? b : null;
    }

    /** Teilt alles Zusammenhängende in Rechtecke: immer oben links anfangen, so weit nach rechts wie möglich, dann so weit nach unten, wie die Reihe voll ist. */
    private void wandBilden() {
        Direction s = seite();
        Direction r = rechts(s);
        Set<BlockPos> alle = new HashSet<>();
        List<BlockPos> offen = new ArrayList<>(List.of(worldPosition));
        while (!offen.isEmpty() && alle.size() < 1024) {
            BlockPos p = offen.removeLast();
            GrossbildschirmBE b = alle.contains(p) ? null : teil(level, p, s);
            if (b != null) {
                alle.add(p);
                b.pruefen = false;
                offen.addAll(List.of(p.above(), p.below(), p.relative(r), p.relative(r.getOpposite())));
            }
        }
        while (!alle.isEmpty()) {
            BlockPos ecke = alle.stream().min(java.util.Comparator.<BlockPos>comparingInt(p -> -p.getY()).thenComparingInt(p -> p.getX() * r.getStepX() + p.getZ() * r.getStepZ())).get();
            int b = 1;
            while (b < BREITESTE && alle.contains(ecke.relative(r, b))) {
                b++;
            }
            int h = 1;
            while (h < HOECHSTE && reihe(alle, ecke.below(h), r, b)) {
                h++;
            }
            GrossbildschirmBE erster = teil(level, ecke, s);
            for (int x = 0; x < b; x++) {
                for (int y = 0; y < h; y++) {
                    BlockPos p = ecke.relative(r, x).below(y);
                    alle.remove(p);
                    teil(level, p, s).einordnen(erster, b, h, x, y);
                }
            }
        }
    }

    private static boolean reihe(Set<BlockPos> alle, BlockPos von, Direction r, int b) {
        for (int x = 0; x < b; x++) {
            if (!alle.contains(von.relative(r, x))) {
                return false;
            }
        }
        return true;
    }

    private void einordnen(GrossbildschirmBE erster, int b, int h, int x, int y) {
        BlockState s = getBlockState().setValue(GrossbildschirmBlock.LINKS, x == 0).setValue(GrossbildschirmBlock.RECHTS, x == b - 1).setValue(GrossbildschirmBlock.OBEN, y == 0)
                .setValue(GrossbildschirmBlock.UNTEN, y == h - 1);
        boolean neu = !fuehrung.equals(erster.worldPosition) || breite != b || hoehe != h;
        fuehrung = erster.worldPosition;
        breite = b;
        hoehe = h;
        ansicht = erster.ansicht;
        ware = erster.ware;
        if (s != getBlockState()) {
            level.setBlock(worldPosition, s, Block.UPDATE_CLIENTS);
        }
        if (neu) {
            gesendet = new CompoundTag();
            geaendert();
        }
    }

    @Nullable
    private GrossbildschirmBE fuehrender() {
        return teil(level, fuehrung, seite());
    }

    // ------------------------------------------------------------ Bedienung

    void weiter(ServerPlayer p, int schritt) {
        GrossbildschirmBE f = fuehrender();
        if (f == null) {
            return;
        }
        int n = Ansicht.values().length;
        Ansicht neu = Ansicht.values()[Math.floorMod(f.ansicht.ordinal() + schritt, n)];
        if (neu == Ansicht.WARE && f.ware == null) {
            neu = Ansicht.values()[Math.floorMod(neu.ordinal() + schritt, n)];
        }
        f.zeigen(neu, f.ware);
        p.displayClientMessage(neu.text(), true);
    }

    void wareZeigen(ServerPlayer p, ItemStack s) {
        GrossbildschirmBE f = fuehrender();
        GenericStack fluessig = GenericStack.unwrapItemStack(s);
        AEKey k = fluessig != null ? fluessig.what() : appeng.api.stacks.AEItemKey.of(s);
        if (f != null && k != null) {
            f.zeigen(Ansicht.WARE, k);
            p.displayClientMessage(Component.translatable("text.bunkerwerk.wand.ware_gewaehlt", k.getDisplayName()), true);
        }
    }

    public void zeigen(Ansicht a, @Nullable AEKey w) {
        ansicht = a;
        ware = w;
        gesendet = new CompoundTag();
        setChanged();
        level.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.4f, 1.4f);
        senden();
    }

    // ------------------------------------------------------------ Betrieb

    @Override
    public void onLoad() {
        super.onLoad();
        pruefen = true;
    }

    @Override
    public void arbeiten() {
        if (pruefen) {
            pruefen = false;
            wandBilden();
        }
        long t = level.getGameTime() + worldPosition.hashCode();
        if (t % 10 == 0) {
            ZentralenBlock.anzeigen(this, verbunden());
        }
        if (fuehrt() && t % 20 == 0) {
            senden();
        }
    }

    private void senden() {
        if (!(level instanceof ServerLevel l) || !fuehrt()) {
            return;
        }
        // Von der Mitte der Wand aus gemessen
        var mitte = worldPosition.relative(rechts(seite()), breite / 2).below(hoehe / 2).getCenter();
        List<ServerPlayer> nah = l.getPlayers(p -> p.distanceToSqr(mitte) < WEITE * WEITE);
        Lagebild b = Lagebild.von(this);
        if (nah.isEmpty()) {
            return;
        }
        CompoundTag t = daten(b);
        if (t.equals(gesendet) && l.getGameTime() - gesendetUm < 60) {
            return;
        }
        gesendet = t;
        gesendetUm = l.getGameTime();
        nah.forEach(p -> PacketDistributor.sendToPlayer(p, new PultNetz.Bild(worldPosition, t)));
    }

    CompoundTag daten(@Nullable Lagebild b) {
        CompoundTag t = new CompoundTag();
        t.putInt("ansicht", ansicht.ordinal());
        t.putBoolean("netz", b != null);
        if (b == null) {
            return t;
        }
        var reg = level.registryAccess();
        b.kopf(t);
        switch (ansicht) {
            case UEBERSICHT -> {
                b.verlauf(t);
                t.put("liste", b.stoerungen(reg, 6));
                t.put("auftraege", b.auftraege(reg, 6));
                t.put("hallen", b.hallen(level.getServer(), t, false));
            }
            case STROM -> b.verlauf(t);
            case MASCHINEN -> t.put("maschinen", maschinen(b));
            case HALLEN -> t.put("hallen", b.hallen(level.getServer(), t, true));
            case STOERUNGEN -> t.put("liste", b.stoerungen(reg, 16));
            case WARE -> {
                if (ware != null) {
                    t.put("ware", GenericStack.writeTag(reg, new GenericStack(ware, Math.max(1, b.netz().getStorageService().getCachedInventory().get(ware)))));
                    t.putLong("menge", b.netz().getStorageService().getCachedInventory().get(ware));
                    t.putLong("bestellt", Vorrat.unterwegs(b.netz(), ware));
                }
            }
        }
        return t;
    }

    /** Je Halle: wie viele laufen, bereit sind, klemmen, aus sind. */
    private static CompoundTag maschinen(Lagebild b) {
        CompoundTag t = new CompoundTag();
        for (WerksBE be : b.geraete()) {
            String g = Lagebild.gruppe(be);
            int[] n = t.contains(g) ? t.getIntArray(g) : new int[4];
            n[be.zustand() == Zustand.LAEUFT ? 0 : be.zustand() == Zustand.BEREIT ? 1 : be.zustand().stoerung() ? 2 : 3]++;
            t.putIntArray(g, n);
        }
        return t;
    }

    void empfangen(CompoundTag t) {
        long jetzt = level.getGameTime();
        if (t.getBoolean("netz") && (!bild.getBoolean("netz") || jetzt - bildUm > 200)) {
            hochgefahren = jetzt;
        }
        bild = t;
        bildUm = jetzt;
    }

    @Override
    public Zustand zustand() {
        return verbunden() ? Zustand.LAEUFT : Zustand.KEIN_STROM;
    }

    // ------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        wand(t);
        if (ware != null) {
            t.put("ware", ware.toTagGeneric(p));
        }
    }

    private void wand(CompoundTag t) {
        t.putLong("fuehrung", fuehrung.asLong());
        t.putInt("breite", breite);
        t.putInt("hoehe", hoehe);
        t.putInt("ansicht", ansicht.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        if (t.contains("fuehrung")) {
            fuehrung = BlockPos.of(t.getLong("fuehrung"));
            breite = Math.clamp(t.getInt("breite"), 1, BREITESTE);
            hoehe = Math.clamp(t.getInt("hoehe"), 1, HOECHSTE);
            ansicht = Ansicht.values()[Math.clamp(t.getInt("ansicht"), 0, Ansicht.values().length - 1)];
        }
        if (t.contains("ware")) {
            ware = AEKey.fromTagGeneric(p, t.getCompound("ware"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        wand(t);
        return t;
    }
}
