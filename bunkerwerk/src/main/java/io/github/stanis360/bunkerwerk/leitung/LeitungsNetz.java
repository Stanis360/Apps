package io.github.stanis360.bunkerwerk.leitung;

import io.github.stanis360.bunkerwerk.anlage.AkkuBE;
import io.github.stanis360.bunkerwerk.anlage.Anlagen;
import io.github.stanis360.bunkerwerk.anlage.AnlagenBE;
import io.github.stanis360.bunkerwerk.anlage.ErzeugerBE;
import io.github.stanis360.bunkerwerk.anlage.TankBE;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Zusammenhängende Rohre mit allen Enden. Es lagert nichts: jede Menge springt direkt von der Quelle zum Ziel.
 * Quellen sind Ausgänge unserer Geräte und alles auf „heraus“. Ziele sind zuerst Maschinen, dann Fremdes, zuletzt Kisten, Tanks und Akkus, in jeder Gruppe reihum.
 * Können zwei Maschinen dasselbe brauchen, bekommt es zuerst die, für die es der gute Weg ist: Roherz geht in den Brecher und nicht gleich in den Ofen.
 */
public final class LeitungsNetz {
    static final int SCHLUCK = 16_000;
    private static final int GRUPPEN = 4;
    final List<LeitungBE> rohre;
    private final ServerLevel level;
    private final List<Ende> enden = new ArrayList<>();
    private int runde;
    /** Zwei Leitungsnetze können sich über fremde Blöcke gegenseitig füttern. */
    private boolean beschaeftigt;

    private final class Ende {
        final LeitungBE rohr;
        final Direction seite;
        final BlockPos ziel;
        final BlockCapabilityCache<IItemHandler, Direction> items;
        final BlockCapabilityCache<IFluidHandler, Direction> fluide;
        final BlockCapabilityCache<IEnergyStorage, Direction> strom;
        BlockPos kern;
        @Nullable
        BlockEntity geraet;
        /** Ein Trichter, der auf uns zeigt. Ihn zu füllen hieße im Kreis zu fahren. */
        boolean schiebtHerein;

