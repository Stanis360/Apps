package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.maschine.Seite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Stromspeicher, der auch mehr fasst, als die Strom-Schnittstelle in einer Zahl ausdrücken kann. */
public final class AkkuBE extends AnlagenBE {
    private static final long[] PLATZ = {2_000_000L, 20_000_000L, 200_000_000L, 1_800_000_000L, 100_000_000_000L};

    private final class Zelle implements IEnergyStorage {
        private final boolean nimmt;

        private Zelle(boolean nimmt) {
            this.nimmt = nimmt;
        }

        @Override
        public int receiveEnergy(int menge, boolean probe) {
            int n = nimmt ? (int) Math.clamp(platz() - da, 0, Math.max(0, menge)) : 0;
            if (!probe && n > 0) {
                da += n;
                zu += n;
                merken();
            }
            return n;
        }

        @Override
        public int extractEnergy(int menge, boolean probe) {
            int n = (int) Math.clamp(da, 0, Math.max(0, menge));
            if (!probe && n > 0) {
                da -= n;
                ab += n;
                merken();
            }
            return n;
        }

        /** Über der Grenze von int stimmt wenigstens das Verhältnis, sonst hielten andere Mods den Akku für voll. */
        @Override
        public int getEnergyStored() {
            return platz() <= Integer.MAX_VALUE ? (int) da : da >= platz() ? Integer.MAX_VALUE : (int) Math.min(Integer.MAX_VALUE - 1, (double) da / platz() * Integer.MAX_VALUE);
        }

        @Override
        public int getMaxEnergyStored() {
            return (int) Math.min(Integer.MAX_VALUE, platz());
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return nimmt;
        }
    }

    private long da;
    private long zu;
    private long ab;
    private double zuJeTick;
    private double abJeTick;
    private final Zelle zelle = new Zelle(true);
    private final Zelle nurHeraus = new Zelle(false);

    public AkkuBE(BlockPos pos, BlockState state) {
        super("akku", pos, state, new Mass(0, 0, 0, 0, 0, true, false));
        seiten[2] = Seite.AUSWERFEN;
    }

    public long platz() {
        return PLATZ[stufe() - 1];
    }

    public long da() {
        return da;
    }

    @Override
    public Betrieb betrieb() {
        return Betrieb.SPEICHER;
    }

    @Override
    protected IEnergyStorage speicher() {
        return zelle;
    }

    /** Eine Seite, die abgibt, nimmt nichts an. So schieben sich zwei Akkus den Strom nicht hin und her. */
    @Nullable
    @Override
    public IEnergyStorage stromAussen(@Nullable Direction d) {
        return switch (seiteZu(d)) {
            case ZU -> null;
            case AUSWERFEN -> nurHeraus;
            default -> zelle;
        };
    }

    @Override
    protected boolean arbeiten() {
        zuJeTick += (zu - zuJeTick) / 10;
        abJeTick += (ab - abJeTick) / 10;
        zu = 0;
        ab = 0;
        lage = da == 0 ? "leer" : da >= platz() ? "stromvoll" : "bereit";
        return da > 0;
    }

    @Override
    protected int signal() {
        return da == 0 ? 0 : 1 + (int) (14.0 * da / platz());
    }

    @Override
    public void faecher(AnlagenMenu m) {}

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putLong("strom", da);
        t.putLong("stromMax", platz());
        t.putLong("zu", Math.round(zuJeTick));
        t.putLong("ab", Math.round(abJeTick));
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putLong("inhalt", da);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        da = Math.max(0, t.getLong("inhalt"));
    }
}
