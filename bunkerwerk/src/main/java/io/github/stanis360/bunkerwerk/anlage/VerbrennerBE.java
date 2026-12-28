package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.stacks.AEFluidKey;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.Tanks;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/** Dieselblock und Gasturbine: Flüssigkeit oder Gas hinein, Strom heraus, sofort volle Leistung. */
public final class VerbrennerBE extends ErzeugerBE {
    private static final List<String> DIESEL = List.of("rohoel", "diesel", "biooel");
    private static final long RESERVE = 16_000;
    public final Tanks tank = new Tanks(1, 0, () -> 16_000 * faktor(), (i, f) -> wert(f.getFluid()) > 0, this::setChanged);
    /** Angebrochene Energie des letzten mB. */
    private double glut;
    /** Diese Brennstoffe lässt er im ME-Netz liegen. */
    private final Set<String> gesperrt = new HashSet<>();

    public VerbrennerBE(BlockPos pos, BlockState state) {
        super(pos, state, ((AnlagenBlock) state.getBlock()).id.equals("dieselblock") ? 480 : 2000);
        gesperrt.add("wasserstoff");
    }

    @Override
    protected Tanks tanks() {
        return tank;
    }

    private static boolean gehoert(String anlage, Inhalt.Fluid f) {
        return Inhalt.BRENNWERT.getOrDefault(Bunkerwerk.ID + ":" + f.id(), 0) > 0 && (anlage.equals("dieselblock") ? DIESEL.contains(f.id()) : f.gas());
    }

    private List<Inhalt.Fluid> brennstoffe() {
        return Inhalt.FLUIDE.stream().filter(f -> gehoert(art().id, f)).toList();
    }

    /** FE je mB. Höhere Stufen holen etwas mehr heraus. */
    private double wert(Fluid f) {
        for (Inhalt.Fluid x : brennstoffe()) {
            if (Register.FLUID.get(x.id()).get() == f) {
                return Inhalt.BRENNWERT.get(Bunkerwerk.ID + ":" + x.id()) * (1 + 0.25 * (stufe() - 1));
            }
        }
        return 0;
    }

    @Override
    protected long erzeugen() {
        if (nachladen && level.getGameTime() % 10 == 0 && tank.getFluidInTank(0).getAmount() < tank.getTankCapacity(0) / 2) {
            holen();
        }
        long soll = volleLeistung();
        FluidStack f = tank.getFluidInTank(0);
        double w = wert(f.getFluid());
        if (glut < soll && w > 0) {
            int n = (int) Math.min(f.getAmount(), Math.ceil((soll - glut) / w));
            glut += n * w;
            tank.nehmen(0, n);
        }
        if (glut < soll) {
            zustand = Zustand.FEHLT;
            return 0;
        }
        glut -= soll;
        zustand = Zustand.LAEUFT;
        return soll;
    }

    private void holen() {
        FluidStack da = tank.getFluidInTank(0);
        for (Inhalt.Fluid x : brennstoffe()) {
            Fluid f = Register.FLUID.get(x.id()).get();
            if (gesperrt.contains(x.id()) || !da.isEmpty() && da.getFluid() != f) {
                continue;
            }
            AEFluidKey k = AEFluidKey.of(f);
            long platz = tank.getTankCapacity(0) - da.getAmount();
            long n = Math.min(platz, ausNetz(k, platz + RESERVE, true) - RESERVE);
            if (n > 0) {
                tank.fuellen(0, new FluidStack(f, (int) ausNetz(k, n, false)), false);
                return;
            }
        }
    }

    @Override
    protected void anzeigen(Anzeige a) {
        super.anzeigen(a);
        a.fluid(tank.getFluidInTank(0), tank.getTankCapacity(0));
        double w = wert(tank.getFluidInTank(0).getFluid());
        if (w > 0) {
            a.zeile("brennstoff.je", Zahl.kurz(w), Zahl.eimer(Math.round(volleLeistung() * 20 / w)));
        }
        for (Inhalt.Fluid f : brennstoffe()) {
            a.knopf("stoff_" + f.id(), Component.translatable("fluid.bunkerwerk." + f.id()), nachladen && !gesperrt.contains(f.id()));
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        if (was.startsWith("stoff_") && brennstoffe().stream().anyMatch(f -> f.id().equals(was.substring(6)))) {
            if (!gesperrt.remove(was.substring(6))) {
                gesperrt.add(was.substring(6));
            }
            setChanged();
        } else {
            super.aktion(p, was, t);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putDouble("glut", glut);
        ListTag l = new ListTag();
        gesperrt.forEach(g -> l.add(StringTag.valueOf(g)));
        t.put("gesperrt", l);
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        glut = t.getDouble("glut");
        if (t.contains("gesperrt")) {
            gesperrt.clear();
            t.getList("gesperrt", Tag.TAG_STRING).forEach(e -> gesperrt.add(e.getAsString()));
        }
    }
}
