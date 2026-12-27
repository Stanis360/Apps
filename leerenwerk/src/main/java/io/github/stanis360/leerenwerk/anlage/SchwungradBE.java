package io.github.stanis360.leerenwerk.anlage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/** Das erste Kraftwerk. Brennstoff treibt das Rad an, und was es an Schwung hat, wird zu Strom. */
public final class SchwungradBE extends AnlagenBE {
    private static final int[] LEISTUNG = {60, 300, 1500, 8000, 40000};
    private static final int[] PLATZ = {100_000, 300_000, 1_500_000, 8_000_000, 40_000_000};
    /** FE je Tick Brenndauer: Eine Kohle brennt 1600 Ticks. */
    private static final double[] JE_BRENNTICK = {60, 75, 93.75, 125, 160};
    /** In dieser Zeit verliert das Rad ohne Antrieb zwei Drittel seines Schwungs. */
    private static final double TRAEGHEIT = 1200;
    private static final double STOSS = 0.25;

    private double drehzahl;
    private double glut;
    private double glutMax = 1;
    private int pause;
    private double rest;
    /** Nur im Client: Drehzahl von 0 bis 1. */
    public float gezeigt;

    public SchwungradBE(BlockPos pos, BlockState state) {
        super("schwungrad", pos, state, new Mass(1, 1, 0, 0, 0, false, true));
    }

    @Override
    protected boolean nimmt(int fach, ItemStack s) {
        return s.getBurnTime(null) > 0;
    }

    /** Bretter und Truhen in der Hand will man meist bauen, nicht verheizen. */
    @Override
    protected boolean ausDerHand(ItemStack s) {
        return nimmt(0, s) && (!(s.getItem() instanceof BlockItem) || s.is(Items.COAL_BLOCK));
    }

    @Override
    protected long stromPlatz() {
        return PLATZ[stufe() - 1];
    }

    public double drehzahl() {
        return drehzahl;
    }

    /** Ein Stoß bringt auf jeder Stufe gleich viel Strom, auf einem großen Rad also weniger Drehzahl. */
    public boolean anstossen(Player p) {
        if (pause > 0) {
            return false;
        }
        pause = 8;
        drehzahl = Math.min(1, drehzahl + STOSS * LEISTUNG[0] / LEISTUNG[stufe() - 1]);
        level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.5f, 0.6f + (float) drehzahl);
        p.displayClientMessage(Component.translatable("leerenwerk.schwungrad.drehzahl", Math.round(drehzahl * 100)), true);
        merken();
        return true;
    }

    @Override
    public boolean schleichklick(Player p) {
        anstossen(p);
        return true;
    }

    @Override
    protected boolean arbeiten() {
        pause = Math.max(0, pause - 1);
        int leistung = LEISTUNG[stufe() - 1];
        if (strom.getEnergyStored() >= strom.getMaxEnergyStored()) {
            // Ohne Abnehmer läuft das Rad frei und braucht nichts.
            lage = "stromvoll";
            return drehzahl > 0;
        }
        double bedarf = leistung / JE_BRENNTICK[stufe() - 1];
        while (glut < bedarf && nachlegen()) {
            continue;
        }
        double antrieb = Math.min(1, glut / bedarf);
        glut = Math.max(0, glut - bedarf);
        drehzahl += (antrieb - drehzahl) / TRAEGHEIT;
        if (antrieb == 0 && drehzahl < 0.005) {
            drehzahl = 0;
        }
        rest += leistung * drehzahl;
        int n = (int) rest;
        rest -= n;
        strom.dazu(n, false);
        lage = antrieb > 0 ? "laeuft" : drehzahl > 0 ? "auslauf" : "brennstoff";
        return drehzahl > 0;
    }

    private boolean nachlegen() {
        ItemStack s = rein.getStackInSlot(0);
        int dauer = s.isEmpty() ? 0 : s.getBurnTime(null);
        if (dauer <= 0) {
            return false;
        }
        if (s.hasCraftingRemainingItem()) {
            ItemStack uebrig = s.getCraftingRemainingItem();
            if (!raus.dazu(uebrig, true).isEmpty()) {
                return false;
            }
            raus.dazu(uebrig, false);
        }
        rein.nimm(0, 1);
        glut += dauer;
        glutMax = Math.max(1, glut);
        return true;
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        if (was.equals("stoss")) {
            anstossen(p);
        }
    }

    @Override
    public void faecher(AnlagenMenu m) {
        m.fach(rein, 0, 30, 44, true);
        m.fach(raus, 0, 30, 80, false);
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putFloat("drehzahl", (float) drehzahl);
        t.putLong("fe", Math.round(LEISTUNG[stufe() - 1] * drehzahl));
        t.putLong("feMax", LEISTUNG[stufe() - 1]);
        t.putFloat("glut", (float) (glut / glutMax));
        t.putInt("sekunden", (int) (1600 * JE_BRENNTICK[stufe() - 1] / LEISTUNG[stufe() - 1] / 20));
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putFloat("drehzahl", Math.round(drehzahl * 50) / 50f);
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigt = t.getFloat("drehzahl");
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putDouble("drehzahl", drehzahl);
        t.putDouble("glut", glut);
        t.putDouble("glutMax", glutMax);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        drehzahl = t.getDouble("drehzahl");
        glut = t.getDouble("glut");
        glutMax = Math.max(1, t.getDouble("glutMax"));
    }
}
