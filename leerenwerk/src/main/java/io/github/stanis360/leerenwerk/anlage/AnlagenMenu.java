package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.maschine.GrossMenu;
import io.github.stanis360.leerenwerk.maschine.Lager;
import io.github.stanis360.leerenwerk.maschine.Seite;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;

/** Das Menü aller Anlagen. Welche Fächer es hat, legt die Anlage fest. */
public final class AnlagenMenu extends GrossMenu {
    public static final int ARBEIT = 0;
    public static final int SEITEN = 1;
    /** Nur beim Leerenkraftwerk */
    public static final int FILTER = 2;

    /** Nur im Client: welcher Reiter offen ist. */
    public int reiter;
    /** Nur im Client: welches Blatt der Ausgangsfächer zu sehen ist. */
    public int blatt;

    public AnlagenMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (AnlagenBE) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public AnlagenMenu(int id, Inventory inv, AnlagenBE be) {
        super(Anlagen.MENUE.get(), id, inv, be, be::zustandFuersMenue);
        be.faecher(this);
        for (int i = 0; i < be.module.getSlots(); i++) {
            addSlot(new Fach(be.module, i, 150 + i * 18, 84, true, () -> true));
        }
        spielerFaecher(inv, 33, 140);
    }

    public void fach(Lager l, int i, int x, int y, boolean hinein) {
        addSlot(new Fach(l, i, x, y, hinein, () -> reiter == ARBEIT));
    }

    /** Ein Ausgangsfach auf einem von mehreren Blättern. */
    public void blatt(Lager l, int i, int x, int y, int blatt) {
        addSlot(new Fach(l, i, x, y, false, () -> reiter == ARBEIT && this.blatt == blatt));
    }

    public AnlagenBE anlage() {
        return (AnlagenBE) be;
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        AnlagenBE a = anlage();
        switch (was) {
            case "seite" -> {
                if (wert >= 0 && wert < 24) {
                    a.seite(wert / 4, Seite.values()[wert % 4]);
                }
            }
            case "netz" -> a.insNetz(wert != 0);
            case "leeren" -> {
                var t = wert < 3 ? a.tankRein : a.tankRaus;
                if (wert >= 0 && wert % 3 < t.getTanks()) {
                    t.leeren(wert % 3);
                }
            }
            default -> a.aktion(p, was, text, wert);
        }
    }
}
