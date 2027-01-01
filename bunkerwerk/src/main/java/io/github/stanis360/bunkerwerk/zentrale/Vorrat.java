package io.github.stanis360.bunkerwerk.zentrale;

import appeng.api.networking.IGrid;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingCPU;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.networking.crafting.ICraftingSubmitResult;
import appeng.api.networking.crafting.UnsuitableCpus;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.StorageHelper;
import com.google.common.collect.ImmutableSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * „Halte immer N Stück von X“: vergleicht den Bestand im ME-Netz mit dem Soll und bestellt den Rest bei den Crafting-CPUs. Gerechnet wird nebenher, je Pult immer
 * nur eine Bestellung zur selben Zeit.
 */
public final class Vorrat {
    /** Was mit einem Posten los ist. Texte: {@code text.bunkerwerk.vorrat.<name>}. */
    public enum Stand {
        GENUG(0x4FE04A), WARTET(0x8FA3B5), RECHNET(0x6CC4FF), BESTELLT(0x6CC4FF), FEHLT(0xF0B818), KEIN_REZEPT(0xE2382C), KEINE_CPU(0xE2382C), CPU_BESETZT(0xF0B818), CPU_KLEIN(0xE2382C);

        public final int farbe;

        Stand(int farbe) {
            this.farbe = farbe;
        }
    }

    static final class Posten {
        final AEKey was;
        long soll;
        /** Nur auf diesen Stand bringen, danach vergessen. */
        boolean einmal;
        Stand stand = Stand.WARTET;
        List<GenericStack> fehlt = List.of();
        @Nullable
        Future<ICraftingPlan> rechnung;
        @Nullable
        ICraftingLink auftrag;
        long unterwegs;
        long wieder;
        /** Größte Bestellung auf einmal. Schrumpft, wenn die CPU zu klein ist. */
        long los;

        Posten(AEKey was, long soll, boolean einmal) {
            this.was = was;
            this.soll = soll;
            this.einmal = einmal;
            los = 1024L * was.getAmountPerUnit();
        }
    }

    private static final int TAKT = 10;
    private static final int SPAETER = 200;
    private final KommandopultBE pult;
    final List<Posten> posten = new ArrayList<>();
    private int reihum;

    Vorrat(KommandopultBE pult) {
        this.pult = pult;
    }

    @Nullable
    Posten finde(AEKey k) {
        return posten.stream().filter(p -> p.was.equals(k)).findFirst().orElse(null);
    }

    /** Soll 0 löscht den Posten. */
    void setzen(AEKey k, long soll, boolean einmal) {
        Posten p = finde(k);
        if (soll <= 0) {
            if (p != null) {
                aufgeben(p);
                posten.remove(p);
            }
        } else if (p == null) {
            posten.add(new Posten(k, soll, einmal));
        } else if (!einmal || p.einmal) {
            p.soll = einmal ? Math.max(p.soll, soll) : soll;
            p.einmal = einmal;
            p.wieder = 0;
        }
        pult.setChanged();
    }

    private static void aufgeben(Posten p) {
        if (p.rechnung != null) {
            p.rechnung.cancel(true);
            p.rechnung = null;
        }
        if (p.auftrag != null) {
            p.auftrag.cancel();
            p.auftrag = null;
        }
    }

    void abbrechen() {
        posten.forEach(Vorrat::aufgeben);
    }

    /** Was an diesem Netz schon hergestellt wird, auch von Spielern oder anderen Pulten bestellt. */
    static long unterwegs(IGrid g, AEKey k) {
        long n = 0;
        for (ICraftingCPU c : g.getCraftingService().getCpus()) {
            var s = c.getJobStatus();
            if (s != null && s.crafting() != null && s.crafting().what().equals(k)) {
                n += s.crafting().amount();
            }
        }
        return Math.max(n, g.getCraftingService().getRequestedAmount(k));
    }

    void arbeiten() {
        long jetzt = pult.getLevel().getGameTime();
        for (Posten p : posten) {
            if (p.auftrag != null && (p.auftrag.isDone() || p.auftrag.isCanceled())) {
                p.wieder = jetzt + (p.auftrag.isCanceled() ? SPAETER : 5);
                p.stand = Stand.WARTET;
                p.auftrag = null;
                pult.setChanged();
            }
        }
        if (!pult.verbunden()) {
            return;
        }
        for (Posten p : posten) {
            if (p.rechnung != null) {
                if (p.rechnung.isDone()) {
                    bestellen(p, jetzt);
                }
                return;
            }
        }
        if ((jetzt + pult.getBlockPos().hashCode()) % TAKT != 0 || posten.isEmpty()) {
            return;
        }
        IGrid g = pult.netz();
        List<Posten> fertig = new ArrayList<>();
        for (int i = 0; i < posten.size(); i++) {
            Posten p = posten.get((reihum + i) % posten.size());
            long da = g.getStorageService().getCachedInventory().get(p.was);
            if (da >= p.soll) {
                p.stand = Stand.GENUG;
                p.fehlt = List.of();
                p.wieder = 0;
                if (p.einmal && p.auftrag == null) {
                    fertig.add(p);
                }
                continue;
            }
            if (p.auftrag != null) {
                p.stand = Stand.BESTELLT;
                continue;
            }
            if (jetzt < p.wieder) {
                continue;
            }
            if (pult.doppelt(p.was)) {
                // Ein anderes Pult am selben Netz kümmert sich schon
                p.stand = Stand.WARTET;
                p.wieder = jetzt + SPAETER;
                continue;
            }
            if (rechnen(g, p, p.soll - da - unterwegs(g, p.was), jetzt)) {
                reihum = (reihum + i + 1) % posten.size();
                break;
            }
        }
        if (posten.removeAll(fertig)) {
            pult.setChanged();
        }
    }

