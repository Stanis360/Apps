package io.github.stanis360.leerenwerk.versand;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.anlage.AnlagenBE;
import io.github.stanis360.leerenwerk.anlage.AnlagenMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Schickt riesige Mengen an Kunden jenseits der Leere. Dafür gibt es Sternsiegel und einen höheren Rang. */
public final class VersandrampeBE extends AnlagenBE {
    public static final int PLAETZE = 3;
    /** Strom für ein verschicktes Stück */
    public static final int KOSTEN = 200;
    private static final int TAKT = 5;
    /** So lange muss man nach dem Tauschen warten, sonst würde man einfach den billigsten Auftrag suchen. */
    private static final int TAUSCHPAUSE = 20 * 60 * 3;

    private static final class Platz {
        Auftragsliste.Auftrag auftrag;
        int rang;
        int[] da;
        boolean an;
        int pause;

        int fehlt(int i) {
            return Auftragsliste.menge(auftrag.posten().get(i), rang) - da[i];
        }

        boolean fertig() {
            for (int i = 0; i < da.length; i++) {
                if (fehlt(i) > 0) {
                    return false;
                }
            }
            return true;
        }
    }

    private final Platz[] plaetze = new Platz[PLAETZE];
    private int erledigt;
    /** Zählt jeden Start, damit der Client die Kiste fliegen lässt. */
    private int starts;
    private int seitStart;
    /** Nur im Client */
    public int gezeigteStarts;
    public long startZeit = -1000;

    public VersandrampeBE(BlockPos pos, BlockState state) {
        super("versandrampe", pos, state, new Mass(4, 2, 0, 0, 0, true, false));
    }

    @Override
    protected boolean nimmt(int fach, ItemStack s) {
        return s.getComponentsPatch().isEmpty() && gesucht(s.getItem()) > 0;
    }

    @Override
    protected long stromPlatz() {
        return (long) KOSTEN * durchsatz() * 200;
    }

    /** Stück je Tick */
    public int durchsatz() {
        return 16 * Stufe.gleichzeitig(stufe());
    }

    /** Wie viel alle eingeschalteten Aufträge davon noch brauchen. */
    public long gesucht(Item item) {
        long n = 0;
        for (Platz p : plaetze) {
            if (p == null || !p.an) {
                continue;
            }
            for (int i = 0; i < p.da.length; i++) {
                n += p.auftrag.posten().get(i).item() == item ? Math.max(0, p.fehlt(i)) : 0;
            }
        }
        return n;
    }

    public int erledigt() {
        return erledigt;
    }

    public int rang() {
        return Auftragsliste.rang(erledigt);
    }

    @Override
    protected boolean arbeiten() {
        boolean einer = false;
        for (int i = 0; i < PLAETZE; i++) {
            if (plaetze[i] == null) {
                neu(i);
            }
            plaetze[i].pause = Math.max(0, plaetze[i].pause - 1);
            einer |= plaetze[i].an;
        }
        seitStart++;
        int darf = (int) Math.min(durchsatz() * (long) TAKT, strom.getEnergyStored() / KOSTEN);
        if (level.getGameTime() % TAKT != 0) {
            return lage.equals("laeuft");
        }
        int weg = 0;
        for (int f = 0; f < rein.getSlots() && weg < darf; f++) {
            ItemStack s = rein.getStackInSlot(f);
            if (s.isEmpty()) {
                continue;
            }
            int n = verbuchen(s.getItem(), Math.min(s.getCount(), darf - weg));
            weg += n;
            if (n > 0) {
                rein.nimm(f, n);
            } else if (fertig.isEmpty()) {
                // Der Auftrag ist inzwischen erledigt oder ausgeschaltet, die Ware geht zurück.
                fertig.add(s.copy());
                rein.nimm(f, s.getCount());
            }
        }
        if (me.verbunden()) {
            weg += ausDemNetz(darf - weg);
        }
        if (weg > 0) {
            strom.weg(weg * KOSTEN, false);
            if (seitStart >= 40) {
                seitStart = 0;
                starts++;
            }
            merken();
        }
        lage = !einer ? "auswahl" : weg > 0 ? "laeuft" : darf == 0 ? "strom" : "ware";
        return weg > 0;
    }

    private int ausDemNetz(int darf) {
        int weg = 0;
        for (Platz p : plaetze) {
            if (p == null || !p.an) {
                continue;
            }
            // Beim Verbuchen des letzten Stücks wird der Platz neu besetzt, darum die Liste vorher merken.
            for (Auftragsliste.Posten posten : List.copyOf(p.auftrag.posten())) {
                long will = Math.min(darf - weg, gesucht(posten.item()));
                if (will > 0) {
                    ItemStack da = me.holen(new ItemStack(posten.item()).copyWithCount((int) will));
                    weg += da.isEmpty() ? 0 : verbuchen(posten.item(), da.getCount());
                }
            }
        }
        return weg;
    }

