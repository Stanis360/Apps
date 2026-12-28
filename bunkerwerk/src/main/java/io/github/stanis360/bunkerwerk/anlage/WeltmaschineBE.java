package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.stacks.KeyCounter;
import io.github.stanis360.bunkerwerk.Bunkerwerk;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.maschine.Strom;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.ForwardingItemHandler;

/** Die Weltmaschine, das Ende des Spiels. Was als Vorlage in der oberen Reihe liegt, stellt sie nur aus Strom her, auf Knopfdruck oder als Bestellung aus dem ME-Netz. */
public final class WeltmaschineBE extends AnlagenBE implements ICraftingProvider {
    private static final int VORLAGEN = 9;

    /** Ein Auftrag über mehrere gleiche Stücke. {@code bezahlt} gilt für das nächste davon. */
    private record Auftrag(ItemStack was, int anzahl) {}

    public final Lager faecher = new Lager(2 * VORLAGEN, () -> 64 * faktor(), this::darf, this::umgestellt);
    public final Strom strom = new Strom(() -> 4 * zug(), this::setChanged);
    private final Deque<Auftrag> auftraege = new ArrayDeque<>();
    private final List<WeltMuster> muster = new ArrayList<>();
    private long bezahlt;
    private boolean musterNeu = true;
    private boolean gefeiert;
    private ItemStack rest = ItemStack.EMPTY;

    /** Leitungen holen nur aus der unteren Reihe. */
    private final IItemHandler anschluss = new ForwardingItemHandler(faecher) {
        @Override
        public ItemStack insertItem(int i, ItemStack s, boolean nurProbe) {
            return s;
        }

        @Override
        public boolean isItemValid(int i, ItemStack s) {
            return false;
        }

        @Override
        public ItemStack extractItem(int i, int n, boolean nurProbe) {
            return i < VORLAGEN ? ItemStack.EMPTY : super.extractItem(i, n, nurProbe);
        }
    };

