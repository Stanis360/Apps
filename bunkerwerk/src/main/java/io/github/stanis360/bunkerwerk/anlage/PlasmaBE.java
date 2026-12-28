package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.maschine.Tanks;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;

/** Das Plasmakraftwerk. Zum Zünden braucht es einmal sehr viel Strom, danach nährt es sich von Wasserstoff und Plasmazellen. Geht ihm etwas aus, kühlt es in einer Minute ab. */
public final class PlasmaBE extends ErzeugerBE {
    private static final int ZELLE = 1200;
    private static final int KUEHLEN = 1200;
    public final Lager zellen = new Lager(3, () -> 64 * (1 << stufe() - 1), (i, s) -> s.is(Register.ITEM.get("plasmazelle").get()), this::setChanged);
    public final Tanks tank = new Tanks(1, 0, () -> 16_000 * faktor(), (i, f) -> f.getFluid() == wasserstoff(), this::setChanged);
    /** Sammelt den Strom zum Zünden. */
    public final Strom zuendung = new Strom(() -> 5_000_000L << stufe() - 1, this::setChanged);
    private int brennt;
    private int hitze;

    /** Hinein geht der Zündstrom, heraus die Leistung. */
    private final IEnergyStorage anschluss = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int n, boolean nurProbe) {
            return hitze > 0 ? 0 : (int) zuendung.laden(n, nurProbe);
        }

        @Override
        public int extractEnergy(int n, boolean nurProbe) {
            return strom.auslass.extractEnergy(n, nurProbe);
        }

        @Override
        public int getEnergyStored() {
            return strom.auslass.getEnergyStored();
        }

        @Override
        public int getMaxEnergyStored() {
            return strom.auslass.getMaxEnergyStored();
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return hitze == 0;
        }
    };

    public PlasmaBE(BlockPos pos, BlockState state) {
        super(pos, state, 100_000);
    }

    private static net.minecraft.world.level.material.Fluid wasserstoff() {
        return Register.FLUID.get("wasserstoff").get();
    }

    @Override
    protected Lager lager() {
        return zellen;
    }

    @Override
    protected Tanks tanks() {
        return tank;
    }

    @Override
    public IEnergyStorage energie() {
        return anschluss;
    }

    private int gas() {
        return 20 << stufe() - 1;
    }

    @Override
    protected long erzeugen() {
        if (nachladen && verbunden() && level.getGameTime() % 10 == 0) {
            holen();
        }
        boolean zelle = brennt > 0 || java.util.stream.IntStream.range(0, 3).anyMatch(i -> !zellen.getStackInSlot(i).isEmpty());
        if (!zelle || tank.getFluidInTank(0).getAmount() < gas()) {
            leerlauf();
            zustand = Zustand.FEHLT;
            return 0;
        }
        if (hitze == 0) {
            Werksnetz w = werk();
            if (w != null && zuendung.platz() > 0) {
                // Höchstens ein Zwanzigstel des Vorrats je Tick, damit die Maschinen weiterlaufen
                zuendung.laden(w.holen(Math.min(zuendung.platz(), w.strom() / 20 + 1)), false);
            }
            if (zuendung.platz() > 0) {
                zustand = Zustand.KEIN_STROM;
                return 0;
            }
            zuendung.setzen(0);
        }
        if (brennt <= 0) {
            for (int i = 0; i < 3 && brennt <= 0; i++) {
                if (!zellen.getStackInSlot(i).isEmpty()) {
                    zellen.nehmen(i, 1);
                    brennt = ZELLE;
                }
            }
        }
        brennt -= 1 << stufe() - 1;
        tank.nehmen(0, gas());
        hitze = KUEHLEN;
        zustand = Zustand.LAEUFT;
        return volleLeistung();
    }

    /** Ohne Bedarf hält es sich warm, ohne Brennstoff kühlt es aus. */
    @Override
    protected void leerlauf() {
        if (zustand != Zustand.BEREIT || !eingeschaltet()) {
            hitze = Math.max(0, hitze - 1);
        }
    }

    private void holen() {
        AEItemKey z = AEItemKey.of(Register.ITEM.get("plasmazelle").get());
        if (zellen.getStackInSlot(0).getCount() < 4) {
            ItemStack s = new ItemStack(z.getItem(), (int) ausNetz(z, 4, false));
            insNetz(zellen.verteilen(s, false));
        }
        int platz = tank.getTankCapacity(0) - tank.getFluidInTank(0).getAmount();
        if (platz > tank.getTankCapacity(0) / 2) {
            int n = (int) ausNetz(AEFluidKey.of(wasserstoff()), platz, false);
            if (n > 0) {
                tank.fuellen(0, new FluidStack(wasserstoff(), n), false);
            }
        }
    }

    @Override
    public Component meldung() {
        return zustand == Zustand.KEIN_STROM ? Component.translatable("text.bunkerwerk.plasma.zuendet", Zahl.kurz(zuendung.menge()), Zahl.kurz(zuendung.fassung())) : super.meldung();
    }

    @Override
    public double fortschritt() {
        return Math.max(0, (double) brennt / ZELLE);
    }

    @Override
    protected void anzeigen(Anzeige a) {
        super.anzeigen(a);
        a.fluid(tank.getFluidInTank(0), tank.getTankCapacity(0));
        if (hitze == 0) {
            a.balken(Component.translatable("text.bunkerwerk.plasma.zuendet", Zahl.kurz(zuendung.menge()), Zahl.kurz(zuendung.fassung())), zuendung.menge(), zuendung.fassung(), 0x6CC4FF);
        } else {
            a.balken(Component.translatable("text.bunkerwerk.plasma.zelle"), Math.max(0, brennt), ZELLE, 0xF070F0);
        }
    }

    @Override
    protected void behalten(CompoundTag t, HolderLookup.Provider p) {
        super.behalten(t, p);
        if (zuendung.menge() > 0) {
            t.putLong("zuendung", zuendung.menge());
        }
        if (brennt > 0) {
            t.putInt("brennt", brennt);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putInt("hitze", hitze);
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        zuendung.setzen(t.getLong("zuendung"));
        brennt = t.getInt("brennt");
        hitze = t.getInt("hitze");
    }
}
