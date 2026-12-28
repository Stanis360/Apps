package io.github.stanis360.bunkerwerk.welt;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.stacks.AEItemKey;
import appeng.api.util.AEColor;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import io.github.stanis360.bunkerwerk.me.Zustand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Nimmt Ware an, bis alles da ist, und geht dann auf: Grundlage von Hallentür und großem Tor. Der Stand selbst steht im {@link Fortschritt}. */
public abstract class AnnahmeBE extends WerksBE {
    /** Eine verlangte Ware. */
    public record Posten(String item, long da, long soll) {
        public Item ding() {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(item));
        }

        public long fehlt() {
            return Math.max(0, soll - da);
        }
    }

    /** Spielzeit, zu der die Bewegung begann. -1: noch zu. */
    public long offenSeit = -1;
    /** Letzter abgeglichener Stand, für den Zeichner. */
    public List<Posten> posten = List.of();
    /** Warum sie gerade nichts annimmt, sonst null. */
    @Nullable
    public Component sperre;
    private boolean vonSelbst = true;
    private int takt;
    /** Seit dem Laden schon nachgesehen, ob der Durchgang frei ist. */
    private boolean durchgangGeprueft;
    private long zuletztBekommen = -100;

    protected AnnahmeBE(BlockEntityType<?> typ, BlockPos pos, BlockState state) {
        super(typ, pos, state);
    }

    // ------------------------------------------------------------ Was Tür und Tor unterscheidet

    abstract List<Posten> liste();

    @Nullable
    abstract Component sperreJetzt();

    abstract void verbuchen(String item, long n);

    /** Ob laut Fortschritt offen sein soll. */
    abstract boolean sollOffen();

    /** Alles da: öffnen. */
    abstract void vollstaendig();

    /** Ein Tick der Bewegung, {@code t} zählt ab 0. */
    abstract void bewegung(long t);

    /** So viele Ticks dauert die Bewegung. */
    abstract int laenge();

    protected final Fortschritt stand() {
        return Fortschritt.von(level.getServer());
    }

    protected final AnnahmeBlock block() {
        return (AnnahmeBlock) getBlockState().getBlock();
    }

    protected final Direction vorn() {
        return getBlockState().getValue(AnnahmeBlock.SEITE);
    }

    public final boolean offen() {
        return offenSeit >= 0;
    }

    // ------------------------------------------------------------ Ablauf

    @Override
    public void arbeiten() {
        if (offen()) {
            long t = level.getGameTime() - offenSeit;
            bewegung(t);
            if (t > laenge() && !durchgangGeprueft) {
                // War der Chunk während der Bewegung nicht geladen, bliebe die Öffnung sonst für immer zu
                durchgangGeprueft = true;
                block().durchgangFrei(level, worldPosition, vorn());
            }
            if (++takt % 20 == 0) {
                anschliessen();
            }
            return;
        }
        if (sollOffen()) {
            offenSeit = level.getGameTime();
            posten = List.of();
            sperre = null;
            geaendert();
            return;
        }
        if (takt++ % 10 != 0) {
            return;
        }
        if (takt % 20 == 1) {
            anschliessen();
        }
        if (vonSelbst && eingeschaltet() && sperreJetzt() == null && verbunden()) {
            for (Posten w : liste()) {
                if (w.fehlt() > 0 && w.ding() != Items.AIR) {
                    long n = ausNetz(AEItemKey.of(w.ding()), w.fehlt(), false);
                    if (n > 0) {
                        bekommen(w.item(), n);
                    }
                }
            }
        }
        List<Posten> neu = liste();
        Component s = sperreJetzt();
        if (!neu.equals(posten) || !java.util.Objects.equals(s, sperre)) {
            posten = neu;
            sperre = s;
            geaendert();
        }
        if (s == null && !neu.isEmpty() && neu.stream().allMatch(w -> w.fehlt() == 0)) {
            vollstaendig();
        }
    }

    private void bekommen(String item, long n) {
        verbuchen(item, n);
        if (level.getGameTime() - zuletztBekommen > 4) {
            level.playSound(null, worldPosition.relative(vorn()), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8f, 0.7f);
        }
        zuletztBekommen = level.getGameTime();
    }

    /** Sagt, wie viele von diesem Stapel hineingehen, und nimmt sie. Der Stapel bleibt unverändert. */
    long annehmen(ItemStack s, boolean nurProbe) {
        if (s.isEmpty() || offen() || sollOffen() || sperreJetzt() != null) {
            return 0;
        }
        for (Posten w : liste()) {
            if (s.is(w.ding()) && w.fehlt() > 0) {
                long n = Math.min(w.fehlt(), s.getCount());
                if (!nurProbe) {
                    bekommen(w.item(), n);
                }
                return n;
            }
        }
        return 0;
    }

    /** Auf dem Client: ob ein Rechtsklick mit dieser Ware etwas bewirkt. */
    boolean kennt(ItemStack s) {
        return posten.stream().anyMatch(w -> w.fehlt() > 0 && s.is(w.ding()));
    }

    boolean ausDerHand(ServerPlayer p, ItemStack s) {
        boolean gemeint = liste().stream().anyMatch(w -> w.fehlt() > 0 && s.is(w.ding()));
        if (!gemeint || offen()) {
            return false;
        }
        Component zu = sperreJetzt();
        if (zu != null) {
            p.displayClientMessage(zu, true);
            return true;
        }
        s.shrink((int) annehmen(s, false));
        return true;
    }

    /** Nimmt alles Passende aus dem Inventar des Spielers. */
    private void ausDemInventar(ServerPlayer p) {
        for (int i = 0; i < 36; i++) {
            ItemStack s = p.getInventory().getItem(i);
            long n = annehmen(s, false);
            if (n > 0) {
                s.shrink((int) n);
            }
        }
        p.getInventory().setChanged();
    }

    /** Für Trichter und Leitungen: je Ware ein Fach, das nie etwas herausgibt. */
    final IItemHandler annahme = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int i) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int i, ItemStack s, boolean nurProbe) {
            long n = annehmen(s, nurProbe);
            return n == 0 ? s : s.copyWithCount((int) (s.getCount() - n));
        }

        @Override
        public ItemStack extractItem(int i, int n, boolean nurProbe) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int i) {
            return Item.ABSOLUTE_MAX_STACK_SIZE;
        }

        @Override
        public boolean isItemValid(int i, ItemStack s) {
            return annehmen(s, true) > 0;
        }
    };

    // ------------------------------------------------------------ ME-Kabel an jedem Block von Tür und Rahmen

    private boolean eigen(BlockPos p) {
        if (!level.isLoaded(p)) {
            return false;
        }
        BlockState s = level.getBlockState(p);
        return s.is(getBlockState().getBlock()) && block().kern(s, p).equals(worldPosition);
    }

    /** Der Knoten, wie ihn ein Kabel an diesem Teil sieht. Nach innen nichts, sonst verbände sich die Tür mit sich selbst. */
    @Nullable
    IGridNode vonAussen(BlockPos teil, @Nullable Direction seite) {
        BlockPos nachbar = seite == null ? teil : teil.relative(seite);
        if (seite == null || eigen(nachbar)) {
            return null;
        }
        // In der Ecke der offenen Tür berührt ein Kabel zwei Teile. AE2 stürzt ab, wenn es denselben Knoten zweimal findet.
        for (Direction d : Direction.values()) {
            if (d == seite.getOpposite()) {
                break;
            }
            if (eigen(nachbar.relative(d))) {
                return null;
            }
        }
        return knoten().getNode();
    }

    /** Kabel, die schon vor der Tür da waren oder später geladen wurden. */
    private void anschliessen() {
        IGridNode wir = knoten().getNode();
        if (wir == null) {
            return;
        }
        AnnahmeBlock b = block();
        for (int x = 0; x < b.breite(); x++) {
            for (int y = 0; y < b.hoehe(); y++) {
                BlockPos p = AnnahmeBlock.stelle(worldPosition, vorn(), x - b.kernX, y - b.kernY);
                if (!level.isLoaded(p) || !eigen(p)) {
                    continue;
                }
                for (Direction d : Direction.values()) {
                    BlockPos nachbar = p.relative(d);
                    if (!level.isLoaded(nachbar) || vonAussen(p, d) == null) {
                        continue;
                    }
                    IGridNode n = GridHelper.getExposedNode(level, nachbar, d.getOpposite());
                    if (n != null && n != wir && passt(wir, n) && wir.getConnections().stream().noneMatch(v -> v.getOtherSide(wir) == n)) {
                        // Mit Richtung, sonst hält das Kabel die Verbindung nicht für seine und stürzt bei der nächsten Änderung ab
                        appeng.me.GridConnection.create(wir, n, d);
                    }
                }
            }
        }
    }

    private static boolean passt(IGridNode a, IGridNode b) {
        return a.getGridColor() == AEColor.TRANSPARENT || b.getGridColor() == AEColor.TRANSPARENT || a.getGridColor() == b.getGridColor();
    }

    // ------------------------------------------------------------ Auskunft und Menü

    @Override
    public Zustand zustand() {
        return !offen() && level.getGameTime() - zuletztBekommen < 40 ? Zustand.LAEUFT : Zustand.BEREIT;
    }

    @Override
    public double fortschritt() {
        if (offen()) {
            return 1;
        }
        List<Posten> l = liste();
        return l.isEmpty() ? 0 : l.stream().mapToDouble(w -> Math.min(1, w.da() / (double) w.soll())).average().orElse(0);
    }

    @Override
    public Component meldung() {
        Component s = offen() ? null : sperreJetzt();
        return offen() ? Component.translatable("text.bunkerwerk.tuer.offen") : s != null ? s : Component.translatable("text.bunkerwerk.tuer.wartet");
    }

    @Override
    public void menueDaten(CompoundTag t) {
        super.menueDaten(t);
        ListTag w = new ListTag();
        for (Posten p : offen() ? List.<Posten>of() : liste()) {
            CompoundTag c = new CompoundTag();
            c.putString("item", p.item());
            c.putLong("da", Math.min(p.da(), p.soll()));
            c.putLong("soll", p.soll());
            w.add(c);
        }
        t.put("waren", w);
        ListTag k = new ListTag();
        if (!offen()) {
            k.add(knopf("abgeben", Component.translatable("text.bunkerwerk.tuer.abgeben"), false));
            k.add(knopf("vonselbst", Component.translatable("text.bunkerwerk.tuer.vonselbst"), vonSelbst));
        }
        t.put("knoepfe", k);
    }

    private CompoundTag knopf(String was, Component text, boolean an) {
        CompoundTag c = new CompoundTag();
        c.putString("was", was);
        c.putString("text", Component.Serializer.toJson(text, level.registryAccess()));
        c.putBoolean("an", an);
        return c;
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        switch (was) {
            case "abgeben" -> {
                Component s = sperreJetzt();
                if (s != null) {
                    p.displayClientMessage(s, true);
                } else {
                    ausDemInventar(p);
                }
            }
            case "vonselbst" -> {
                vonSelbst = !vonSelbst;
                setChanged();
            }
            default -> super.aktion(p, was, t);
        }
    }

    // ------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putLong("offenseit", offenSeit);
        t.putBoolean("handbetrieb", !vonSelbst);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        offenSeit = t.contains("offenseit") ? t.getLong("offenseit") : -1;
        vonSelbst = !t.getBoolean("handbetrieb");
        List<Posten> l = new ArrayList<>();
        for (Tag e : t.getList("posten", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) e;
            l.add(new Posten(c.getString("item"), c.getLong("da"), c.getLong("soll")));
        }
        posten = l;
        sperre = t.contains("sperre") ? Component.Serializer.fromJson(t.getString("sperre"), p) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        t.putLong("offenseit", offenSeit);
        ListTag l = new ListTag();
        for (Posten w : posten) {
            CompoundTag c = new CompoundTag();
            c.putString("item", w.item());
            c.putLong("da", w.da());
            c.putLong("soll", w.soll());
            l.add(c);
        }
        t.put("posten", l);
        if (sperre != null) {
            t.putString("sperre", Component.Serializer.toJson(sperre, p));
        }
        return t;
    }
}
