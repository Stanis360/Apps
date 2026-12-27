package io.github.stanis360.leerenwerk.anlage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sammelt das Licht der Heliostaten in seiner Nähe. */
public final class SpiegelturmBE extends AnlagenBE {
    public static final int RADIUS = 12;
    private static final int HOEHE = 12;
    private static final int[] SPIEGEL = {16, 32, 64, 96, 128};
    private static final int[] JE_SPIEGEL = {12, 40, 150, 600, 2500};

    private int suchpause;
    private int benutzt;
    private int schatten;
    private int[] karte = new int[0];
    private double waerme;
    private double sonne;
    private int leistung;
    /** Nur im Client: wie hell die Spitze glüht. */
    public float gezeigt;

    public SpiegelturmBE(BlockPos pos, BlockState state) {
        super("spiegelturm", pos, state, new Mass(0, 0, 0, 0, 0, false, true));
    }

    @Override
    protected long stromPlatz() {
        return SPIEGEL[stufe() - 1] * (long) JE_SPIEGEL[stufe() - 1] * 400;
    }

    public int benutzt() {
        return benutzt;
    }

    public int leistung() {
        return leistung;
    }

    /** Hell um 1, in der Dämmerung weniger, nachts 0. Regen halbiert. */
    private double sonne() {
        if (!level.dimensionType().hasSkyLight()) {
            return 0;
        }
        double hell = Mth.clamp(Mth.cos(level.getSunAngle(1)) * 2 + 0.3, 0, 1);
        return hell * (level.isRaining() ? 0.5 : 1);
    }

    @Override
    protected boolean arbeiten() {
        if (suchpause-- <= 0) {
            suchpause = 60;
            suchen();
        }
        sonne = sonne();
        waerme = sonne > waerme ? Math.min(sonne, waerme + 0.0025) : Math.max(sonne, waerme - 0.0004);
        // Nachts gibt das heiße Salz noch eine Weile etwas ab.
        double kraft = Math.max(sonne, 0.25 * waerme);
        leistung = (int) (benutzt * (long) JE_SPIEGEL[stufe() - 1] * kraft);
        strom.dazu(leistung, false);
        lage = benutzt == 0 ? schatten > 0 ? "himmel" : "spiegel" : sonne > 0 ? "laeuft" : leistung > 0 ? "restwaerme" : "nacht";
        return leistung > 0;
    }

    private void suchen() {
        List<HeliostatBE> da = new ArrayList<>();
        for (int cx = worldPosition.getX() - RADIUS >> 4; cx <= worldPosition.getX() + RADIUS >> 4; cx++) {
            for (int cz = worldPosition.getZ() - RADIUS >> 4; cz <= worldPosition.getZ() + RADIUS >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
                    if (be instanceof HeliostatBE h && inReichweite(h.getBlockPos()) && (h.turm() == null || h.turm().equals(worldPosition))) {
                        da.add(h);
                    }
                }
            }
        }
        da.sort(Comparator.comparingDouble(h -> h.getBlockPos().distSqr(worldPosition)));
        int frei = SPIEGEL[stufe() - 1];
        benutzt = 0;
        schatten = 0;
        List<Integer> punkte = new ArrayList<>();
        for (HeliostatBE h : da) {
            boolean himmel = h.himmel();
            boolean nimmt = himmel && benutzt < frei;
            h.turm(nimmt ? worldPosition : null);
            benutzt += nimmt ? 1 : 0;
            schatten += himmel ? 0 : 1;
            BlockPos d = h.getBlockPos().subtract(worldPosition);
            punkte.add(d.getX() + RADIUS | d.getZ() + RADIUS << 5 | (nimmt ? 0 : himmel ? 1 : 2) << 10);
        }
        karte = punkte.stream().mapToInt(i -> i).toArray();
    }

    private boolean inReichweite(BlockPos p) {
        int dx = p.getX() - worldPosition.getX();
        int dz = p.getZ() - worldPosition.getZ();
        return Math.abs(p.getY() - worldPosition.getY()) <= HOEHE && dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    @Override
    protected void inhaltNeu() {
        super.inhaltNeu();
        suchpause = 0;
    }

    @Override
    public void faecher(AnlagenMenu m) {}

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("fe", leistung);
        t.putInt("spiegel", benutzt);
        t.putInt("spiegelMax", SPIEGEL[stufe() - 1]);
        t.putInt("jeSpiegel", JE_SPIEGEL[stufe() - 1]);
        t.putInt("schatten", schatten);
        t.putInt("sonne", (int) Math.round(sonne * 100));
        t.putInt("waerme", (int) Math.round(waerme * 100));
        t.putIntArray("karte", karte);
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putFloat("glut", benutzt == 0 ? 0 : Math.round(Math.max(sonne, 0.4 * waerme) * 10) / 10f);
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigt = t.getFloat("glut");
    }
}
