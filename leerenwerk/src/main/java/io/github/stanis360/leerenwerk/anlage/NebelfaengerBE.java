package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Fängt Wasser ohne Strom. Mit Strom verdoppelt sich der Fang, ein wählbarer Teil davon ist Leerennebel. */
public final class NebelfaengerBE extends AnlagenBE {
    private static final int TAKT = 10;
    private int anteil = 50;
    private int warten;
    private double bezahlt;

    public NebelfaengerBE(BlockPos pos, BlockState state) {
        super("nebelfaenger", pos, state, new Mass(0, 0, 4, 0, 2, true, false));
    }

    @Override
    protected long stromPlatz() {
        return 40_000L * Stufe.gleichzeitig(stufe());
    }

    /** So viel Wasser gibt es immer, in mB je Sekunde. */
    public int grundfang() {
        return 100 * Stufe.gleichzeitig(stufe());
    }

    private int feJeTick() {
        return (int) Math.ceil(40 * Stufe.gleichzeitig(stufe()) * verbrauch() * tempo());
    }

    public void anteil(int prozent) {
        anteil = Math.clamp(prozent, 0, 100);
        merken();
    }

    @Override
    protected boolean arbeiten() {
        FluidStack wasser = new FluidStack(Fluids.WATER, 1);
        FluidStack nebel = new FluidStack(Register.FLUID.get("leerennebel").get(), 1);
        boolean platzWasser = tankRaus.dazu(wasser, true) > 0;
        boolean platzNebel = tankRaus.dazu(nebel, true) > 0;
        if (!platzWasser && (!platzNebel || anteil == 0)) {
            lage = "voll";
            return false;
        }
        int kosten = feJeTick();
        bezahlt += strom.weg(kosten, false) / (double) kosten;
        lage = bezahlt > 0 ? "laeuft" : "ohnestrom";
        if (++warten >= TAKT) {
            warten = 0;
            double kraft = Math.min(1, bezahlt / TAKT);
            bezahlt = 0;
            double grund = grundfang() * TAKT / 20.0;
            double mit = 2 * grund * tempo() * kraft;
            fange(wasser, grund * (1 - kraft) + mit * (100 - anteil) / 100);
            fange(nebel, mit * anteil / 100);
        }
        return true;
    }

    private void fange(FluidStack was, double menge) {
        int n = wuerfeln(menge, level.random);
        if (n > 0) {
            zaehlwerk.dazu(was.getFluid(), tankRaus.dazu(was.copyWithAmount(n), false), level.getGameTime());
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        if (was.equals("anteil")) {
            anteil(wert);
        }
    }

    @Override
    public void faecher(AnlagenMenu m) {}

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putInt("anteil", anteil);
        t.putInt("fang", grundfang());
        t.putLong("fe", feJeTick());
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putInt("anteil", anteil);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        anteil = t.contains("anteil") ? t.getInt("anteil") : 50;
    }
}
