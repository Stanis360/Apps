package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Holt aus Strom und Leere immer neue Stücke nach einer Liste mit Chancen. */
public abstract class FoerderBE extends AnlagenBE {
    private double fortschritt;

    protected FoerderBE(String id, BlockPos pos, BlockState state, int rein, int raus) {
        super(id, pos, state, new Mass(rein, raus, 4, 0, 0, true, false));
    }

    protected abstract int ticks();

    protected abstract int fe();

    protected abstract Map<Item, Double> chancen();

    @Override
    protected int fachRaus() {
        return Stufe.fach(stufe()) * 4;
    }

    @Override
    protected long stromPlatz() {
        return fe() * 1000L * Stufe.gleichzeitig(stufe());
    }

    @Override
    protected boolean modulPasst(ItemStack s) {
        return istModul(s, "modul_tempo", "modul_spar", "modul_stern") || istModul(s, "modul_ertrag") && modul("modul_ertrag") < 2 || istModul(s, "modul_ueberlauf") && modul("modul_ueberlauf") < 1;
    }

    protected int feJeTick() {
        return (int) Math.ceil(fe() * Stufe.gleichzeitig(stufe()) * verbrauch() * tempo());
    }

    @Override
    protected boolean arbeiten() {
        if (!fertig.isEmpty()) {
            // Eine volle Sorte fällt zurück in die Leere, erst wenn gar nichts mehr passt, steht die Anlage.
            if (chancen().keySet().stream().noneMatch(i -> raus.dazu(new ItemStack(i), true).isEmpty())) {
                lage = "voll";
                return false;
            }
            fertig.forEach(s -> zaehlwerk.dazu(s.getItem(), -s.getCount(), level.getGameTime()));
            fertig.clear();
        }
        int kosten = feJeTick();
        double anteil = strom.weg(kosten, false) / (double) kosten;
        if (anteil < 0.02) {
            lage = "strom";
            return false;
        }
        lage = "laeuft";
        fortschritt += tempo() * anteil;
        if (fortschritt >= ticks()) {
            fortschritt -= ticks();
            foerdern(Stufe.gleichzeitig(stufe()) * (1 + 0.15 * modul("modul_ertrag")));
        }
        return true;
    }

    private void foerdern(double menge) {
        Map<Item, Double> chancen = chancen();
        if (menge >= 64) {
            // Bei großen Mengen genügt der Erwartungswert, gewürfelt wird nur der Rest.
            chancen.forEach((i, p) -> dazu(i, wuerfeln(menge * p, level.random)));
        } else {
            for (int n = wuerfeln(menge, level.random); n > 0; n--) {
                double z = level.random.nextDouble();
                for (Map.Entry<Item, Double> e : chancen.entrySet()) {
                    z -= e.getValue();
                    if (z <= 0) {
                        dazu(e.getKey(), 1);
                        break;
                    }
                }
            }
        }
        liefern();
    }

    private void dazu(Item i, int n) {
        if (n <= 0) {
            return;
        }
        zaehlwerk.dazu(i, n, level.getGameTime());
        for (ItemStack s : fertig) {
            if (s.is(i)) {
                s.grow(n);
                return;
            }
        }
        fertig.add(new ItemStack(i, n));
    }

    @Override
    public void faecher(AnlagenMenu m) {
        for (int i = 0; i < raus.getSlots(); i++) {
            m.blatt(raus, i, 114 + i % 6 * 18, 24 + i % 18 / 6 * 18, i / 18);
        }
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        t.putFloat("fortschritt", (float) (fortschritt / ticks()));
        t.putLong("fe", feJeTick());
        t.putFloat("jeMinute", (float) (Stufe.gleichzeitig(stufe()) * (1 + 0.15 * modul("modul_ertrag")) * tempo() * 1200 / ticks()));
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putDouble("fortschritt", fortschritt);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        fortschritt = t.getDouble("fortschritt");
    }

    static Item gestaenge() {
        return Register.item("bohrgestaenge");
    }
}
