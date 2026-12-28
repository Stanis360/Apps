package io.github.stanis360.bunkerwerk.net;

import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.maschine.Lager;
import io.github.stanis360.bunkerwerk.maschine.MaschinenBE;
import io.github.stanis360.bunkerwerk.me.WerksBE;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Das Menü aller Geräte. Was es zeigt, kommt als ein CompoundTag vom Server ({@link WerksBE#menueDaten}), Knöpfe gehen als Name und CompoundTag zurück
 * ({@link WerksBE#aktion}). Fächer gibt es nur bei Maschinen und bei Geräten mit {@link Faecher}.
 */
public final class WerksMenu extends AbstractContainerMenu {
    /** Maße des Fensters, die Bildschirme halten sich daran. */
    public static final int BREITE = 256;
    public static final int HOEHE = 222;
    public static final int INVENTAR_X = 48;
    public static final int INVENTAR_Y = 140;

    /** Ein Gerät mit Fächern außer den Maschinen. Muss auf Client und Server gleich viele haben. */
    public interface Faecher {
        IItemHandler faecher();

        int fachX(int i);

        int fachY(int i);
    }

    @Nullable
    public final WerksBE be;
    public final BlockPos pos;
    /** Aus der Ferne geöffnet, vom Kontrollzentrum. */
    public final boolean fern;
    private final Player spieler;
    /** Letzter Stand vom Server, auf dem Client immer da. */
    public CompoundTag daten = new CompoundTag();
    private int geraetefaecher;
    /** Um so viel ist das Fenster höher als sonst. Geräte mit drei Reihen Fächern brauchen darüber noch Platz für ihre Anzeigen. */
    public final int mehr;

    public WerksMenu(int id, Inventory inv, RegistryFriendlyByteBuf b) {
        this(id, inv, geraet(inv.player.level(), b.readBlockPos(), Block.stateById(b.readVarInt())), b.readBoolean());
        daten = b.readNbt();
    }

    /** Vom Kontrollzentrum aus kann das Gerät weit weg oder in einer anderen Dimension stehen. Dann kennt der Client es nicht und bekommt eins nur für die Fächer. */
    @Nullable
    private static WerksBE geraet(Level l, BlockPos pos, BlockState s) {
        if (l.isLoaded(pos) && l.getBlockState(pos).is(s.getBlock()) && l.getBlockEntity(pos) instanceof WerksBE w) {
            return w;
        }
        if (s.getBlock() instanceof EntityBlock b && b.newBlockEntity(pos, s) instanceof WerksBE w) {
            w.setLevel(l);
            return w;
        }
        return null;
    }

    private WerksMenu(int id, Inventory inv, @Nullable WerksBE be, boolean fern) {
        super(Register.WERKS_MENU.get(), id);
        this.be = be;
        this.pos = be == null ? BlockPos.ZERO : be.getBlockPos();
        this.fern = fern;
        this.spieler = inv.player;
        this.mehr = be instanceof Faecher f && f.faecher().getSlots() > 18 ? 42 : 0;
        if (be instanceof MaschinenBE m) {
            for (int i = 0; i < MaschinenBE.EIN; i++) {
                addSlot(new Fach(m.ein, i, 26 + i % 3 * 18, 34 + i / 3 * 18));
            }
            for (int i = 0; i < MaschinenBE.AUS; i++) {
                addSlot(new Fach(m.aus, i, 140 + i % 2 * 18, 34 + i / 2 * 18));
            }
        } else if (be instanceof Faecher f) {
            for (int i = 0; i < f.faecher().getSlots(); i++) {
                addSlot(new Fach(f.faecher(), i, f.fachX(i), f.fachY(i) + mehr));
            }
        }
        geraetefaecher = slots.size();
        for (int i = 0; i < 27; i++) {
            addSlot(new Slot(inv, i + 9, INVENTAR_X + i % 9 * 18, INVENTAR_Y + mehr + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(inv, i, INVENTAR_X + i * 18, INVENTAR_Y + mehr + 58));
        }
    }

    public static void oeffnen(ServerPlayer p, WerksBE be) {
        oeffnen(p, be, false);
    }

    /** @param fern vom Kontrollzentrum aus: gilt auf jede Entfernung, und das Menü hat einen Knopf zurück zum Pult */
    public static void oeffnen(ServerPlayer p, WerksBE be, boolean fern) {
        CompoundTag t = new CompoundTag();
        be.menueDaten(t);
        p.openMenu(new SimpleMenuProvider((id, inv, q) -> new WerksMenu(id, inv, be, fern), be.name()), b -> b.writeBlockPos(be.getBlockPos()).writeVarInt(Block.getId(be.getBlockState())).writeBoolean(fern).writeNbt(t));
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (spieler instanceof ServerPlayer p && be != null && !be.isRemoved()) {
            CompoundTag t = new CompoundTag();
            be.menueDaten(t);
            if (!t.equals(daten)) {
                daten = t;
                PacketDistributor.sendToPlayer(p, new Netz.Stand(containerId, t));
            }
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return be != null && !be.isRemoved() && (fern || p.canInteractWithBlock(pos, 4));
    }

    /** Minecraft tauscht beim Tausch den ganzen Inhalt eines Fachs. Mehr als einen Stapel kann das Inventar aber nicht speichern, dann ginge der Spielstand des Spielers verloren. */
    @Override
    public void clicked(int fach, int knopf, ClickType art, Player p) {
        if (fach >= 0 && fach < geraetefaecher && slots.get(fach).getItem().getCount() > slots.get(fach).getItem().getMaxStackSize()) {
            Slot s = slots.get(fach);
            if (art == ClickType.SWAP) {
                if ((knopf >= 0 && knopf < 9 || knopf == 40) && p.getInventory().getItem(knopf).isEmpty()) {
                    p.getInventory().setItem(knopf, s.remove(s.getItem().getMaxStackSize()));
                }
                return;
            }
            if (art == ClickType.PICKUP && !getCarried().isEmpty() && !ItemStack.isSameItemSameComponents(getCarried(), s.getItem())) {
                return;
            }
        }
        super.clicked(fach, knopf, art, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int i) {
        Slot s = slots.get(i);
        ItemStack da = s.getItem();
        if (da.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (i < geraetefaecher) {
            ItemStack nimm = da.copyWithCount(Math.min(da.getCount(), da.getMaxStackSize()));
            int vorher = nimm.getCount();
            moveItemStackTo(nimm, geraetefaecher, slots.size(), true);
            if (nimm.getCount() < vorher) {
                s.remove(vorher - nimm.getCount());
            }
            return ItemStack.EMPTY;
        }
        ItemStack rest = da.copy();
        for (int runde = 0; runde < 2; runde++) {
            for (int j = 0; j < geraetefaecher && !rest.isEmpty(); j++) {
                if (slots.get(j) instanceof Fach f && f.getItem().isEmpty() == (runde == 1) && f.mayPlace(rest)) {
                    rest = f.getItemHandler().insertItem(f.getSlotIndex(), rest, false);
                }
            }
        }
        s.setByPlayer(rest);
        return ItemStack.EMPTY;
    }

    /** Ein Fach, in das mehr als ein Stapel passt. In die Hand geht trotzdem nur einer. */
    private static final class Fach extends SlotItemHandler {
        Fach(IItemHandler h, int i, int x, int y) {
            super(h, i, x, y);
        }

        @Override
        public int getMaxStackSize(ItemStack s) {
            return getItemHandler() instanceof Lager l ? l.fassung(s) : super.getMaxStackSize(s);
        }

        @Override
        public ItemStack remove(int n) {
            return getItemHandler().extractItem(getSlotIndex(), Math.min(n, getItem().getMaxStackSize()), false);
        }

        @Override
        public boolean mayPickup(Player p) {
            return true;
        }
    }
}
