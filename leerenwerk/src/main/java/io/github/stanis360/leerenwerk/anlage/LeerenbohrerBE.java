package io.github.stanis360.leerenwerk.anlage;

import io.github.stanis360.leerenwerk.maschine.Lager;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Fördert Erze aus der Leere. Je mehr Gestänge verbaut ist, desto tiefer kommt der Bohrkopf. */
public final class LeerenbohrerBE extends FoerderBE {
    public final Lager filter = new Lager(1, () -> 1, (i, s) -> erz(s), this::merken);
    private int gestaenge;
    private int ziel = Bohrplan.schichten().size() - 1;
    /** Jede Stufe öffnet die nächste Schicht. */
    private static final int[] HOECHSTENS = {16, 48, 96, 192, 256};

    private double tiefe;
    /** Nur im Client: Tiefe des Bohrkopfs. */
    public float gezeigteTiefe;

    public LeerenbohrerBE(BlockPos pos, BlockState state) {
        super("leerenbohrer", pos, state, 1, 36);
    }

    private static boolean erz(ItemStack s) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
        return Bohrplan.schichten().stream().flatMap(b -> b.funde().stream()).anyMatch(f -> f.id().equals(id));
    }

    @Override
    protected boolean nimmt(int fach, ItemStack s) {
        return s.is(gestaenge());
    }

    public int hoechstens() {
        return HOECHSTENS[stufe() - 1];
    }

    public int gestaengeZahl() {
        return gestaenge;
    }

    public double tiefe() {
        return tiefe;
    }

    public int schicht() {
        return Bohrplan.schicht(tiefe);
    }

    public void ziel(int schicht) {
        ziel = Math.clamp(schicht, 0, Bohrplan.schichten().size() - 1);
        merken();
    }

    @Override
    protected int ticks() {
        return 40;
    }

    @Override
    protected int fe() {
        return 20;
    }

    @Override
    protected Map<Item, Double> chancen() {
        return Bohrplan.chancen(schicht(), filter.getStackInSlot(0).getItem());
    }

    @Override
    protected boolean arbeiten() {
        if (gestaenge < hoechstens() && !rein.getStackInSlot(0).isEmpty()) {
            rein.nimm(0, 1);
            gestaenge++;
        }
        // Der Kopf hängt am unteren Rand der gewählten Schicht, wenn das Gestänge reicht.
        int unten = ziel + 1 < Bohrplan.schichten().size() ? Bohrplan.schichten().get(ziel + 1).tiefe() - 1 : hoechstens();
        int soll = Math.min(gestaenge, unten);
        if (tiefe != soll) {
            tiefe = tiefe < soll ? Math.min(soll, tiefe + 0.2) : Math.max(soll, tiefe - 0.2);
            merken();
        }
        return super.arbeiten();
    }

    @Override
    public void aktion(ServerPlayer p, String was, String text, int wert) {
        if (was.equals("schicht")) {
            ziel(wert);
        }
    }

    @Override
    public void faecher(AnlagenMenu m) {
        m.fach(rein, 0, 114, 84, true);
        m.fach(filter, 0, 132, 84, true);
        super.faecher(m);
    }

    @Override
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {
        super.zustand(t, p);
        t.putInt("gestaenge", gestaenge);
        t.putInt("hoechstens", hoechstens());
        t.putInt("ziel", ziel);
        t.putFloat("tiefe", (float) tiefe);
    }

    @Override
    protected void bild(CompoundTag t) {
        t.putFloat("tiefe", (float) tiefe);
    }

    @Override
    protected void bildLesen(CompoundTag t) {
        gezeigteTiefe = t.getFloat("tiefe");
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.put("filter", filter.serializeNBT(p));
        t.putInt("gestaenge", gestaenge);
        t.putInt("ziel", ziel);
        t.putDouble("tiefe", tiefe);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        filter.deserializeNBT(p, t.getCompound("filter"));
        gestaenge = t.getInt("gestaenge");
        ziel(t.contains("ziel") ? t.getInt("ziel") : 99);
        tiefe = t.getDouble("tiefe");
    }
}