        Ende(LeitungBE rohr, Direction seite) {
            this.rohr = rohr;
            this.seite = seite;
            ziel = rohr.getBlockPos().relative(seite);
            // Ist der Nachbarchunk noch nicht da, sieht nachsehen() nichts
            kern = ziel;
            items = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, ziel, seite.getOpposite());
            fluide = BlockCapabilityCache.create(Capabilities.FluidHandler.BLOCK, level, ziel, seite.getOpposite());
            strom = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level, ziel, seite.getOpposite());
            nachsehen();
        }

        void nachsehen() {
            if (level.isLoaded(ziel)) {
                kern = Anlagen.kernPos(level.getBlockState(ziel), ziel);
                geraet = Anlagen.kern(level, ziel);
                BlockState s = level.getBlockState(ziel);
                if (s.getBlock() instanceof ChestBlock && s.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    // Beide Hälften einer Doppelkiste sind ein Ziel
                    BlockPos andere = ziel.relative(ChestBlock.getConnectedDirection(s));
                    kern = andere.compareTo(ziel) < 0 ? andere : ziel;
                }
                schiebtHerein = s.getBlock() instanceof HopperBlock && s.getValue(HopperBlock.FACING) == seite.getOpposite();
            }
        }

        Modus modus() {
            return rohr.modus(seite);
        }

        boolean unser() {
            return geraet instanceof MaschinenBE || geraet instanceof AnlagenBE && !lager();
        }

        boolean lager() {
            return geraet instanceof AkkuBE || geraet instanceof TankBE;
        }

        boolean gibt() {
            return modus() == Modus.HERAUS || modus() == Modus.AUTO && unser();
        }

        boolean nimmt() {
            return modus() == Modus.HINEIN || modus() == Modus.AUTO && !schiebtHerein;
        }

        int gruppe(int faecher, @Nullable ItemStack was) {
            if (geraet instanceof MaschinenBE m) {
                return was == null || m.bevorzugt(was) ? 0 : 1;
            }
            return unser() ? 0 : lager() || faecher > 5 ? 3 : 2;
        }

        /** Akkus geben und nehmen: sie füllen sich aus Kraftwerken und versorgen Verbraucher. */
        boolean speicher() {
            IEnergyStorage e = strom.getCapability();
            return modus() == Modus.AUTO && e != null && !(geraet instanceof ErzeugerBE) && e.canExtract() && e.canReceive();
        }

        boolean kraftwerk() {
            IEnergyStorage e = strom.getCapability();
            return e != null && e.canExtract() && (modus() == Modus.HERAUS || modus() == Modus.AUTO && (geraet instanceof ErzeugerBE || !e.canReceive()));
        }

        boolean verbraucher() {
            IEnergyStorage e = strom.getCapability();
            return e != null && e.canReceive() && (modus() == Modus.HINEIN || modus() == Modus.AUTO && !speicher() && !(geraet instanceof ErzeugerBE));
        }
    }

    LeitungsNetz(ServerLevel level, List<LeitungBE> rohre) {
        this.level = level;
        this.rohre = rohre;
        for (LeitungBE r : rohre) {
            for (Direction d : Direction.values()) {
                if (LeitungBlock.arm(level, r, d) == LeitungBlock.Arm.ENDE) {
                    enden.add(new Ende(r, d));
                }
            }
        }
    }

    void tick() {
        if (enden.size() < 2) {
            return;
        }
        long t = level.getGameTime();
        if (t % 20 == 0) {
            enden.forEach(Ende::nachsehen);
        }
        beschaeftigt = true;
        try {
            stromTick();
            if (t % 5 == 0) {
                fluideTick();
            }
            if (t % 8 == 0) {
                itemsTick();
            }
        } finally {
            beschaeftigt = false;
        }
    }

    /** Alle passenden Enden, jedes Mal bei einem anderen beginnend. */
    private List<Ende> reihum(Predicate<Ende> ja, int start) {
        List<Ende> l = new ArrayList<>(enden.size());
        for (Ende e : enden) {
            if (ja.test(e)) {
                l.add(e);
            }
        }
        if (l.size() > 1) {
            Collections.rotate(l, start % l.size());
        }
        return l;
    }

    // ------------------------------------------------------------ Gegenstände

    private void itemsTick() {
        for (Ende q : enden) {
            IItemHandler h = q.gibt() ? q.items.getCapability() : null;
            if (h == null) {
                continue;
            }
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack da = h.extractItem(i, 64, true);
                if (da.isEmpty()) {
                    continue;
                }
                int geht = da.getCount() - verteilen(da, q.kern, true, true).getCount();
                if (geht > 0) {
                    ItemStack rest = verteilen(h.extractItem(i, geht, false), q.kern, false, true);
                    if (!rest.isEmpty()) {
                        // Nur wenn ein fremder Block bei der Probe geschwindelt hat
                        Containers.dropItemStack(level, q.rohr.getBlockPos().getX(), q.rohr.getBlockPos().getY(), q.rohr.getBlockPos().getZ(), rest);
                    }
                }
            }
        }
    }

    ItemStack verteilen(ItemStack s, BlockPos nicht, boolean nurProbe) {
        return verteilen(s, nicht, nurProbe, false);
    }

    private ItemStack verteilen(ItemStack s, BlockPos nicht, boolean nurProbe, boolean innen) {
        if (beschaeftigt && !innen) {
            return s;
        }
        boolean vorher = beschaeftigt;
        beschaeftigt = true;
        ItemStack rest = s.copy();
        // Berühren mehrere Enden dasselbe Gerät, zählt sein Platz in der Probe nur einmal. Sonst nähme die Quelle mehr heraus, als hineingeht.
        Set<BlockPos> gezaehlt = new HashSet<>();
        for (int g = 0; g < GRUPPEN && !rest.isEmpty(); g++) {
            int gr = g;
            List<Ende> ziele = reihum(e -> {
                IItemHandler h = e.nimmt() && !e.kern.equals(nicht) && !e.ziel.equals(nicht) ? e.items.getCapability() : null;
                return h != null && e.gruppe(h.getSlots(), s) == gr;
            }, runde);
            // Erst jedem seinen Anteil, dann dem Nächstbesten den Rest
            int anteil = ziele.isEmpty() ? 0 : Math.max(1, rest.getCount() / ziele.size());
            if (nurProbe || ziele.size() < 2) {
                anteil = rest.getCount();
            }
            for (int lauf = 0; lauf < 2 && !rest.isEmpty(); lauf++) {
                for (Ende e : ziele) {
                    int n = lauf == 0 ? Math.min(anteil, rest.getCount()) : rest.getCount();
                    if (n > 0 && !(nurProbe && gezaehlt.contains(e.kern))) {
                        ItemStack zurueck = ItemHandlerHelper.insertItemStacked(e.items.getCapability(), rest.copyWithCount(n), nurProbe);
                        rest.shrink(n - zurueck.getCount());
                        if (zurueck.getCount() < n) {
                            gezaehlt.add(e.kern);
                        }
                    }
                }
                if (nurProbe) {
                    break;
                }
            }
        }
        if (!nurProbe) {
            runde = runde + 1 & 0xFFFFFF;
        }
        beschaeftigt = vorher;
        return rest.isEmpty() ? ItemStack.EMPTY : rest;
    }

    // ------------------------------------------------------------ Flüssigkeit

    private void fluideTick() {
        for (Ende q : enden) {
            IFluidHandler h = q.gibt() ? q.fluide.getCapability() : null;
            if (h == null) {
                continue;
            }
            for (int i = 0; i < h.getTanks(); i++) {
                FluidStack f = h.getFluidInTank(i);
                if (f.isEmpty()) {
                    continue;
                }
                FluidStack da = h.drain(f.copyWithAmount(Math.min(f.getAmount(), SCHLUCK * 4)), FluidAction.SIMULATE);
                if (!da.isEmpty()) {
                    int geht = verteilen(da, q.kern, FluidAction.SIMULATE, true);
                    if (geht > 0) {
                        verteilen(h.drain(da.copyWithAmount(geht), FluidAction.EXECUTE), q.kern, FluidAction.EXECUTE, true);
                    }
                }
            }
        }
    }

    int verteilen(FluidStack f, BlockPos nicht, FluidAction a) {
        return verteilen(f, nicht, a, false);
    }

    /** Sagt, wie viel hineinging. */
    private int verteilen(FluidStack f, BlockPos nicht, FluidAction a, boolean innen) {
        if (beschaeftigt && !innen) {
            return 0;
        }
        boolean vorher = beschaeftigt;
        beschaeftigt = true;
        int rest = f.getAmount();
        Set<BlockPos> gezaehlt = new HashSet<>();
        for (int g = 0; g < GRUPPEN && rest > 0; g++) {
            int gr = g;
            List<Ende> ziele = reihum(e -> e.nimmt() && !e.kern.equals(nicht) && !e.ziel.equals(nicht) && e.gruppe(0, null) == gr && e.fluide.getCapability() != null, runde);
            int anteil = a.simulate() || ziele.size() < 2 ? rest : Math.max(1, rest / ziele.size());
            for (int lauf = 0; lauf < (a.simulate() ? 1 : 2) && rest > 0; lauf++) {
                for (Ende e : ziele) {
                    int n = lauf == 0 ? Math.min(anteil, rest) : rest;
                    if (n > 0 && !(a.simulate() && gezaehlt.contains(e.kern))) {
                        int geht = e.fluide.getCapability().fill(f.copyWithAmount(n), a);
                        rest -= geht;
                        if (geht > 0) {
                            gezaehlt.add(e.kern);
                        }
                    }
                }
            }
        }
        if (a.execute()) {
            runde = runde + 1 & 0xFFFFFF;
        }
        beschaeftigt = vorher;
        return f.getAmount() - rest;
    }

    // ------------------------------------------------------------ Strom

    private void stromTick() {
        // Der Strom zählt für sich, sonst trifft er mit den Gegenständen immer wieder dieselbe Reihenfolge
        int takt = (int) (level.getGameTime() & 0xFFFFFF);
        List<Ende> kraftwerke = reihum(Ende::kraftwerk, 0);
        List<Ende> speicher = reihum(Ende::speicher, takt);
        if (kraftwerke.isEmpty() && speicher.isEmpty()) {
            return;
        }
        List<Ende> verbraucher = reihum(Ende::verbraucher, takt);
        fliessen(kraftwerke, verbraucher);
        fliessen(speicher, verbraucher);
        fliessen(kraftwerke, speicher);
    }

    private static void fliessen(List<Ende> von, List<Ende> nach) {
        for (Ende z : nach) {
            IEnergyStorage hin = z.strom.getCapability();
            for (Ende q : von) {
                IEnergyStorage her = q.strom.getCapability();
                if (hin == null || her == null || q.kern.equals(z.kern)) {
                    continue;
                }
                int n = hin.receiveEnergy(her.extractEnergy(Integer.MAX_VALUE, true), true);
                if (n > 0) {
                    hin.receiveEnergy(her.extractEnergy(n, false), false);
                }
            }
        }
    }

    int verteilen(int fe, BlockPos nicht, boolean nurProbe) {
        if (beschaeftigt || fe <= 0) {
            return 0;
        }
        beschaeftigt = true;
        int takt = (int) (level.getGameTime() & 0xFFFFFF);
        int rest = fe;
        try {
            for (int g = 0; g < 2 && rest > 0; g++) {
                for (Ende z : reihum(g == 0 ? Ende::verbraucher : Ende::speicher, takt)) {
                    if (rest > 0 && !z.kern.equals(nicht) && !z.ziel.equals(nicht)) {
                        rest -= z.strom.getCapability().receiveEnergy(rest, nurProbe);
                    }
                }
            }
        } finally {
            beschaeftigt = false;
        }
        return fe - rest;
    }
}
