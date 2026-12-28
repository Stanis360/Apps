package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.me.Zustand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Erdwärme: kein Brennstoff, dafür dauert es fünf Minuten, bis das Gestein sie voll hergibt. */
public final class ErdwaermeBE extends ErzeugerBE {
    private static final int ANLAUF = 6000;
    private int waerme;

    public ErdwaermeBE(BlockPos pos, BlockState state) {
        super(pos, state, 240);
    }

    @Override
    protected boolean brauchtBrennstoff() {
        return false;
    }

    @Override
    protected long erzeugen() {
        waerme = Math.min(ANLAUF, waerme + 1);
        zustand = Zustand.LAEUFT;
        return Math.round(volleLeistung() * (0.1 + 0.9 * waerme / ANLAUF));
    }

    @Override
    protected void leerlauf() {
        waerme = eingeschaltet() ? Math.min(ANLAUF, waerme + 1) : Math.max(0, waerme - 1);
    }

    @Override
    public double fortschritt() {
        return (double) waerme / ANLAUF;
    }

    @Override
    protected void anzeigen(Anzeige a) {
        super.anzeigen(a);
        a.balken(Component.translatable("text.bunkerwerk.erdwaerme.waerme", 100 * waerme / ANLAUF), waerme, ANLAUF, 0xFF8A2A);
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putInt("waerme", waerme);
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        super.zurueck(t, p);
        waerme = t.getInt("waerme");
    }
}
