package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Inhalt;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

/** Der Schrottschacht: ein Kran holt, was der alte Bunker weggeworfen hat. */
public final class SchrottBE extends FoerderBE {
    public SchrottBE(BlockPos pos, BlockState state) {
        super(pos, state, 60);
    }

    @Override
    public List<Inhalt.Fund> funde() {
        return Inhalt.SCHROTT;
    }

    @Override
    public Component meldung() {
        return zustand == Zustand.LAEUFT ? Component.translatable("text.bunkerwerk.schrott.laeuft", faktor()) : super.meldung();
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.strom(strom).zeile("schrott.laeuft", faktor()).zeile("verbrauch", Zahl.kurz(verbrauch()));
    }
}
