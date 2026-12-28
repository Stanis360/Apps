package io.github.stanis360.leerenwerk.maschine;

import io.github.stanis360.leerenwerk.net.Netz;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/** Menü mit Fächern, in denen mehr als ein Stapel liegen darf, und einem Zustand, den der Server laufend schickt. */
public abstract class GrossMenu extends AbstractContainerMenu implements Netz.Bedienbar {
    /** Ein Fach auf einem Reiter. Heraus geht immer nur ein gewöhnlicher Stapel. */
    public static class Fach extends SlotItemHandler {
        private final boolean hinein;
        private final BooleanSupplier sichtbar;

        public Fach(Lager lager, int index, int x, int y, boolean hinein, BooleanSupplier sichtbar) {
            super(lager, index, x, y);
            this.hinein = hinein;
            this.sichtbar = sichtbar;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return hinein && super.mayPlace(stack);
        }

        @Override
        public boolean mayPickup(Player p) {
            return !getItem().isEmpty();
        }

        @Override
        public ItemStack remove(int amount) {
            ItemStack da = getItem();
            ItemStack weg = da.copyWithCount(Math.min(Math.min(amount, da.getMaxStackSize()), da.getCount()));
            ((Lager) getItemHandler()).nimm(getSlotIndex(), weg.getCount());
            return weg;
        }

        @Override
        public int getMaxStackSize() {
            return getItemHandler().getSlotLimit(getSlotIndex());
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return getMaxStackSize();
        }

        @Override
        public boolean isActive() {
            return sichtbar.getAsBoolean();
        }
    }

    protected final Player player;
    public final BlockEntity be;
    private final Supplier<CompoundTag> quelle;
    private CompoundTag zuletzt = new CompoundTag();
    /** Nur im Client: der letzte Stand vom Server. */
    public CompoundTag zustand = new CompoundTag();
    protected int eigene;

    protected GrossMenu(MenuType<?> typ, int id, Inventory inv, BlockEntity be, Supplier<CompoundTag> quelle) {
        super(typ, id);
        this.player = inv.player;
        this.be = be;
        this.quelle = quelle;
    }

    /** Nach den eigenen Fächern aufrufen. */
    protected void spielerFaecher(Inventory inv, int x, int y) {
        eigene = slots.size();
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inv, 9 + r * 9 + c, x + c * 18, y + r * 18));
            }
        }
        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inv, c, x + c * 18, y + 58));
        }
    }

    @Override
    public boolean stillValid(Player p) {
        return stillValid(ContainerLevelAccess.create(be.getLevel(), be.getBlockPos()), p, be.getBlockState().getBlock());
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (player instanceof ServerPlayer sp && be.getLevel().getGameTime() % 3 == 0) {
            CompoundTag neu = quelle.get();
            if (!neu.equals(zuletzt)) {
                zuletzt = neu;
                PacketDistributor.sendToPlayer(sp, new Netz.Zustand(containerId, neu));
            }
        }
    }

    @Override
    public void zustand(CompoundTag t) {
        zustand = t;
    }

    /** Übergroße Stapel dürfen weder am Mauszeiger noch in der Schnellleiste landen. */
    @Override
    public void clicked(int slot, int button, ClickType typ, Player p) {
        if (slot >= 0 && slot < eigene) {
            ItemStack da = slots.get(slot).getItem();
            boolean gross = da.getCount() > da.getMaxStackSize();
            if (gross && typ == ClickType.SWAP || gross && typ == ClickType.PICKUP && !getCarried().isEmpty() && !ItemStack.isSameItemSameComponents(da, getCarried())) {
                return;
            }
        }
        super.clicked(slot, button, typ, p);
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index < eigene) {
            ItemStack weg = slot.getItem().copyWithCount(Math.min(slot.getItem().getCount(), slot.getItem().getMaxStackSize()));
            int vorher = weg.getCount();
            moveItemStackTo(weg, eigene, slots.size(), true);
            if (weg.getCount() < vorher) {
                slot.remove(vorher - weg.getCount());
            }
            // Leer zurück: Sonst räumt Minecraft in einer Schleife das ganze Fach aus.
            return ItemStack.EMPTY;
        }
        ItemStack s = slot.getItem();
        int vorher = s.getCount();
        ItemStack rest = verteilen(s.copy());
        if (rest.getCount() != vorher) {
            slot.setByPlayer(rest);
        }
        return ItemStack.EMPTY;
    }

    /** Umschalt-Klick aus dem Inventar: erst zu gleicher Sorte, dann ins erste Fach, das den Gegenstand nimmt. */
    private ItemStack verteilen(ItemStack s) {
        for (int runde = 0; runde < 2; runde++) {
            for (int i = 0; i < eigene && !s.isEmpty(); i++) {
                if (slots.get(i) instanceof Fach f && f.mayPlace(s) && f.getItem().isEmpty() == (runde == 1)) {
                    int vorher = s.getCount();
                    s = f.getItemHandler().insertItem(f.getSlotIndex(), s, false);
                    if (runde == 1 && s.getCount() < vorher && f.getMaxStackSize() > 1) {
                        return s;
                    }
                }
            }
        }
        return s;
    }
}
