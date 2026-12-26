package io.github.stanis360.schleimlabor.menu;

import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.block.JarBlockEntity;
import io.github.stanis360.schleimlabor.item.SampleItem;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.net.JarAction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Die Fächer im Glas fassen mehr als einen Stapel, darum sind hier nur die des Spielers echte Fächer. */
public final class JarMenu extends AbstractContainerMenu {
    public static final int WIDTH = 296;
    public static final int HEIGHT = 226;
    public static final int INVENTORY_X = 9;
    public static final int INVENTORY_Y = 144;

    public final JarBlockEntity jar;

    public JarMenu(int id, Inventory inventory, RegistryFriendlyByteBuf data) {
        this(id, inventory, (JarBlockEntity) inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public JarMenu(int id, Inventory inventory, JarBlockEntity jar) {
        super(Content.JAR_MENU.get(), id);
        this.jar = jar;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 57));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (player.level().isClientSide || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        if (jar.slime().isEmpty() && (stack.getItem() instanceof SlimeItem || stack.getItem() instanceof SampleItem)) {
            setCarriedFor(player, slot);
            return ItemStack.EMPTY;
        }
        stack.shrink(jar.offer(stack, stack.getCount(), true, false));
        slot.setChanged();
        return ItemStack.EMPTY;
    }

    private void setCarriedFor(Player player, Slot slot) {
        if (getCarried().isEmpty()) {
            setCarried(slot.remove(1));
            jar.act(player, new JarAction(containerId, JarAction.Op.SLIME, 0, 0, JarAction.NONE));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return jar.getLevel() != null && !jar.isRemoved() && player.distanceToSqr(jar.getBlockPos().getCenter()) < 64;
    }
}