    public WeltmaschineBE(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected void knotenEinrichten(IManagedGridNode k) {
        k.addService(ICraftingProvider.class, this);
    }

    private boolean darf(int i, ItemStack s) {
        if (i >= VORLAGEN || !Preise.erlaubt(s)) {
            return false;
        }
        for (int j = 0; j < VORLAGEN; j++) {
            if (j != i && ItemStack.isSameItemSameComponents(faecher.getStackInSlot(j), s)) {
                return false;
            }
        }
        return true;
    }

    private void umgestellt() {
        musterNeu = true;
        setChanged();
    }

    /** So viel FE verträgt sie je Tick. */
    private long zug() {
        return 1_000_000L * faktor();
    }

    @Override
    protected Strom strom() {
        return strom;
    }

    @Override
    protected Lager lager() {
        return faecher;
    }

    @Override
    public IItemHandler items() {
        return anschluss;
    }

    @Override
    protected void netzGeaendert() {
        musterNeu = true;
    }

    @Override
    protected Zustand schritt() {
        fluss = 0;
        if (musterNeu && knoten().isReady()) {
            musterNeu = false;
            muster.clear();
            for (int i = 0; i < VORLAGEN; i++) {
                if (!faecher.getStackInSlot(i).isEmpty()) {
                    muster.add(WeltMuster.von(faecher.getStackInSlot(i), level));
                }
            }
            ICraftingProvider.requestUpdate(knoten());
        }
        if (verbunden() && level.getGameTime() % 10 == 0) {
            for (int i = VORLAGEN; i < 2 * VORLAGEN; i++) {
                if (!faecher.getStackInSlot(i).isEmpty()) {
                    faecher.setStackInSlot(i, insNetz(faecher.getStackInSlot(i)));
                }
            }
        }
        rest = ablegen(rest);
        if (!rest.isEmpty()) {
            return Zustand.VOLL;
        }
        Auftrag a = auftraege.peekFirst();
        if (a == null) {
            return Zustand.BEREIT;
        }
        long preis = Preise.von(level, a.was);
        long offen = saettigend(preis, a.anzahl) - bezahlt;
        if (!stromDa(Math.min(offen, zug())) && strom.menge() == 0) {
            return Zustand.KEIN_STROM;
        }
        long zahlt = strom.nehmen(Math.min(offen, zug()), false);
        fluss = -zahlt;
        bezahlt += zahlt;
        int fertig = (int) Math.min(a.anzahl, bezahlt / preis);
        if (fertig > 0) {
            bezahlt -= fertig * preis;
            auftraege.pollFirst();
            if (fertig < a.anzahl) {
                auftraege.addFirst(new Auftrag(a.was, a.anzahl - fertig));
            } else {
                bezahlt = 0;
            }
            rest = ablegen(a.was.copyWithCount(fertig));
            if (!gefeiert) {
                gefeiert = true;
                feiern();
            }
        }
        setChanged();
        return Zustand.LAEUFT;
    }

    private static long saettigend(long preis, int n) {
        return preis > Long.MAX_VALUE / 2 / Math.max(1, n) ? Long.MAX_VALUE / 2 : preis * n;
    }

    private ItemStack ablegen(ItemStack s) {
        s = insNetz(s);
        for (int runde = 0; runde < 2; runde++) {
            for (int i = VORLAGEN; i < 2 * VORLAGEN && !s.isEmpty(); i++) {
                if (faecher.getStackInSlot(i).isEmpty() == (runde == 1)) {
                    s = faecher.hinein(i, s, false);
                }
            }
        }
        return s;
    }

    /** Das erste Stück aus der Weltmaschine ist das Ende der Geschichte. */
    private void feiern() {
        ServerLevel l = (ServerLevel) level;
        AdvancementHolder f = l.getServer().getAdvancements().get(Bunkerwerk.id("weltmaschine"));
        for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(worldPosition.getCenter()) > 128 * 128) {
                continue;
            }
            if (f != null) {
                p.getAdvancements().getOrStartProgress(f).getRemainingCriteria().forEach(k -> p.getAdvancements().award(f, k));
            }
            p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("text.bunkerwerk.weltmaschine.ende2")));
            p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("text.bunkerwerk.weltmaschine.ende1").withStyle(ChatFormatting.GOLD)));
        }
        l.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 3, 1);
        l.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 3, 0.7f);
        var m = worldPosition.getCenter();
        l.sendParticles(ParticleTypes.END_ROD, m.x, m.y, m.z, 300, 1.5, 1.5, 1.5, 0.25);
        l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, m.x, m.y + 1, m.z, 200, 1.5, 1.5, 1.5, 0.6);
    }

    /** Stellt so viele Stücke der Vorlage {@code fach} her. */
    public boolean bestellen(int fach, int n) {
        return fach >= 0 && fach < VORLAGEN && bestellen(faecher.getStackInSlot(fach), n);
    }

    private boolean bestellen(ItemStack was, int n) {
        if (was.isEmpty() || !Preise.erlaubt(was)) {
            return false;
        }
        Auftrag l = auftraege.peekLast();
        if (l != null && ItemStack.isSameItemSameComponents(l.was, was)) {
            auftraege.pollLast();
            n += l.anzahl;
        }
        auftraege.addLast(new Auftrag(was.copyWithCount(1), n));
        setChanged();
        return true;
    }

    // ------------------------------------------------------------ Bestellungen aus dem ME-Netz

    @Override
    public List<IPatternDetails> getAvailablePatterns() {
        return List.copyOf(muster);
    }

    @Override
    public boolean pushPattern(IPatternDetails d, KeyCounter[] zutaten) {
        return !isBusy() && d instanceof WeltMuster m && muster.contains(m) && bestellen(m.was().toStack(), 1);
    }

    @Override
    public boolean isBusy() {
        return !eingeschaltet() || !rest.isEmpty() || auftraege.stream().mapToInt(Auftrag::anzahl).sum() >= 64 * faktor();
    }

    // ------------------------------------------------------------ Auskunft

    @Override
    public double fortschritt() {
        Auftrag a = auftraege.peekFirst();
        return a == null ? 0 : Math.min(1, (double) bezahlt / Preise.von(level, a.was));
    }

    @Override
    public Component meldung() {
        Auftrag a = auftraege.peekFirst();
        return a == null ? Component.translatable("text.bunkerwerk.weltmaschine.vorlage") : Component.literal(a.anzahl + "× ").append(a.was.getHoverName());
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.strom(strom);
        Auftrag x = auftraege.peekFirst();
        if (x != null) {
            long preis = Preise.von(level, x.was);
            a.balken(Component.translatable("text.bunkerwerk.weltmaschine.baut", x.anzahl, x.was.getHoverName()), Math.min(bezahlt, preis), preis, 0xD89BFF).knopf("abbrechen",
                    Component.translatable("text.bunkerwerk.weltmaschine.abbrechen"), false);
        } else {
            a.zeile("weltmaschine.vorlage");
        }
        for (int i = 0; i < VORLAGEN; i++) {
            ItemStack s = faecher.getStackInSlot(i);
            if (!s.isEmpty()) {
                a.knopf("baue" + i, Component.literal(" " + (i + 1) + " "), x != null && ItemStack.isSameItemSameComponents(x.was, s),
                        Component.translatable("text.bunkerwerk.weltmaschine.preis", s.getHoverName(), s.getMaxStackSize(), Zahl.kurz(Preise.von(level, s))));
            }
        }
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        if (was.startsWith("baue") && was.length() == 5) {
            int i = was.charAt(4) - '0';
            if (i >= 0 && i < VORLAGEN && auftraege.size() < 32) {
                bestellen(i, t.getInt("anzahl") > 0 ? Math.min(t.getInt("anzahl"), 4096) : faecher.getStackInSlot(i).getMaxStackSize());
            }
        } else if (was.equals("abbrechen")) {
            auftraege.pollFirst();
            strom.laden(bezahlt, false);
            bezahlt = 0;
            setChanged();
        } else {
            super.aktion(p, was, t);
        }
    }

    // ------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putLong("bezahlt", bezahlt);
        t.putBoolean("gefeiert", gefeiert);
        ListTag l = new ListTag();
        for (Auftrag a : auftraege) {
            CompoundTag e = new CompoundTag();
            e.put("was", a.was.save(p));
            e.putInt("anzahl", a.anzahl);
            l.add(e);
        }
        t.put("auftraege", l);
        if (!rest.isEmpty()) {
            t.put("rest", rest.copyWithCount(1).save(p));
            t.putInt("restZahl", rest.getCount());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        if (t.getBoolean("kurz")) {
            return;
        }
        bezahlt = t.getLong("bezahlt");
        gefeiert = t.getBoolean("gefeiert");
        auftraege.clear();
        for (Tag e : t.getList("auftraege", Tag.TAG_COMPOUND)) {
            ItemStack s = ItemStack.parseOptional(p, ((CompoundTag) e).getCompound("was"));
            if (!s.isEmpty()) {
                auftraege.add(new Auftrag(s, ((CompoundTag) e).getInt("anzahl")));
            }
        }
        rest = ItemStack.parseOptional(p, t.getCompound("rest")).copyWithCount(t.getInt("restZahl"));
        musterNeu = true;
    }
}