    /** Schreibt bis zu n Stück gut und gibt zurück, wie viele gebraucht wurden. */
    private int verbuchen(Item item, int n) {
        int rest = n;
        for (int k = 0; k < PLAETZE && rest > 0; k++) {
            Platz p = plaetze[k];
            if (p == null || !p.an) {
                continue;
            }
            for (int i = 0; i < p.da.length && rest > 0; i++) {
                if (p.auftrag.posten().get(i).item() == item) {
                    int m = Math.clamp(p.fehlt(i), 0, rest);
                    p.da[i] += m;
                    rest -= m;
                }
            }
            if (p.fertig()) {
                abschliessen(k);
            }
        }
        return n - rest;
    }

    private void abschliessen(int k) {
        Platz p = plaetze[k];
        erledigt++;
        fertig.add(new ItemStack(Register.item("sternsiegel"), Auftragsliste.siegel(p.auftrag, p.rang)));
        // Einmal am Ende des Wegs, danach alle zehn Aufträge
        int ganz = Auftragsliste.RAENGE * Auftragsliste.JE_RANG;
        if (erledigt >= ganz && (erledigt - ganz) % 10 == 0) {
            fertig.add(new ItemStack(Register.item("leerenstern")));
        }
        boolean an = p.an;
        neu(k);
        plaetze[k].an = false;
        starts++;
        level.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 0.6f, 1.2f);
        if (an && level instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.FIREWORK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.8, worldPosition.getZ() + 0.5, 60, 0.3, 0.6, 0.3, 0.15);
        }
        merken();
    }

    /** Besetzt einen Platz neu, möglichst mit etwas, das noch nicht aushängt und zum Rang passt. */
    private void neu(int k) {
        String alt = plaetze[k] == null ? "" : plaetze[k].auftrag.id();
        List<Auftragsliste.Auftrag> wahl = new ArrayList<>();
        for (Auftragsliste.Auftrag a : Auftragsliste.ALLE) {
            boolean haengt = a.id().equals(alt);
            for (Platz p : plaetze) {
                haengt |= p != null && p.auftrag == a;
            }
            if (a.rang() <= rang() && !haengt) {
                wahl.add(a);
            }
        }
        setzen(k, wahl.get(level.random.nextInt(wahl.size())), rang());
    }

    public void setzen(int k, Auftragsliste.Auftrag a, int rang) {
        Platz p = new Platz();
        p.auftrag = a;
        p.rang = rang;
        p.da = new int[a.posten().size()];
        plaetze[k] = p;
        merken();
    }

    public void einschalten(int k, boolean an) {
        plaetze[k].an = an;
        merken();
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        if (was.equals("inventar")) {
            Inventory inv = p.getInventory();
            for (int i = 0; i < inv.items.size(); i++) {
                ItemStack s = inv.items.get(i);
                int darf = strom.getEnergyStored() / KOSTEN;
                if (!s.isEmpty() && darf > 0 && s.getComponentsPatch().isEmpty()) {
                    int n = verbuchen(s.getItem(), Math.min(darf, s.getCount()));
                    s.shrink(n);
                    strom.weg(n * KOSTEN, false);
                }
            }
            inv.setChanged();
            return;
        }
        if (wert < 0 || wert >= PLAETZE || plaetze[wert] == null) {
            return;
        }
        if (was.equals("liefern")) {
            einschalten(wert, !plaetze[wert].an);
        } else if (was.equals("tauschen") && plaetze[wert].pause == 0) {
            neu(wert);
            plaetze[wert].pause = TAUSCHPAUSE;
        }
    }

    @Override
    public void faecher(AnlagenMenu m) {
        for (int i = 0; i < 2; i++) {
            m.fach(raus, i, 184 + i * 18, 19, false);
        }
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putInt("erledigt", erledigt);
        t.put("plaetze", liste());
    }

    private ListTag liste() {
        ListTag l = new ListTag();
        for (Platz p : plaetze) {
            CompoundTag c = new CompoundTag();
            if (p != null) {
                c.putString("id", p.auftrag.id());
                c.putInt("rang", p.rang);
                c.putIntArray("da", p.da);
                c.putBoolean("an", p.an);
                c.putInt("pause", p.pause);
            }
            l.add(c);
        }
        return l;
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putInt("starts", starts);
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        int neu = t.getInt("starts");
        if (neu != gezeigteStarts && level != null && startZeit != -1000) {
            startZeit = level.getGameTime();
        } else if (startZeit == -1000) {
            startZeit = -999;
        }
        gezeigteStarts = neu;
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        if (plaetze[0] != null) {
            t.putInt("erledigt", erledigt);
            t.put("plaetze", liste());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        erledigt = t.getInt("erledigt");
        ListTag l = t.getList("plaetze", Tag.TAG_COMPOUND);
        for (int i = 0; i < PLAETZE; i++) {
            CompoundTag c = l.getCompound(i);
            Auftragsliste.Auftrag a = Auftragsliste.von(c.getString("id"));
            // Gibt es den Auftrag in einer neuen Version nicht mehr, wird der Platz neu besetzt.
            if (a == null) {
                plaetze[i] = null;
                continue;
            }
            setzen(i, a, Math.max(1, c.getInt("rang")));
            int[] da = c.getIntArray("da");
            System.arraycopy(da, 0, plaetze[i].da, 0, Math.min(da.length, plaetze[i].da.length));
            plaetze[i].an = c.getBoolean("an");
            plaetze[i].pause = c.getInt("pause");
        }
    }
}
