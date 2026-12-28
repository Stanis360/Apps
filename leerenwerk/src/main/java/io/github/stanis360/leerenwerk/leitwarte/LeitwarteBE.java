package io.github.stanis360.leerenwerk.leitwarte;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.util.AECableType;
import io.github.stanis360.leerenwerk.me.MeKnoten;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Ein Stück Bildschirm. Das oben links steuert: Es fragt die Maschinen ab und zeichnet das Bild für alle anderen. */
public final class LeitwarteBE extends BlockEntity implements IInWorldGridNodeHost {
    public static final int SIGNAL_STROM = 1;
    public static final int SIGNAL_VOLL = 2;
    public static final int SIGNAL_ALLES = SIGNAL_STROM | SIGNAL_VOLL;
    /** So weit weg ist ein Bildschirm noch zu lesen. */
    public static final int SICHT = 48;
    private static final int EILIG = 20;
    private static final int RUHIG = 100;

    public final MeKnoten me = new MeKnoten(this, null);
    private int breite = 1;
    private int hoehe = 1;
    /** Platz im Bildschirm, von oben links gezählt. */
    private int dx;
    private int dy;
    private int signalart = SIGNAL_ALLES;
    private boolean alarm;
    /** Nur die Spieltests stellen ihn enger, damit sie sich nicht gegenseitig zählen. */
    public int umkreis = Zentrale.UMKREIS;
    /** Nur im Client: was gerade zu sehen ist. */
    public Stand anzeige = Stand.LEER;

    public LeitwarteBE(BlockPos pos, BlockState state) {
        super(Leitwarten.BE.get(), pos, state);
    }

    public boolean steuert() {
        return dx == 0 && dy == 0;
    }

    public int breite() {
        return breite;
    }

    public int hoehe() {
        return hoehe;
    }

    public int signalart() {
        return signalart;
    }

    public boolean alarm() {
        return alarm;
    }

    private BlockPos ort(int x, int y) {
        return worldPosition.relative(Verbund.rechts(getBlockState().getValue(LeitwarteBlock.FACING)), x - dx).above(dy - y);
    }

    /** Das steuernde Stück, oder null, wenn es gerade nicht geladen ist. */
    @Nullable
    public LeitwarteBE steuerung() {
        BlockPos p = ort(0, 0);
        return steuert() ? this : level.isLoaded(p) && level.getBlockEntity(p) instanceof LeitwarteBE be ? be : null;
    }

    private void jedesStueck(Consumer<LeitwarteBE> was) {
        for (int y = 0; y < hoehe; y++) {
            for (int x = 0; x < breite; x++) {
                BlockPos p = ort(x, y);
                if (level.isLoaded(p) && level.getBlockEntity(p) instanceof LeitwarteBE be) {
                    was.accept(be);
                }
            }
        }
    }

    void lage(int breite, int hoehe, int dx, int dy, int signalart) {
        if (steuert() && (dx != 0 || dy != 0)) {
            Zentrale.vergessen(ort());
        }
        boolean neu = this.breite != breite || this.hoehe != hoehe || this.dx != dx || this.dy != dy;
        this.breite = breite;
        this.hoehe = hoehe;
        this.dx = dx;
        this.dy = dy;
        this.signalart = signalart;
        setChanged();
        if (neu && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        alarm(false);
    }

    /** Für den ganzen Bildschirm. Nur beim steuernden Stück aufrufen. */
    public void signalart(int art) {
        jedesStueck(b -> {
            b.signalart = art & SIGNAL_ALLES;
            b.setChanged();
        });
        messen();
    }

    private void alarm(boolean an) {
        if (alarm != an) {
            alarm = an;
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    // ------------------------------------------------------------ Abfragen

    public GlobalPos ort() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public Zentrale zentrale() {
        return Zentrale.von(ort());
    }

    void tick() {
        // Versetzt, damit mehrere Bildschirme nicht im selben Tick rechnen.
        long zeit = level.getGameTime() + (worldPosition.hashCode() & 1023);
        if (!steuert() || zeit % EILIG != 0) {
            return;
        }
        var zuschauer = level.players().stream().filter(p -> p instanceof ServerPlayer && siehtHin(p.position())).map(p -> (ServerPlayer) p).toList();
        if (zuschauer.isEmpty() && !zentrale().istOffen(level.getGameTime()) && zeit % RUHIG != 0) {
            return;
        }
        Stand s = messen();
        if (!zuschauer.isEmpty()) {
            Leitwarten.Bild bild = new Leitwarten.Bild(worldPosition, s.nbt(false));
            zuschauer.forEach(p -> PacketDistributor.sendToPlayer(p, bild));
        }
    }

    public Stand messen() {
        IGridNode k = me.knoten();
        Stand s = zentrale().messen(level, worldPosition, k == null ? null : k.getGrid(), me.verbunden(), umkreis, signalart);
        boolean jetzt = s.stehend().stream().anyMatch(g -> (signalart & SIGNAL_STROM) != 0 && g.grund().endsWith(".strom") || (signalart & SIGNAL_VOLL) != 0 && g.grund().endsWith(".voll"));
        if (jetzt != alarm) {
            jedesStueck(b -> b.alarm(jetzt));
        }
        return s;
    }

    private boolean siehtHin(Vec3 auge) {
        Vec3 weg = auge.subtract(Vec3.atCenterOf(worldPosition));
        Direction vorne = getBlockState().getValue(LeitwarteBlock.FACING);
        return weg.lengthSqr() < SICHT * SICHT && weg.x * vorne.getStepX() + weg.z * vorne.getStepZ() > -0.5;
    }

    // ------------------------------------------------------------ Speichern und Laden

    @Override
    protected void saveAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.saveAdditional(t, p);
        t.putByteArray("lage", new byte[] {(byte) breite, (byte) hoehe, (byte) dx, (byte) dy});
        t.putInt("signalart", signalart);
        t.putBoolean("alarm", alarm);
        me.speichern(t);
    }

    @Override
    protected void loadAdditional(CompoundTag t, HolderLookup.Provider p) {
        super.loadAdditional(t, p);
        byte[] l = t.getByteArray("lage");
        if (l.length == 4) {
            breite = Math.clamp(l[0], 1, Kacheln.BREIT);
            hoehe = Math.clamp(l[1], 1, Kacheln.HOCH);
            dx = Math.clamp(l[2], 0, breite - 1);
            dy = Math.clamp(l[3], 0, hoehe - 1);
        }
        if (t.contains("signalart")) {
            signalart = t.getInt("signalart") & SIGNAL_ALLES;
        }
        alarm = t.getBoolean("alarm");
        me.laden(t);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p) {
        CompoundTag t = new CompoundTag();
        t.putByteArray("lage", new byte[] {(byte) breite, (byte) hoehe, (byte) dx, (byte) dy});
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        me.anschliessen();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        abmelden();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        abmelden();
    }

    private void abmelden() {
        me.trennen();
        if (level != null && !level.isClientSide && Zentrale.bekannte(ort()) instanceof Zentrale z) {
            z.ruhen();
        }
    }

    @Nullable
    @Override
    public IGridNode getGridNode(Direction dir) {
        return me.knoten();
    }

    @Override
    public AECableType getCableConnectionType(Direction dir) {
        return AECableType.SMART;
    }
}
