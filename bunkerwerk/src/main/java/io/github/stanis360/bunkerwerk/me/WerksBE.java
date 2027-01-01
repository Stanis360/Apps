package io.github.stanis360.bunkerwerk.me;

import appeng.api.config.Actionable;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IGridNodeListener;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.util.AECableType;
import io.github.stanis360.bunkerwerk.net.WerksMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * Alles, was im Werk ohne Kanal am ME-Netz hängt: Maschinen, Anlagen, Türen, Pulte. Das Kontrollzentrum liest von hier ab, was los ist.
 */
public abstract class WerksBE extends BlockEntity implements IInWorldGridNodeHost, IActionHost {
    private static final IGridNodeListener<WerksBE> HOERER = new IGridNodeListener<>() {
        @Override
        public void onSaveChanges(WerksBE b, IGridNode node) {
            b.setChanged();
        }

        @Override
        public void onStateChanged(WerksBE b, IGridNode node, State state) {
            b.netzGeaendert();
        }
    };

    private final IManagedGridNode knoten;
    protected final IActionSource quelle = IActionSource.ofMachine(this);
    private boolean knotenDa;
    private boolean eingeschaltet = true;

    protected WerksBE(BlockEntityType<?> typ, BlockPos pos, BlockState state) {
        super(typ, pos, state);
        knoten = GridHelper.createManagedNode(this, HOERER).setInWorldNode(true).setTagName("knoten").setIdlePowerUsage(0).setVisualRepresentation(state.getBlock());
        knotenEinrichten(knoten);
    }

    /** Hier hängt man weitere AE2-Dienste an den Knoten. Läuft im Konstruktor, eigene Felder sind noch leer. */
    protected void knotenEinrichten(IManagedGridNode k) {}

    // ------------------------------------------------------------ Was das Kontrollzentrum wissen will

    /** Einmal je Tick auf dem Server. */
    public abstract void arbeiten();

    public abstract Zustand zustand();

    /** 0 bis 1. */
    public double fortschritt() {
        return 0;
    }

    /** Was hier gerade entsteht oder fehlt, ein kurzer Text. */
    public Component meldung() {
        return Component.empty();
    }

    /** Was in den letzten Ticks verbraucht (negativ) oder erzeugt (positiv) wurde, FE je Tick. */
    public long leistung() {
        return 0;
    }

    public int stufe() {
        return 0;
    }

    public Component name() {
        return getBlockState().getBlock().getName();
    }

    public boolean eingeschaltet() {
        return eingeschaltet;
    }

    public void einschalten(boolean an) {
        eingeschaltet = an;
        geaendert();
    }

    /** Alles, was das offene Menü zeigt. Wird bei Änderung zum Spieler geschickt. */
    public void menueDaten(CompoundTag t) {
        t.putBoolean("ein", eingeschaltet);
        t.putBoolean("netz", verbunden());
        t.putInt("zustand", zustand().ordinal());
        t.putInt("stufe", stufe());
        t.putDouble("fortschritt", fortschritt());
        t.putString("meldung", Component.Serializer.toJson(meldung(), level.registryAccess()));
    }

    /** Ein Knopfdruck aus dem Menü. Auf dem Server, die Reichweite ist geprüft. */
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        if (was.equals("ein")) {
            einschalten(!eingeschaltet);
        }
    }

    /** Öffnet das Menü, auch aus der Ferne vom Kontrollzentrum. */
    public void oeffnen(ServerPlayer p) {
        WerksMenu.oeffnen(p, this);
    }

    // ------------------------------------------------------------ Netz

    protected void netzGeaendert() {}

    @Override
    public void onLoad() {
        super.onLoad();
        if (!level.isClientSide) {
            GridHelper.onFirstTick(this, b -> {
                if (!b.isRemoved() && !b.knotenDa) {
                    b.knotenDa = true;
                    b.knoten.create(b.level, b.worldPosition);
                    b.netzGeaendert();
                }
            });
        }
    }

    public void besitzer(Player p) {
        knoten.setOwningPlayer(p);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        knoten.destroy();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        knoten.destroy();
    }

    public IManagedGridNode knoten() {
        return knoten;
    }

    @Override
    public IGridNode getActionableNode() {
        return knoten.getNode();
    }

    @Nullable
    @Override
    public IGridNode getGridNode(Direction seite) {
        return knoten.getNode();
    }

    @Override
    public AECableType getCableConnectionType(Direction seite) {
        return AECableType.SMART;
    }

    @Nullable
    public IGrid netz() {
        return knoten.isReady() ? knoten.getGrid() : null;
    }

    /** Hängt an einem ME-Netz mit Strom, das aus mehr als diesem Block besteht. */
    public boolean verbunden() {
        IGrid g = netz();
        return g != null && knoten.isActive() && g.size() > 1;
    }

    /** Das Werk an diesem Netz: alle Maschinen und Akkus. */
    @Nullable
    public Werksnetz werk() {
        IGrid g = netz();
        return g == null || g.size() < 2 ? null : Werksnetz.von(g);
    }

    /** Legt etwas ins ME-Lager und gibt zurück, was nicht mehr passte. */
    public ItemStack insNetz(ItemStack s) {
        if (s.isEmpty() || !verbunden()) {
            return s;
        }
        long n = insNetz(AEItemKey.of(s), s.getCount());
        return n >= s.getCount() ? ItemStack.EMPTY : s.copyWithCount((int) (s.getCount() - n));
    }

    public FluidStack insNetz(FluidStack f) {
        if (f.isEmpty() || !verbunden()) {
            return f;
        }
        long n = insNetz(AEFluidKey.of(f), f.getAmount());
        return n >= f.getAmount() ? FluidStack.EMPTY : f.copyWithAmount((int) (f.getAmount() - n));
    }

    public long insNetz(AEKey k, long n) {
        return verbunden() ? netz().getStorageService().getInventory().insert(k, n, Actionable.MODULATE, quelle) : 0;
    }

    public long ausNetz(AEKey k, long n, boolean nurProbe) {
        return verbunden() ? netz().getStorageService().getInventory().extract(k, n, nurProbe ? Actionable.SIMULATE : Actionable.MODULATE, quelle) : 0;
    }

    // ------------------------------------------------------------ Speichern und Abgleich

    /** Speichert und schickt allen, die den Block sehen, den neuen Stand. */
    public void geaendert() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putBoolean("aus", !eingeschaltet);
        knoten.saveToNBT(t);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        eingeschaltet = !t.getBoolean("aus");
        if (!knotenDa && t.contains("knoten")) {
            knoten.loadFromNBT(t);
        }
    }

    /** Was der Client zum Zeichnen braucht. Unterklassen ergänzen, loadAdditional muss es verstehen. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = super.getUpdateTag(p);
        t.putBoolean("aus", !eingeschaltet);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
