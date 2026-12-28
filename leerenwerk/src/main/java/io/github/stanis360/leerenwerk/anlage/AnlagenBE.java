package io.github.stanis360.leerenwerk.anlage;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.util.AECableType;
import io.github.stanis360.leerenwerk.Register;
import io.github.stanis360.leerenwerk.Stufe;
import io.github.stanis360.leerenwerk.item.AusbauItem;
import io.github.stanis360.leerenwerk.leitwarte.Meldend;
import io.github.stanis360.leerenwerk.leitwarte.Verzeichnis;
import io.github.stanis360.leerenwerk.leitwarte.Zaehlwerk;
import io.github.stanis360.leerenwerk.maschine.Lager;
import io.github.stanis360.leerenwerk.maschine.MaschinenBlock;
import io.github.stanis360.leerenwerk.maschine.Seite;
import io.github.stanis360.leerenwerk.maschine.Strom;
import io.github.stanis360.leerenwerk.maschine.Tanks;
import io.github.stanis360.leerenwerk.maschine.Transport;
import io.github.stanis360.leerenwerk.me.MeKnoten;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Gemeinsames aller Anlagen: Fächer, Tanks, Strom, Seiten, ME-Netz und das Bild für den Client. */
public abstract class AnlagenBE extends BlockEntity implements MenuProvider, IInWorldGridNodeHost, AusbauItem.Ausbaubar, Meldend {
    /** Wie viele Fächer und Tanks die Anlage hat und wohin ihr Strom fließt. */
    protected record Mass(int rein, int raus, int module, int tankRein, int tankRaus, boolean nimmtStrom, boolean gibtStrom) {
        /** Anlagen in anderen Paketen brauchen ihn auch. */
        public Mass {}
    }

    protected final Mass mass;
    public final Lager rein;
    public final Lager raus;
    public final Lager module;
    public final Tanks tankRein;
    public final Tanks tankRaus;
    public final Strom strom;
    public final MeKnoten me;
    protected final Seite[] seiten = new Seite[6];
    protected boolean insNetz = true;
    /** Warum die Anlage steht oder dass sie läuft, zugleich der Schlüssel des Textes im Menü. */
    protected String lage = "wartet";
    protected final List<ItemStack> fertig = new ArrayList<>();
    /** Was fertig ist, gehört zu einem Auftrag des Netzes und soll auch dorthin. */
    protected boolean fuersNetz;
    protected final Zaehlwerk zaehlwerk = new Zaehlwerk();
    private int wartezeit;
    private int aus = 20;
    private int signal;
    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IEnergyStorage, Direction>[] stromNachbarn = new BlockCapabilityCache[6];
    private CompoundTag gezeigt = new CompoundTag();

    /** Nur im Client: Stand der Bewegung zwischen zwei Bildern. */
    public float winkel;
    public float schwung;
    public float weg;
    public float zuletzt;
    public int platz = -1;

    protected AnlagenBE(String id, BlockPos pos, BlockState state, Mass m) {
        super(Anlagen.BE.get(id).get(), pos, state);
        mass = m;
        java.util.Arrays.fill(seiten, Seite.PASSIV);
        rein = new Lager(m.rein(), this::fachRein, (i, s) -> nimmt(i, s), this::inhaltNeu);
        raus = new Lager(m.raus(), this::fachRaus, (i, s) -> true, this::inhaltNeu);
        module = new Lager(m.module(), () -> 1, (i, s) -> modulPasst(s), this::inhaltNeu);
        tankRein = new Tanks(m.tankRein(), this::tankPlatz, this::nimmt, this::merken);
        tankRaus = new Tanks(m.tankRaus(), this::tankPlatz, f -> true, this::merken);
        strom = new Strom(() -> (int) Math.min(2_000_000_000L, stromPlatz()), m.nimmtStrom(), m.gibtStrom(), this::merken);
        me = new MeKnoten(this, this instanceof ICraftingProvider p ? p : null);
    }

