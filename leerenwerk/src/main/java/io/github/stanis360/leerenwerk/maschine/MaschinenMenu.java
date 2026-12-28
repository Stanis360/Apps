package io.github.stanis360.leerenwerk.maschine;

import io.github.stanis360.leerenwerk.Inhalt;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.me.MeAnschluss.Musterart;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Das Menü aller dreißig Maschinen. */
public final class MaschinenMenu extends GrossMenu {
    public static final int ARBEIT = 0;
    public static final int REZEPTE = 1;
    public static final int SEITEN = 2;

    public final Inhalt.Maschine art;
    /** Nur im Client: welcher Reiter offen ist. */
    public int reiter;

    public MaschinenMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, (MaschinenBE) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    public MaschinenMenu(int id, Inventory inv, MaschinenBE be) {
        super(Register.MASCHINENMENUE.get(), id, inv, be, () -> be.zustand(be.getLevel().registryAccess()));
        art = be.art();
        int einX = einX(art) + art.fluessig_ein() * TANK;
        int ausX = ausX(art);
        // Der Client rechnet mit eigenen Fächern, den Inhalt schickt der Server.
        for (int i = 0; i < art.faecherEin(); i++) {
            addSlot(new Fach(be.rein, i, einX + i % 2 * 18, fachY(art.faecherEin(), i), true, () -> reiter == ARBEIT));
        }
        for (int i = 0; i < art.faecherProben(); i++) {
            addSlot(new Fach(be.proben, i, 70 + i * 18, 84, true, () -> reiter == ARBEIT));
        }
        for (int i = 0; i < 4; i++) {
            addSlot(new Fach(be.module, i, 150 + i * 18, 84, true, () -> reiter != REZEPTE));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Fach(be.me().muster, i, 33 + i * 18, 58, true, () -> reiter == REZEPTE && zustand.getInt("musterart") == Musterart.EIGENE.ordinal()));
        }
        for (int i = 0; i < art.faecherAus(); i++) {
            addSlot(new Fach(be.raus, i, ausX + i % ausSpalten(art) * 18, fachY(art.faecherAus() * 2 / ausSpalten(art), i * 2 / ausSpalten(art)), false, () -> reiter == ARBEIT));
        }
        spielerFaecher(inv, 33, 140);
    }

    /** Breite eines Tanks samt Abstand zum nächsten. */
    public static final int TANK = 15;

    /** Tanks und Fächer stehen zusammen in der Mitte ihrer Karte: links die Tanks, dann die Fächer, bei den Ergebnissen umgekehrt. */
    public static int einX(Inhalt.Maschine m) {
        return 65 - (m.fluessig_ein() * TANK + spalten(m.faecherEin()) * 18 - 2) / 2;
    }

    public static int ausX(Inhalt.Maschine m) {
        return 180 - (m.fluessig_aus() * TANK + ausSpalten(m) * 18 - 2) / 2;
    }

    /** Neben drei Tanks ist nur für eine Reihe Fächer Platz. */
    public static int ausSpalten(Inhalt.Maschine m) {
        return m.fluessig_aus() == 3 && m.faecherAus() <= 3 ? 1 : spalten(m.faecherAus());
    }

    private static int spalten(int faecher) {
        return Math.min(2, faecher);
    }

    private static int fachY(int faecher, int i) {
        return 24 + (3 - (faecher + 1) / 2) * 9 + i / 2 * 18;
    }

    /** Rohmetall direkt zu schmelzen bringt nur einen Barren statt zwei, und das Netz nimmt sonst irgendeinen der Wege. */
    private boolean roh(Rezept r) {
        return art.familie().equals("schmelzen") && r.eingaben().stream().flatMap(z -> java.util.Arrays.stream(z.zutat().getItems())).anyMatch(s -> s.is(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS));
    }

    private MaschinenBE maschine() {
        return (MaschinenBE) be;
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        MaschinenBE m = maschine();
        ResourceLocation id = ResourceLocation.tryParse(text);
        boolean rezept = !text.isEmpty() && id != null && Rezepte.finde(m.getLevel(), art.id(), id) != null;
        switch (was) {
            case "seite" -> {
                if (wert >= 0 && wert < 24) {
                    m.seite(wert / 4, Seite.values()[wert % 4]);
                }
            }
            case "netz" -> m.insNetz(wert != 0);
            case "art" -> m.me().art(Musterart.values()[Math.floorMod(wert, 3)]);
            case "buendel" -> m.me().buendel(wert);
            case "haken" -> {
                if (rezept) {
                    m.me().anhaken(id, wert != 0);
                }
            }
            case "alle" -> Rezepte.von(m.getLevel(), art.id()).forEach(r -> m.me().anhaken(r.id(), wert != 0 && !roh(r.value())));
            case "vorrat" -> {
                if (rezept) {
                    m.me().vorrat(id, Math.min(wert, 1_000_000_000));
                }
            }
            case "fest" -> m.fest(rezept ? id : null);
            case "leeren" -> {
                if (wert >= 0 && wert < 6) {
                    (wert < 3 ? m.tankRein : m.tankRaus).leeren(wert % 3);
                }
            }
            case "fuellen" -> {
                if (rezept) {
                    fuellen(p, Rezepte.finde(m.getLevel(), art.id(), id).value(), wert);
                }
            }
            default -> { }
        }
    }

    /** Aus JEI: Zutaten aus dem Inventar in die Maschine legen, wert 1 heißt so viele wie möglich. */
    private void fuellen(ServerPlayer p, Rezept r, int wert) {
        MaschinenBE m = maschine();
        for (Rezept.Zutat z : r.eingaben()) {
            int offen = wert == 0 ? z.anzahl() : Integer.MAX_VALUE;
            for (int i = 0; i < p.getInventory().items.size() && offen > 0; i++) {
                ItemStack s = p.getInventory().items.get(i);
                if (!s.isEmpty() && z.zutat().test(s)) {
                    ItemStack hin = s.copyWithCount(Math.min(offen, s.getCount()));
                    int weg = hin.getCount() - Transport.hinein(m.rein, art.faecherEin(), hin, false).getCount();
                    s.shrink(weg);
                    offen -= weg;
                }
            }
        }
        for (var probe : r.proben()) {
            if (m.proben.alles().stream().anyMatch(probe)) {
                continue;
            }
            for (ItemStack s : p.getInventory().items) {
                if (!s.isEmpty() && probe.test(s)) {
                    s.shrink(1 - m.proben.dazu(s.copyWithCount(1), false).getCount());
                    break;
                }
            }
        }
        p.getInventory().setChanged();
    }

    public List<RecipeHolder<Rezept>> rezepte() {
        return new ArrayList<>(Rezepte.von(be.getLevel(), art.id()));
    }

    public List<Slot> eigeneFaecher() {
        return slots.subList(0, eigene);
    }
}