    /** @return ob eine Rechnung läuft */
    private boolean rechnen(IGrid g, Posten p, long noch, long jetzt) {
        ICraftingService c = g.getCraftingService();
        if (noch <= 0) {
            p.stand = Stand.BESTELLT;
            p.wieder = jetzt + 40;
        } else if (!c.isCraftable(p.was)) {
            p.stand = Stand.KEIN_REZEPT;
            p.wieder = jetzt + 100;
        } else if (c.getCpus().isEmpty()) {
            p.stand = Stand.KEINE_CPU;
            p.wieder = jetzt + 40;
        } else if (c.getCpus().stream().allMatch(ICraftingCPU::isBusy)) {
            p.stand = Stand.CPU_BESETZT;
            p.wieder = jetzt + 40;
        } else {
            // Nicht für jedes einzelne Stück eine Bestellung: mindestens ein Achtel des Solls auf einmal
            long n = Math.min(p.los, p.einmal ? noch : Math.max(noch, (p.soll + 7) / 8));
            p.unterwegs = n;
            p.stand = Stand.RECHNET;
            p.rechnung = c.beginCraftingCalculation(pult.getLevel(), pult, p.was, n, CalculationStrategy.CRAFT_LESS);
            return true;
        }
        return false;
    }

    private void bestellen(Posten p, long jetzt) {
        ICraftingPlan plan;
        try {
            plan = p.rechnung.get();
        } catch (InterruptedException | java.util.concurrent.ExecutionException | java.util.concurrent.CancellationException e) {
            plan = null;
        }
        p.rechnung = null;
        p.wieder = jetzt + SPAETER;
        if (plan == null) {
            p.stand = Stand.WARTET;
            return;
        }
        if (plan.simulation()) {
            p.stand = Stand.FEHLT;
            List<GenericStack> l = new ArrayList<>();
            plan.missingItems().forEach(e -> l.add(new GenericStack(e.getKey(), e.getLongValue())));
            l.sort(java.util.Comparator.comparingLong(s -> -s.amount() / s.what().getAmountPerUnit()));
            p.fehlt = List.copyOf(l.subList(0, Math.min(6, l.size())));
            return;
        }
        p.fehlt = List.of();
        ICraftingSubmitResult r = pult.netz().getCraftingService().submitJob(plan, pult, null, false, pult.quelle());
        if (r.successful()) {
            p.auftrag = r.link();
            p.unterwegs = plan.finalOutput().amount();
            p.stand = Stand.BESTELLT;
            pult.setChanged();
            return;
        }
        boolean klein = r.errorDetail() instanceof UnsuitableCpus u && u.tooSmall() > 0 && u.busy() == 0;
        if (klein && plan.finalOutput().amount() > p.was.getAmountPerUnit()) {
            p.los = Math.max(p.was.getAmountPerUnit(), plan.finalOutput().amount() / 2);
            p.stand = Stand.WARTET;
            p.wieder = jetzt + 5;
        } else {
            p.stand = klein ? Stand.CPU_KLEIN : switch (r.errorCode()) {
                case NO_CPU_FOUND, CPU_OFFLINE -> Stand.KEINE_CPU;
                case NO_SUITABLE_CPU_FOUND, CPU_BUSY -> Stand.CPU_BESETZT;
                default -> Stand.WARTET;
            };
            p.wieder = jetzt + 40;
        }
    }

    ImmutableSet<ICraftingLink> auftraege() {
        return posten.stream().map(p -> p.auftrag).filter(java.util.Objects::nonNull).collect(ImmutableSet.toImmutableSet());
    }

    ListTag speichern(HolderLookup.Provider r) {
        ListTag l = new ListTag();
        for (Posten p : posten) {
            CompoundTag t = new CompoundTag();
            t.put("was", p.was.toTagGeneric(r));
            t.putLong("soll", p.soll);
            t.putBoolean("einmal", p.einmal);
            t.putLong("los", p.los);
            if (p.auftrag != null) {
                CompoundTag a = new CompoundTag();
                p.auftrag.writeToNBT(a);
                t.put("auftrag", a);
                t.putLong("unterwegs", p.unterwegs);
            }
            l.add(t);
        }
        return l;
    }

    void laden(ListTag l, HolderLookup.Provider r) {
        posten.clear();
        for (Tag e : l) {
            CompoundTag t = (CompoundTag) e;
            AEKey k = AEKey.fromTagGeneric(r, t.getCompound("was"));
            if (k == null) {
                continue; // Die Mod dazu gibt es nicht mehr
            }
            Posten p = new Posten(k, t.getLong("soll"), t.getBoolean("einmal"));
            p.los = Math.max(1, t.getLong("los"));
            if (t.contains("auftrag")) {
                p.auftrag = StorageHelper.loadCraftingLink(t.getCompound("auftrag"), pult);
                p.unterwegs = t.getLong("unterwegs");
                p.stand = Stand.BESTELLT;
            }
            posten.add(p);
        }
    }

    ListTag zeigen(HolderLookup.Provider r) {
        ListTag l = new ListTag();
        for (Posten p : posten) {
            CompoundTag t = new CompoundTag();
            t.put("was", p.was.toTagGeneric(r));
            t.putLong("soll", p.soll);
            t.putBoolean("einmal", p.einmal);
            t.putInt("stand", p.stand.ordinal());
            t.putLong("da", pult.verbunden() ? pult.netz().getStorageService().getCachedInventory().get(p.was) : 0);
            t.putLong("unterwegs", p.auftrag != null || p.rechnung != null ? p.unterwegs : 0);
            ListTag f = new ListTag();
            p.fehlt.forEach(s -> f.add(GenericStack.writeTag(r, s)));
            t.put("fehlt", f);
            l.add(t);
        }
        return l;
    }
}