    // ------------------------------------------------------------ Was die einzelne Anlage festlegt

    /** Ein Tick Arbeit. Wahr heißt, sie läuft und leuchtet. */
    protected abstract boolean arbeiten();

    protected boolean nimmt(int fach, ItemStack s) {
        return false;
    }

    protected boolean nimmt(Fluid f) {
        return false;
    }

    protected int fachRein() {
        return Stufe.fach(stufe());
    }

    protected int fachRaus() {
        return Stufe.fach(stufe());
    }

    protected int tankPlatz() {
        return Stufe.tank(stufe());
    }

    protected long stromPlatz() {
        return 0;
    }

    protected boolean modulPasst(ItemStack s) {
        return s.is(Register.item("modul_tempo")) || s.is(Register.item("modul_spar")) || s.is(Register.item("modul_stern"));
    }

    /** Kraftwerke geben von selbst an alle Seiten ab, ein Akku nur an die eingestellten. */
    protected boolean gibtUeberall() {
        return mass.gibtStrom();
    }

    protected IEnergyStorage speicher() {
        return strom;
    }

    protected Tanks ausgangstank() {
        return tankRaus;
    }

    /** Zusätzliches fürs Menü. */
    protected void zustand(CompoundTag t, HolderLookup.Provider p) {}

    /** Was der Client auch ohne offenes Menü sehen soll. */
    protected void bild(CompoundTag t) {}

    protected void bildLesen(CompoundTag t) {}

    public void aktion(ServerPlayer p, String was, String text, int wert) {}

    /** Rechtsklick mit leerer Hand beim Schleichen. Wahr heißt, das Menü bleibt zu. */
    public boolean schleichklick(Player p) {
        return false;
    }

    /** Was ein Rechtsklick mit dem Gegenstand in der Hand gleich einlegt. */
    protected boolean ausDerHand(ItemStack s) {
        return mass.rein() > 0 && nimmt(0, s);
    }

    /** Signal für Komparatoren. */
    protected int signal() {
        return getBlockState().getValue(MaschinenBlock.AKTIV) ? 15 : 0;
    }

    /** Fächer für das Menü anlegen. */
    public abstract void faecher(AnlagenMenu m);

    // ------------------------------------------------------------ Ablauf

    @Override
    public int stufe() {
        return getBlockState().getValue(MaschinenBlock.STUFE);
    }

    protected void merken() {
        if (level != null) {
            level.blockEntityChanged(worldPosition);
        }
    }

    protected void inhaltNeu() {
        merken();
    }

    /** Schlüssel des Textes unter leerenwerk.anlage.lage. */
    public String lage() {
        return lage;
    }

    public int modul(String id) {
        int n = 0;
        Item item = Register.item(id);
        for (ItemStack s : module.alles()) {
            n += s.is(item) ? 1 : 0;
        }
        return n;
    }

    protected double tempo() {
        return 1 + 0.5 * modul("modul_tempo") + 2 * modul("modul_stern");
    }

    protected double verbrauch() {
        return Stufe.verbrauch(stufe()) * Math.pow(1.3, modul("modul_tempo")) * Math.pow(0.75, modul("modul_spar")) * Math.pow(1.4, modul("modul_ertrag"));
    }

