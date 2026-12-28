package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.config.PowerUnit;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.energy.IAEPowerStorage;
import appeng.api.networking.events.GridPowerStorageStateChanged;
import appeng.api.networking.events.GridPowerStorageStateChanged.PowerEventType;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Der Akku. Sein Strom gehört allen Geräten am ME-Netz, und das ME-Netz selbst läuft auch davon: einen Energieakzeptor braucht man nie. */
public final class AkkuBE extends AnlagenBE implements Werksnetz.Stromlager, IAEPowerStorage {
    public final Strom strom = new Strom(() -> 1_000_000L << 4 * (stufe() - 1), this::setChanged);
    /** Das ME-Netz zieht krumme Beträge, hier steht der Rest unter 1 FE. */
    private double rest;
    private boolean gibtAn = true;
    private boolean nimmtAn = true;
    private long vorhin = -1;

    public AkkuBE(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected void knotenEinrichten(IManagedGridNode k) {
        k.addService(IAEPowerStorage.class, this);
    }

    @Override
    public Strom strom() {
        return strom;
    }

    @Override
    public IEnergyStorage energie() {
        return strom.beides;
    }

    @Override
    protected Zustand schritt() {
        // AE2 streicht einen leeren Speicher aus seiner Liste, bis man sich wieder meldet
        if (netz() != null) {
            if (!gibtAn && strom.menge() > 0) {
                gibtAn = true;
                netz().postEvent(new GridPowerStorageStateChanged(this, PowerEventType.PROVIDE_POWER));
            }
            if (!nimmtAn && strom.platz() > 0) {
                nimmtAn = true;
                netz().postEvent(new GridPowerStorageStateChanged(this, PowerEventType.RECEIVE_POWER));
            }
        }
        if (strom.menge() > 0) {
            weitergeben();
        }
        if (level.getGameTime() % 20 == 0) {
            fluss = vorhin < 0 ? 0 : (strom.menge() - vorhin) / 20;
            vorhin = strom.menge();
        }
        Werksnetz w = werk();
        long da = w == null ? strom.menge() : w.strom();
        return da == 0 ? Zustand.KEIN_STROM : fluss == 0 ? Zustand.BEREIT : Zustand.LAEUFT;
    }

    /** Was ihn direkt berührt und nur verbraucht, bekommt Strom auch ohne Kabel. Leitungen holen ihn sich selbst. */
    private void weitergeben() {
        for (Direction d : Direction.values()) {
            BlockPos n = worldPosition.relative(d);
            if (level.isLoaded(n) && !level.getBlockState(n).isAir() && !(level.getBlockState(n).getBlock() instanceof io.github.stanis360.bunkerwerk.leitung.LeitungBlock)) {
                IEnergyStorage e = level.getCapability(Capabilities.EnergyStorage.BLOCK, n, d.getOpposite());
                if (e != null && e.canReceive() && !e.canExtract()) {
                    strom.nehmen(e.receiveEnergy((int) Math.min(Integer.MAX_VALUE, strom.menge()), false), false);
                }
            }
        }
    }

    @Override
    protected boolean zeigtLauf(Zustand z) {
        return strom.menge() > 0;
    }

    /** Laden und Entladen ist weder Verbrauch noch Erzeugung, sonst zählte das Kontrollzentrum doppelt. */
    @Override
    public long leistung() {
        return 0;
    }

    @Override
    public double fortschritt() {
        return (double) strom.menge() / strom.fassung();
    }

    @Override
    public Component meldung() {
        return Component.translatable("text.bunkerwerk.strom_von", Zahl.kurz(strom.menge()), Zahl.kurz(strom.fassung()));
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.strom(strom).zeile(fluss < 0 ? "akku.gibt" : "akku.laedt", Zahl.kurz(Math.abs(fluss)));
        Werksnetz w = werk();
        if (w != null) {
            a.zeile("akku.netz", Zahl.kurz(w.strom()), Zahl.kurz(w.fassung()));
        }
    }

    // ------------------------------------------------------------ Strom fürs ME-Netz, dort heißt die Einheit AE

    private static double jeAe() {
        return PowerUnit.AE.convertTo(PowerUnit.FE, 1);
    }

    @Override
    public double extractAEPower(double ae, Actionable a, PowerMultiplier m) {
        double fe = m.multiply(ae) * jeAe();
        double da = Math.min(fe, Math.max(0, strom.menge() - rest));
        if (a == Actionable.MODULATE) {
            rest += da;
            long ganz = (long) rest;
            strom.nehmen(ganz, false);
            rest -= ganz;
            gibtAn &= da >= fe;
        }
        return m.divide(da / jeAe());
    }

    @Override
    public double injectAEPower(double ae, Actionable a) {
        long fe = (long) Math.min(ae * jeAe(), strom.platz());
        if (a == Actionable.MODULATE) {
            strom.laden(fe, false);
            nimmtAn &= strom.platz() > 0;
        }
        // Krümel unter 1 FE nehmen wir an, sonst käme das Netz nie zur Ruhe
        double uebrig = ae - fe / jeAe();
        return uebrig * jeAe() < 1 && strom.platz() > 0 ? 0 : uebrig;
    }

    @Override
    public double getAEMaxPower() {
        return strom.fassung() / jeAe();
    }

    @Override
    public double getAECurrentPower() {
        return strom.menge() / jeAe();
    }

    @Override
    public boolean isAEPublicPowerStorage() {
        return true;
    }

    @Override
    public AccessRestriction getPowerFlow() {
        return AccessRestriction.READ_WRITE;
    }
}
