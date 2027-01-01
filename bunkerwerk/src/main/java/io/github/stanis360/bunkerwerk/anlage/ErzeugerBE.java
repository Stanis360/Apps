package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/** Ein Kraftwerk. Strom geht zuerst in die Akkus am ME-Netz, der Rest an alles, was die Anlage berührt. Braucht ihn niemand, spart es Brennstoff. */
public abstract class ErzeugerBE extends AnlagenBE {
    public final Strom strom = new Strom(() -> 100L * volleLeistung(), this::setChanged);
    private final int grund;
    private final List<BlockCapabilityCache<IEnergyStorage, Direction>> nachbarn = new ArrayList<>();
    private long nachbarnGelesen = Long.MIN_VALUE / 2;
    /** Brennstoff selbst aus dem ME-Netz nehmen. */
    protected boolean nachladen = true;
    private boolean satt;

    protected ErzeugerBE(BlockPos pos, BlockState state, int grund) {
        super(pos, state);
        this.grund = grund;
    }

    /** FE je Tick bei Vollast. */
    public long volleLeistung() {
        return (long) grund * faktor();
    }

    @Override
    protected Strom strom() {
        return strom;
    }

    @Override
    public IEnergyStorage energie() {
        return strom.auslass;
    }

    /** Einen Tick lang Strom machen. Gibt zurück, wie viel, und setzt {@link #zustand}. */
    protected abstract long erzeugen();

    /** Es gibt genug Strom, die Anlage dreht leer. */
    protected void leerlauf() {}

    protected boolean brauchtBrennstoff() {
        return true;
    }

    @Override
    protected Zustand schritt() {
        satt = strom.platz() < volleLeistung();
        if (satt) {
            fluss = 0;
            zustand = Zustand.BEREIT;
            leerlauf();
        } else {
            fluss = erzeugen();
            strom.laden(fluss, false);
        }
        abgeben();
        return zustand;
    }

    @Override
    protected Zustand ruhen() {
        leerlauf();
        abgeben();
        return super.ruhen();
    }

    private void abgeben() {
        if (strom.menge() == 0) {
            return;
        }
        Werksnetz w = werk();
        if (w != null) {
            strom.nehmen(w.laden(strom.menge()), false);
        }
        for (BlockCapabilityCache<IEnergyStorage, Direction> c : nachbarn()) {
            IEnergyStorage e = strom.menge() > 0 ? c.getCapability() : null;
            if (e != null && e.canReceive()) {
                strom.nehmen(e.receiveEnergy((int) Math.min(Integer.MAX_VALUE, strom.menge()), false), false);
            }
        }
    }

    private List<BlockCapabilityCache<IEnergyStorage, Direction>> nachbarn() {
        if (level.getGameTime() - nachbarnGelesen >= 40) {
            nachbarnGelesen = level.getGameTime();
            nachbarn.clear();
            for (Direction d : Direction.values()) {
                for (BlockPos p : flaeche(d)) {
                    BlockPos n = p.relative(d);
                    if (level.isLoaded(n) && !level.getBlockState(n).isAir()) {
                        var c = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, (ServerLevel) level, n, d.getOpposite());
                        if (c.getCapability() != null) {
                            nachbarn.add(c);
                        }
                    }
                }
            }
        }
        return nachbarn;
    }

    @Override
    public Component meldung() {
        return satt && zustand == Zustand.BEREIT ? Component.translatable("text.bunkerwerk.strom.satt")
                : zustand == Zustand.LAEUFT ? Component.translatable("text.bunkerwerk.erzeugt", Zahl.kurz(fluss), Zahl.kurz(volleLeistung()))
                : zustand == Zustand.FEHLT ? Component.translatable("text.bunkerwerk.brennstoff_fehlt") : super.meldung();
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.strom(strom).balken(Component.translatable("text.bunkerwerk.erzeugt", Zahl.kurz(fluss), Zahl.kurz(volleLeistung())), fluss, volleLeistung(), 0x4FE04A);
        if (brauchtBrennstoff()) {
            a.knopf("nachladen", Component.translatable("text.bunkerwerk.nachladen"), nachladen);
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        if (was.equals("nachladen")) {
            nachladen = !nachladen;
            setChanged();
        } else {
            super.aktion(p, was, t);
        }
    }

    @Override
    protected void behalten(CompoundTag t, @Nullable HolderLookup.Provider p) {
        super.behalten(t, p);
        if (!nachladen) {
            t.putBoolean("nichtNachladen", true);
        }
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        nachladen = !t.getBoolean("nichtNachladen");
    }
}
