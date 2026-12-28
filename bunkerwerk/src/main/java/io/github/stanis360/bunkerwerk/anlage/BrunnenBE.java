package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.maschine.Tanks;
import io.github.stanis360.bunkerwerk.me.Zustand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** Der Tiefbrunnen. Wasser kommt sofort, zu den tieferen Quellen bohrt er sich einmal durch und behält sie dann. */
public final class BrunnenBE extends AnlagenBE {
    private static final int TAKT = 10;
    /** So lange bohrt Stufe 1 je Quelle tiefer. */
    private static final int BOHRZEIT = 1200;
    private final Tanks tanks = new Tanks(0, Inhalt.BRUNNEN.size(), () -> 16_000 * faktor(), (i, f) -> false, this::setChanged);
    public final Strom strom = new Strom(() -> 200L * 120 * faktor(), this::setChanged);
    private int quelle_;
    /** Bohrfortschritt in Ticks der Stufe 1, von oben nach unten. */
    private int gebohrt;
    private int takt;

    public BrunnenBE(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected Strom strom() {
        return strom;
    }

    @Override
    protected Tanks tanks() {
        return tanks;
    }

    private long verbrauch() {
        return 20L * faktor() * (quelle_ == 0 ? 1 : 2 + quelle_);
    }

    public boolean offen(int i) {
        return gebohrt >= i * BOHRZEIT;
    }

    private static FluidStack fluid(int i, int menge) {
        return new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.parse(Inhalt.BRUNNEN.get(i).fluid())), menge);
    }

    /** mB je Sekunde. */
    private int foerderung() {
        return Inhalt.BRUNNEN.get(quelle_).menge() * faktor();
    }

    @Override
    protected Zustand schritt() {
        fluss = 0;
        if (verbunden() && level.getGameTime() % 10 == 0) {
            for (int i = 0; i < tanks.getTanks(); i++) {
                if (!tanks.getFluidInTank(i).isEmpty()) {
                    tanks.setzen(i, insNetz(tanks.getFluidInTank(i)));
                }
            }
        }
        boolean bohrt = !offen(quelle_);
        if (!bohrt && tanks.getFluidInTank(quelle_).getAmount() >= tanks.getTankCapacity(quelle_)) {
            return Zustand.VOLL;
        }
        if (!stromDa(verbrauch())) {
            return Zustand.KEIN_STROM;
        }
        strom.nehmen(verbrauch(), false);
        fluss = -verbrauch();
        if (bohrt) {
            gebohrt += 1 << stufe() - 1;
        } else if (++takt >= TAKT) {
            takt = 0;
            FluidStack rest = insNetz(fluid(quelle_, foerderung() * TAKT / 20));
            if (!rest.isEmpty()) {
                tanks.fuellen(quelle_, rest, false);
            }
        }
        return Zustand.LAEUFT;
    }

    @Override
    public double fortschritt() {
        return offen(quelle_) ? (double) takt / TAKT : (double) gebohrt / (quelle_ * BOHRZEIT);
    }

    @Override
    public Component meldung() {
        Component f = fluid(quelle_, 1).getHoverName();
        return zustand != Zustand.LAEUFT ? super.meldung() : offen(quelle_) ? Component.translatable("text.bunkerwerk.brunnen.laeuft", f, Zahl.eimer(foerderung()))
                : Component.translatable("text.bunkerwerk.brunnen.bohrt", f);
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.strom(strom).fluid(tanks.getFluidInTank(quelle_), tanks.getTankCapacity(quelle_));
        if (!offen(quelle_)) {
            a.balken(Component.translatable("text.bunkerwerk.brunnen.bohrt", fluid(quelle_, 1).getHoverName()), gebohrt, (long) quelle_ * BOHRZEIT, 0xC9641A);
        } else {
            a.zeile("brunnen.laeuft", fluid(quelle_, 1).getHoverName(), Zahl.eimer(foerderung()));
        }
        a.zeile("verbrauch", Zahl.kurz(verbrauch()));
        for (int i = 0; i < Inhalt.BRUNNEN.size(); i++) {
            a.knopf("quelle" + i, fluid(i, 1).getHoverName(), i == quelle_);
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        if (was.startsWith("quelle") && was.length() == 7) {
            waehlen(was.charAt(6) - '0');
        } else {
            super.aktion(p, was, t);
        }
    }

    public void waehlen(int i) {
        if (i >= 0 && i < Inhalt.BRUNNEN.size()) {
            quelle_ = i;
            setChanged();
        }
    }

    @Override
    protected void behalten(CompoundTag t, HolderLookup.Provider p) {
        super.behalten(t, p);
        if (gebohrt > 0) {
            t.putInt("gebohrt", gebohrt);
        }
        if (quelle_ > 0) {
            t.putInt("quelle", quelle_);
        }
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        gebohrt = t.getInt("gebohrt");
        quelle_ = Math.clamp(t.getInt("quelle"), 0, Inhalt.BRUNNEN.size() - 1);
    }
}