    final void tick() {
        long zeit = level.getGameTime() + (worldPosition.hashCode() & 1023);
        me.tick();
        if (!fertig.isEmpty()) {
            liefern();
        }
        boolean an = arbeiten();
        aus = an ? 0 : Math.min(aus + 1, 20);
        boolean leuchtet = aus < 20;
        if (getBlockState().getValue(MaschinenBlock.AKTIV) != leuchtet) {
            level.setBlock(worldPosition, getBlockState().setValue(MaschinenBlock.AKTIV, leuchtet), 2);
        }
        if (mass.gibtStrom() || this instanceof AkkuBE) {
            stromVerteilen((int) (zeit % 6));
        }
        if (zeit % 8 == 0) {
            nachbarn();
            int neu = signal();
            if (neu != signal) {
                signal = neu;
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
        if (zeit % 5 == 0) {
            CompoundTag jetzt = new CompoundTag();
            bild(jetzt);
            if (!jetzt.equals(gezeigt)) {
                gezeigt = jetzt;
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }
    }

    protected static int wuerfeln(double wert, RandomSource zufall) {
        int ganz = (int) Math.floor(wert + 1e-9);
        return ganz + (zufall.nextDouble() < wert - ganz - 1e-9 ? 1 : 0);
    }

    /** Fertiges ins Netz oder in die Fächer legen. Was nirgends passt, wartet. */
    protected void liefern() {
        if (fuersNetz && !me.verbunden() && wartezeit++ < 200) {
            return;
        }
        wartezeit = 0;
        boolean netz = insNetz || fuersNetz;
        fertig.replaceAll(s -> raus.dazu(netz ? me.einlagern(s) : s, false));
        fertig.removeIf(ItemStack::isEmpty);
        if (!fuersNetz && modul("modul_ueberlauf") > 0) {
            fertig.clear();
        }
        if (fertig.isEmpty()) {
            fuersNetz = false;
        }
        merken();
    }

    private void stromVerteilen(int start) {
        IEnergyStorage quelle = speicher();
        Direction vorne = getBlockState().getValue(MaschinenBlock.FACING);
        for (int i = 0; i < 6; i++) {
            Direction d = Direction.from3DDataValue((start + i) % 6);
            Seite s = seiten[Seite.platz(vorne, d)];
            if (s != Seite.AUSWERFEN && !(s == Seite.PASSIV && gibtUeberall())) {
                continue;
            }
            int da = quelle.extractEnergy(Integer.MAX_VALUE, true);
            if (da <= 0) {
                return;
            }
            IEnergyStorage ziel = stromNachbar(d);
            if (ziel != null && ziel.canReceive()) {
                int n = ziel.receiveEnergy(da, false);
                if (n > 0) {
                    quelle.extractEnergy(n, false);
                }
            }
        }
    }

    @Nullable
    private IEnergyStorage stromNachbar(Direction d) {
        BlockPos dort = worldPosition.relative(d);
        if (!level.isLoaded(dort)) {
            return null;
        }
        int i = d.get3DDataValue();
        if (stromNachbarn[i] == null) {
            stromNachbarn[i] = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, (ServerLevel) level, dort, d.getOpposite());
        }
        return stromNachbarn[i].getCapability();
    }

    private void nachbarn() {
        Direction vorne = getBlockState().getValue(MaschinenBlock.FACING);
        for (int i = 0; i < 6; i++) {
            if (seiten[i] != Seite.ZIEHEN && seiten[i] != Seite.AUSWERFEN) {
                continue;
            }
            Direction d = Seite.richtung(vorne, i);
            BlockPos dort = worldPosition.relative(d);
            if (!level.isLoaded(dort)) {
                continue;
            }
            IItemHandler items = mass.rein() + mass.raus() == 0 ? null : level.getCapability(Capabilities.ItemHandler.BLOCK, dort, d.getOpposite());
            IFluidHandler fluids = mass.tankRein() + mass.tankRaus() == 0 ? null : level.getCapability(Capabilities.FluidHandler.BLOCK, dort, d.getOpposite());
            if (seiten[i] == Seite.AUSWERFEN) {
                if (items != null) {
                    Transport.auswerfen(raus, items);
                }
                if (fluids != null) {
                    Transport.fluessig(ausgangstank(), fluids);
                }
            } else {
                if (items != null && mass.rein() > 0) {
                    Transport.ziehen(items, rein, mass.rein(), Stufe.gleichzeitig(stufe()));
                }
                if (fluids != null) {
                    Transport.fluessig(fluids, tankRein);
                }
                IEnergyStorage quelle = speicher().canReceive() ? stromNachbar(d) : null;
                if (quelle != null && quelle.canExtract()) {
                    int n = speicher().receiveEnergy(quelle.extractEnergy(Integer.MAX_VALUE, true), true);
                    if (n > 0) {
                        speicher().receiveEnergy(quelle.extractEnergy(n, false), false);
                    }
                }
            }
        }
        if (insNetz && me.verbunden()) {
            for (int i = 0; i < raus.getSlots(); i++) {
                ItemStack s = raus.getStackInSlot(i);
                if (!s.isEmpty()) {
                    int n = s.getCount() - me.einlagern(s.copy()).getCount();
                    if (n > 0) {
                        raus.nimm(i, n);
                    }
                }
            }
            Tanks t = ausgangstank();
            for (int i = 0; i < t.getTanks(); i++) {
                FluidStack f = t.getFluidInTank(i);
                if (!f.isEmpty()) {
                    int n = f.getAmount() - me.einlagern(f.copy()).getAmount();
                    if (n > 0) {
                        t.drain(f.copyWithAmount(n), IFluidHandler.FluidAction.EXECUTE);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ Anschlüsse

    public Seite seite(int platz) {
        return seiten[platz];
    }

    public void seite(int platz, Seite s) {
        seiten[platz] = s;
        merken();
        invalidateCapabilities();
    }

    public void insNetz(boolean an) {
        insNetz = an;
        merken();
    }

    protected Seite seiteZu(@Nullable Direction d) {
        return d == null ? Seite.PASSIV : seiten[Seite.platz(getBlockState().getValue(MaschinenBlock.FACING), d)];
    }

    @Nullable
    public IItemHandler itemAussen(@Nullable Direction d) {
        return mass.rein() + mass.raus() == 0 || seiteZu(d) == Seite.ZU ? null : new Transport.Aussen(rein, mass.rein(), raus);
    }

    @Nullable
    public IFluidHandler fluidAussen(@Nullable Direction d) {
        return mass.tankRein() + mass.tankRaus() == 0 || seiteZu(d) == Seite.ZU ? null : new Transport.FluidAussen(tankRein, ausgangstank());
    }

    @Nullable
    public IEnergyStorage stromAussen(@Nullable Direction d) {
        return !mass.nimmtStrom() && !mass.gibtStrom() || seiteZu(d) == Seite.ZU ? null : speicher();
    }

    @Override
    public void ausbauen(int stufe) {
        level.setBlock(worldPosition, getBlockState().setValue(MaschinenBlock.STUFE, stufe), 3);
        inhaltNeu();
    }

    public final CompoundTag zustandFuersMenue() {
        HolderLookup.Provider p = level.registryAccess();
        CompoundTag t = new CompoundTag();
        t.putInt("stufe", stufe());
        t.putString("lage", lage);
        t.putLong("strom", strom.getEnergyStored());
        t.putLong("stromMax", strom.getMaxEnergyStored());
        t.putInt("tank", tankPlatz());
        t.putBoolean("insNetz", insNetz);
        t.putBoolean("netz", me.verbunden());
        t.putFloat("tempo", (float) tempo());
        t.putFloat("verbrauch", (float) verbrauch());
        t.putByteArray("seiten", seitenBytes());
        if (mass.tankRein() > 0) {
            t.put("ein", tankRein.speichern(p));
        }
        if (mass.tankRaus() > 0) {
            t.put("aus", tankRaus.speichern(p));
        }
        zustand(t, p);
        return t;
    }

    private byte[] seitenBytes() {
        byte[] s = new byte[6];
        for (int i = 0; i < 6; i++) {
            s[i] = (byte) seiten[i].ordinal();
        }
        return s;
    }

    // ------------------------------------------------------------ Speichern

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putByteArray("seiten", seitenBytes());
        t.putBoolean("insNetz", insNetz);
        t.put("rein", rein.serializeNBT(p));
        t.put("raus", raus.serializeNBT(p));
        t.put("module", module.serializeNBT(p));
        t.put("tankRein", tankRein.speichern(p));
        t.put("tankRaus", tankRaus.speichern(p));
        t.putInt("strom", strom.getEnergyStored());
        ListTag l = new ListTag();
        for (ItemStack s : fertig) {
            CompoundTag c = new CompoundTag();
            c.put("ding", s.copyWithCount(1).save(p));
            c.putInt("menge", s.getCount());
            l.add(c);
        }
        t.put("fertig", l);
        t.putBoolean("fuersNetz", fuersNetz);
        me.speichern(t);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        byte[] s = t.getByteArray("seiten");
        for (int i = 0; i < Math.min(6, s.length); i++) {
            seiten[i] = Seite.values()[Math.floorMod(s[i], 4)];
        }
        if (t.contains("insNetz")) {
            insNetz = t.getBoolean("insNetz");
        }
        rein.deserializeNBT(p, t.getCompound("rein"));
        raus.deserializeNBT(p, t.getCompound("raus"));
        module.deserializeNBT(p, t.getCompound("module"));
        tankRein.laden(p, t.getCompound("tankRein"));
        tankRaus.laden(p, t.getCompound("tankRaus"));
        strom.setzen(t.getInt("strom"));
        fertig.clear();
        for (Tag tag : t.getList("fertig", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) tag;
            ItemStack ding = ItemStack.parseOptional(p, c.getCompound("ding"));
            if (!ding.isEmpty()) {
                fertig.add(ding.copyWithCount(c.getInt("menge")));
            }
        }
        fuersNetz = t.getBoolean("fuersNetz");
        me.laden(t);
    }

    /** Als Gegenstand: Eine nie benutzte Anlage bleibt stapelbar. */
    @Nullable
    CompoundTag fuersItem(HolderLookup.Provider p) {
        CompoundTag t = saveWithoutMetadata(p);
        CompoundTag leer = ((AnlagenBlock) getBlockState().getBlock()).newBlockEntity(worldPosition, getBlockState()).saveWithoutMetadata(p);
        t.remove("knoten");
        leer.remove("knoten");
        return t.equals(leer) ? null : t;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        bild(t);
        return t;
    }

    @Override
    public void handleUpdateTag(CompoundTag t, HolderLookup.Provider p) {
        bildLesen(t);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection c, ClientboundBlockEntityDataPacket paket, HolderLookup.Provider p) {
        bildLesen(paket.getTag());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        me.anschliessen();
        Verzeichnis.eintragen(this);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        me.trennen();
        Verzeichnis.austragen(this);
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        me.trennen();
        Verzeichnis.austragen(this);
    }

    // ------------------------------------------------------------ Meldung an die Leitwarte

    @Override
    public Betrieb betrieb() {
        return switch (lage) {
            case "laeuft", "bereit", "auslauf", "restwaerme", "ohnestrom" -> Betrieb.LAEUFT;
            case "auswahl", "ware", "wartet", "leer", "stromvoll", "tankvoll", "nacht" -> Betrieb.WARTET;
            default -> Betrieb.STEHT;
        };
    }

    @Override
    public String grund() {
        return "leerenwerk.anlage.lage." + lage;
    }

    @Override
    public Strom stromzaehler() {
        return strom;
    }

    @Override
    public Zaehlwerk zaehlwerk() {
        return zaehlwerk;
    }

    // ------------------------------------------------------------ ME und Menü

    @Nullable
    @Override
    public IGridNode getGridNode(Direction dir) {
        return me.knoten();
    }

    @Override
    public AECableType getCableConnectionType(Direction dir) {
        return AECableType.SMART;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AnlagenMenu(id, inv, this);
    }

    protected static boolean istModul(ItemStack s, String... ids) {
        for (String id : ids) {
            if (s.is(Register.item(id))) {
                return true;
            }
        }
        return false;
    }
}
