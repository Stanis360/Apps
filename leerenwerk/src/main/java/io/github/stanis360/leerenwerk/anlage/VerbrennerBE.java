package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Kraftwerk für Flüssigkeiten und Gase: die Gasturbine und das Plasmakraftwerk. */
public abstract class VerbrennerBE extends AnlagenBE {
    public static final class Gasturbine extends VerbrennerBE {
        private static final int[] LEISTUNG = {400, 2000, 10_000, 50_000, 250_000};
        private static final double[] WIRKUNG = {1, 1.1, 1.2, 1.35, 1.5};

        public Gasturbine(BlockPos pos, BlockState state) {
            super("gasturbine", pos, state, 2);
        }

        @Override
        public int leistung() {
            return LEISTUNG[stufe() - 1];
        }

        @Override
        public double jeMb(Fluid f) {
            return wert(f) * WIRKUNG[stufe() - 1];
        }

        @Override
        protected boolean nimmt(Fluid f) {
            return wert(f) > 0;
        }

        private static int wert(Fluid f) {
            for (Inhalt.Fluid i : Inhalt.ALLES.fluessig()) {
                if (i.brennwert() > 0 && Register.FLUID.get(i.id()).get() == f) {
                    return i.brennwert();
                }
            }
            return 0;
        }
    }

    public static final class Plasma extends VerbrennerBE {
        private static final int[] LEISTUNG = {200_000, 600_000, 2_000_000, 6_000_000, 20_000_000};
        private static final int[] JE_MB = {2400, 2800, 3200, 3600, 4000};

        public Plasma(BlockPos pos, BlockState state) {
            super("plasmakraftwerk", pos, state, 1);
        }

        @Override
        public int leistung() {
            return LEISTUNG[stufe() - 1];
        }

        @Override
        public double jeMb(Fluid f) {
            return JE_MB[stufe() - 1];
        }

        @Override
        protected boolean nimmt(Fluid f) {
            return f == Register.FLUID.get("plasma").get();
        }

        @Override
        protected int tankPlatz() {
            return Stufe.tank(stufe()) * 4;
        }
    }

    /** Energie, die schon verbrannt, aber noch nicht zu Strom geworden ist. */
    private double glut;
    private double drehzahl;
    private double verbrauchJeTick;
    /** Nur im Client: Drehzahl von 0 bis 1. */
    public float gezeigt;

    protected VerbrennerBE(String id, BlockPos pos, BlockState state, int tanks) {
        super(id, pos, state, new Mass(0, 0, 0, tanks, 0, false, true));
    }

    public abstract int leistung();

    /** FE aus einem mB. */
    public abstract double jeMb(Fluid f);

    @Override
    protected long stromPlatz() {
        return leistung() * 100L;
    }

    @Override
    protected boolean arbeiten() {
        int platz = strom.getMaxEnergyStored() - strom.getEnergyStored();
        double will = Math.min(platz, leistung() * Math.max(0.05, drehzahl));
        double genommen = 0;
        for (int i = 0; i < tankRein.getTanks() && glut < will; i++) {
            FluidStack f = tankRein.getFluidInTank(i);
            double je = f.isEmpty() ? 0 : jeMb(f.getFluid());
            if (je > 0) {
                int n = tankRein.drain(f.copyWithAmount((int) Math.ceil((will - glut) / je)), IFluidHandler.FluidAction.EXECUTE).getAmount();
                glut += n * je;
                genommen += n;
            }
        }
        int n = (int) Math.min(will, glut);
        glut -= n;
        strom.dazu(n, false);
        boolean brennt = n > 0;
        drehzahl += ((brennt ? 1 : 0) - drehzahl) / (brennt ? 40.0 : 60.0);
        drehzahl = brennt && drehzahl > 0.99 ? 1 : !brennt && drehzahl < 0.01 ? 0 : drehzahl;
        verbrauchJeTick += (genommen - verbrauchJeTick) / 20;
        lage = brennt ? "laeuft" : platz <= 0 ? "stromvoll" : "kraftstoff";
        gerade = n;
        return brennt;
    }

    private int gerade;

    @Override
    public void faecher(AnlagenMenu m) {}

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("fe", gerade);
        t.putLong("feMax", leistung());
        t.putFloat("drehzahl", (float) drehzahl);
        t.putFloat("mb", (float) (Math.round(verbrauchJeTick * 10) / 10.0));
        for (int i = 0; i < tankRein.getTanks(); i++) {
            FluidStack f = tankRein.getFluidInTank(i);
            if (!f.isEmpty()) {
                t.putInt("jeMb", (int) jeMb(f.getFluid()));
                break;
            }
        }
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putFloat("drehzahl", Math.round(drehzahl * 20) / 20f);
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigt = t.getFloat("drehzahl");
    }
}
