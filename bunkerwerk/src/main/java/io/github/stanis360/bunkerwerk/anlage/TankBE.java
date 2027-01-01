package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.config.Actionable;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.MEStorage;
import io.github.stanis360.bunkerwerk.me.Zustand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Der Tank. Hängt er am ME-Netz, zählt sein Inhalt dort mit, und das Netz legt dieselbe Sorte wieder hinein. */
public final class TankBE extends AnlagenBE implements IStorageProvider, MEStorage {
    private FluidStack inhalt = FluidStack.EMPTY;
    /** Bleibt auf seine Sorte festgelegt, auch wenn er leer läuft. */
    private boolean fest;
    private FluidStack sorte = FluidStack.EMPTY;
    private boolean neu;

    private final IFluidHandler anschluss = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int i) {
            return inhalt;
        }

        @Override
        public int getTankCapacity(int i) {
            return fassung();
        }

        @Override
        public boolean isFluidValid(int i, FluidStack f) {
            return passt(f);
        }

        @Override
        public int fill(FluidStack f, FluidAction a) {
            int n = passt(f) ? Math.min(f.getAmount(), fassung() - inhalt.getAmount()) : 0;
            if (n > 0 && a.execute()) {
                setzen(f.copyWithAmount(inhalt.getAmount() + n));
            }
            return Math.max(0, n);
        }

        @Override
        public FluidStack drain(FluidStack f, FluidAction a) {
            return FluidStack.isSameFluidSameComponents(f, inhalt) ? drain(f.getAmount(), a) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int n, FluidAction a) {
            FluidStack f = inhalt.copyWithAmount(Math.min(n, inhalt.getAmount()));
            if (!f.isEmpty() && a.execute()) {
                setzen(inhalt.copyWithAmount(inhalt.getAmount() - f.getAmount()));
            }
            return f;
        }
    };

    public TankBE(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    protected void knotenEinrichten(IManagedGridNode k) {
        k.addService(IStorageProvider.class, this);
    }

    public int fassung() {
        return 64_000 * faktor();
    }

    public FluidStack inhaltFluid() {
        return inhalt;
    }

    private boolean passt(FluidStack f) {
        FluidStack soll = inhalt.isEmpty() ? sorte : inhalt;
        return !f.isEmpty() && (soll.isEmpty() || FluidStack.isSameFluidSameComponents(soll, f));
    }

    private void setzen(FluidStack f) {
        inhalt = f.isEmpty() ? FluidStack.EMPTY : f;
        if (fest && !inhalt.isEmpty()) {
            sorte = inhalt.copyWithAmount(1);
        }
        neu = true;
        setChanged();
    }

    @Override
    public IFluidHandler fluide() {
        return anschluss;
    }

    @Override
    protected Zustand schritt() {
        if (neu && level.getGameTime() % 5 == 0) {
            neu = false;
            geaendert();
        }
        return Zustand.BEREIT;
    }

    @Override
    protected boolean zeigtLauf(Zustand z) {
        return !inhalt.isEmpty();
    }

    @Override
    public double fortschritt() {
        return (double) inhalt.getAmount() / fassung();
    }

    @Override
    public Component meldung() {
        return inhalt.isEmpty() ? Component.translatable("text.bunkerwerk.leer") : Component.translatable("text.bunkerwerk.fluid", inhalt.getHoverName(), Zahl.eimer(inhalt.getAmount()));
    }

    @Override
    protected void anzeigen(Anzeige a) {
        a.fluid(inhalt, fassung());
        if (!sorte.isEmpty()) {
            a.zeile("tank.nur", sorte.getHoverName());
        }
        a.knopf("fest", Component.translatable("text.bunkerwerk.tank.fest"), fest).knopf("ausleeren", Component.translatable("text.bunkerwerk.tank.ausleeren"), false);
    }

    @Override
    public void aktion(ServerPlayer p, String was, CompoundTag t) {
        switch (was) {
            case "fest" -> {
                fest = !fest;
                sorte = fest && !inhalt.isEmpty() ? inhalt.copyWithAmount(1) : FluidStack.EMPTY;
                setChanged();
            }
            case "ausleeren" -> setzen(FluidStack.EMPTY);
            default -> super.aktion(p, was, t);
        }
    }

    // ------------------------------------------------------------ Als Lager am ME-Netz

    @Override
    public void mountInventories(IStorageMounts m) {
        m.mount(this, 10);
    }

    /** Ein leerer Tank ohne feste Sorte nimmt aus dem Netz nichts an, sonst landete dort das Erstbeste. */
    @Override
    public long insert(AEKey k, long n, Actionable a, IActionSource q) {
        if (!(k instanceof AEFluidKey f) || inhalt.isEmpty() && sorte.isEmpty()) {
            return 0;
        }
        return anschluss.fill(f.toStack((int) Math.min(Integer.MAX_VALUE, n)), a.getFluidAction());
    }

    @Override
    public long extract(AEKey k, long n, Actionable a, IActionSource q) {
        return k instanceof AEFluidKey f ? anschluss.drain(f.toStack((int) Math.min(Integer.MAX_VALUE, n)), a.getFluidAction()).getAmount() : 0;
    }

    @Override
    public boolean isPreferredStorageFor(AEKey k, IActionSource q) {
        return k instanceof AEFluidKey f && !(inhalt.isEmpty() && sorte.isEmpty()) && passt(f.toStack(1));
    }

    @Override
    public void getAvailableStacks(KeyCounter c) {
        if (!inhalt.isEmpty()) {
            c.add(AEFluidKey.of(inhalt), inhalt.getAmount());
        }
    }

    @Override
    public Component getDescription() {
        return name();
    }

    // ------------------------------------------------------------ Speichern

    private static ListTag liste(FluidStack f, HolderLookup.Provider p) {
        ListTag l = new ListTag();
        l.add(f.save(p));
        return l;
    }

    @Override
    protected void behalten(CompoundTag t, HolderLookup.Provider p) {
        if (!inhalt.isEmpty()) {
            t.put("tanks", liste(inhalt, p));
        }
        if (fest) {
            t.putBoolean("fest", true);
        }
        if (!sorte.isEmpty()) {
            t.put("sorte", sorte.save(p));
        }
    }

    @Override
    protected void zurueck(CompoundTag t, HolderLookup.Provider p) {
        ListTag l = t.getList("tanks", Tag.TAG_COMPOUND);
        inhalt = l.isEmpty() ? FluidStack.EMPTY : FluidStack.parseOptional(p, l.getCompound(0));
        fest = t.getBoolean("fest");
        sorte = FluidStack.parseOptional(p, t.getCompound("sorte"));
    }

    @Override
    protected void kurzSchreiben(CompoundTag t, HolderLookup.Provider p) {
        behalten(t, p);
    }

    @Override
    protected void kurzLesen(CompoundTag t, HolderLookup.Provider p) {
        zurueck(t, p);
    }
}
