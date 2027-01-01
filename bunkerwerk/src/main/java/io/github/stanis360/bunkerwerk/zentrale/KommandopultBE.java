package io.github.stanis360.bunkerwerk.zentrale;

import appeng.api.config.Actionable;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import com.google.common.collect.ImmutableSet;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Werksnetz;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/** Das Pult der Zentrale. Beim ME-Netz tritt es als Besteller auf, damit seine Aufträge zu ihm gehören und mit ihm enden. */
public final class KommandopultBE extends WerksBE implements ICraftingRequester, ICraftingSimulationRequester {
    public final Vorrat vorrat = new Vorrat(this);
    /** Wer bei Störungen eine Zeile im Chat oder einen Ton will. Gilt je Spieler. */
    final Set<UUID> meldungImChat = new HashSet<>();
    final Set<UUID> meldungMitTon = new HashSet<>();

    public KommandopultBE(BlockPos pos, BlockState s) {
        super(ZentralenRegister.KOMMANDOPULT_BE.get(), pos, s);
    }

    @Override
    protected void knotenEinrichten(IManagedGridNode k) {
        k.addService(ICraftingRequester.class, this);
    }

    @Override
    public void arbeiten() {
        vorrat.arbeiten();
        if ((level.getGameTime() + worldPosition.hashCode()) % 10 == 0) {
            ZentralenBlock.anzeigen(this, verbunden());
            Lagebild.von(this);
        }
    }

    @Override
    public void oeffnen(ServerPlayer p) {
        PultMenu.oeffnen(p, this);
    }

    @Override
    public Zustand zustand() {
        return verbunden() ? Zustand.LAEUFT : Zustand.KEIN_STROM;
    }

    /** Alle Pulte an diesem Netz in fester Reihenfolge, dieses immer dabei. */
    List<KommandopultBE> pulte() {
        Werksnetz w = verbunden() ? werk() : null;
        List<KommandopultBE> l = w == null ? List.of()
                : w.geraete().stream().filter(b -> b instanceof KommandopultBE && !b.isRemoved()).map(b -> (KommandopultBE) b).sorted(Comparator.comparing(b -> b.getBlockPos())).toList();
        return l.contains(this) ? l : List.of(this);
    }

    /** Ein Pult weiter vorn hat denselben Posten. Kommt vor, wenn zwei Netze zusammenwachsen. */
    boolean doppelt(AEKey k) {
        for (KommandopultBE p : pulte()) {
            if (p == this) {
                return false;
            }
            if (p.vorrat.finde(k) != null) {
                return true;
            }
        }
        return false;
    }

    /** Ändert den Posten dort, wo er schon steht, sonst kommt er zu diesem Pult. */
    public void vorratSetzen(AEKey k, long soll, boolean einmal) {
        pulte().stream().filter(p -> p.vorrat.finde(k) != null).findFirst().orElse(this).vorrat.setzen(k, soll, einmal);
    }

    /** Kurz für Tests und Fehlersuche: Stand des Postens und das erste, was fehlt. */
    public String stand(AEKey k) {
        Vorrat.Posten p = vorrat.finde(k);
        return p == null ? "nicht da" : p.stand + (p.fehlt.isEmpty() ? "" : " " + p.fehlt.getFirst().what().getId() + " " + p.fehlt.getFirst().amount());
    }

    // ------------------------------------------------------------ Besteller beim ME-Netz

    IActionSource quelle() {
        return quelle;
    }

    @Override
    public IActionSource getActionSource() {
        return quelle;
    }

    @Override
    public appeng.api.networking.IGridNode getGridNode() {
        return knoten().getNode();
    }

    @Override
    public ImmutableSet<ICraftingLink> getRequestedJobs() {
        return vorrat.auftraege();
    }

    /** Nichts annehmen heißt: die Ware geht ins normale ME-Lager, genau dort soll sie hin. */
    @Override
    public long insertCraftedItems(ICraftingLink l, AEKey k, long n, Actionable a) {
        return 0;
    }

    @Override
    public void jobStateChange(ICraftingLink l) {
        setChanged();
    }

    // ------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.put("vorrat", vorrat.speichern(p));
        t.put("chat", liste(meldungImChat));
        t.put("ton", liste(meldungMitTon));
    }

    private static ListTag liste(Set<UUID> s) {
        ListTag l = new ListTag();
        s.forEach(u -> l.add(NbtUtils.createUUID(u)));
        return l;
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        if (t.contains("vorrat")) {
            vorrat.laden(t.getList("vorrat", Tag.TAG_COMPOUND), p);
            meldungImChat.clear();
            meldungMitTon.clear();
            t.getList("chat", Tag.TAG_INT_ARRAY).forEach(u -> meldungImChat.add(NbtUtils.loadUUID(u)));
            t.getList("ton", Tag.TAG_INT_ARRAY).forEach(u -> meldungMitTon.add(NbtUtils.loadUUID(u)));
        }
    }
}
