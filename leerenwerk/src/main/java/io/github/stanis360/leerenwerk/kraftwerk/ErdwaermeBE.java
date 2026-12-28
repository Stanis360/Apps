package io.github.stanis360.leerenwerk.kraftwerk;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Tiefenwärmekraftwerk: Eine Sonde hängt in der Leere, je tiefer, desto wärmer. Wasser geht hinunter, Dampf kommt herauf. */
public final class ErdwaermeBE extends AnlagenBE {
    /** FE je Tick, wenn die Sonde so tief hängt, wie die Stufe erlaubt */
    private static final int[] LEISTUNG = {150, 700, 3500, 18_000, 90_000};
    private static final int[] HOECHSTENS = {16, 48, 96, 192, 256};
    /** Bis die Sonde nach dem Einschalten heiß ist, dauert es rund eine halbe Minute. */
    private static final double TRAEGHEIT = 1 / 600.0;

    private int gestaenge;
    private double tiefe;
    private double waerme;
    private double strecke;
    private double rest;
    private double wasserRest;
    private int gerade;
    /** Nur im Client */
    public float gezeigteTiefe;
    public float gezeigteWaerme;

    public ErdwaermeBE(BlockPos pos, BlockState state) {
        super("erdwaerme", pos, state, new Mass(1, 0, 0, 1, 1, false, true));
        // Sonst liefe das ME-Netz ungefragt mit Dampf voll.
        insNetz = false;
    }

    @Override
    protected boolean nimmt(int fach, ItemStack s) {
        return s.is(Register.item("bohrgestaenge"));
    }

    @Override
    protected boolean nimmt(Fluid f) {
        return f == Fluids.WATER;
    }

    public int leistung() {
        return LEISTUNG[stufe() - 1];
    }

    public int hoechstens() {
        return HOECHSTENS[stufe() - 1];
    }

    public int gestaengeZahl() {
        return gestaenge;
    }

    public double tiefe() {
        return tiefe;
    }

    /** mB Wasser je Tick bei voller Tiefe, ebenso viel Dampf kommt heraus */
    public int wasserJeTick() {
        return 4 * Stufe.gleichzeitig(stufe());
    }

    @Override
    protected long stromPlatz() {
        return leistung() * 200L;
    }

    @Override
    protected boolean arbeiten() {
        if (gestaenge < hoechstens() && !rein.getStackInSlot(0).isEmpty()) {
            rein.nimm(0, 1);
            gestaenge++;
        }
        if (tiefe < gestaenge) {
            tiefe = Math.min(gestaenge, tiefe + 0.2);
            merken();
        }
        double soll = Math.min(1, tiefe / hoechstens());
        FluidStack w = tankRein.getFluidInTank(0);
        if (level.getGameTime() % 20 == 0 && w.getAmount() < tankPlatz() / 2) {
            // Hängt es am ME-Netz, holt es sich sein Wasser selbst.
            tankRein.dazu(me.holen(new FluidStack(Fluids.WATER, tankPlatz() / 2 - w.getAmount())), false);
        }
        gerade = 0;
        if (gestaenge == 0) {
            lage = "rohre";
            waerme = 0;
            return false;
        }
        if (strom.getEnergyStored() >= strom.getMaxEnergyStored()) {
            lage = "stromvoll";
            return false;
        }
        double bedarf = wasserJeTick() * soll + wasserRest;
        int ganz = (int) bedarf;
        int da = ganz == 0 ? 0 : tankRein.drain(new FluidStack(Fluids.WATER, ganz), IFluidHandler.FluidAction.EXECUTE).getAmount();
        boolean nass = ganz == 0 ? tankRein.menge(Fluids.WATER) > 0 : da > 0;
        double anteil = ganz == 0 ? nass ? 1 : 0 : (double) da / ganz;
        wasserRest = nass ? bedarf - ganz : 0;
        strecke += (anteil - strecke) / 10;
        waerme += Math.clamp((nass ? soll : 0) - waerme, -TRAEGHEIT * 2, TRAEGHEIT);
        if (da > 0) {
            // Was nicht in den Tank passt, zieht als Wolke ab.
            tankRaus.dazu(new FluidStack(Register.FLUID.get("dampf").get(), da), false);
        }
        if (!nass) {
            lage = "wasser";
            return false;
        }
        rest += leistung() * waerme * anteil;
        gerade = (int) rest;
        rest -= gerade;
        strom.dazu(gerade, false);
        lage = strecke < 0.9 && da < ganz ? "wenigwasser" : waerme < soll * 0.95 ? "anwaermen" : "laeuft";
        return waerme > 0.001;
    }

    @Override
    public void faecher(AnlagenMenu m) {
        m.fach(rein, 0, 92, 23, true);
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("fe", gerade);
        t.putLong("feMax", leistung());
        t.putInt("gestaenge", gestaenge);
        t.putInt("hoechstens", hoechstens());
        t.putFloat("tiefe", (float) tiefe);
        t.putFloat("waerme", (float) waerme);
        t.putFloat("mb", (float) (wasserJeTick() * Math.min(1, tiefe / hoechstens())));
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putFloat("tiefe", Math.round(tiefe));
        t.putFloat("waerme", Math.round(waerme * 20) / 20f);
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigteTiefe = t.getFloat("tiefe");
        gezeigteWaerme = t.getFloat("waerme");
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putInt("gestaenge", gestaenge);
        t.putDouble("tiefe", tiefe);
        t.putDouble("waerme", waerme);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        gestaenge = t.getInt("gestaenge");
        tiefe = t.getDouble("tiefe");
        waerme = t.getDouble("waerme");
    }
}
