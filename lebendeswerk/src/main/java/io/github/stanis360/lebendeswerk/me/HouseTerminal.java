package io.github.stanis360.lebendeswerk.me;

import appeng.api.config.Settings;
import appeng.api.config.SortDir;
import appeng.api.config.SortOrder;
import appeng.api.config.ViewItems;
import appeng.api.inventories.ISegmentedInventory;
import appeng.api.inventories.InternalInventory;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartCollisionHelper;
import appeng.api.parts.IPartHost;
import appeng.api.parts.IPartItem;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.ILinkStatus;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.MEStorage;
import appeng.api.util.AECableType;
import appeng.api.util.IConfigManager;
import appeng.core.definitions.AEParts;
import appeng.menu.ISubMenu;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import appeng.menu.locator.MenuLocators;
import appeng.menu.me.items.CraftingTermMenu;
import appeng.parts.reporting.CraftingTerminalPart;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.InternalInventoryHost;
import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Das Werkbank-Terminal, das in jeder Wand steckt. AE2 öffnet Menüs nur für Blöcke, Kabelteile und Gegenstände, darum gibt sich diese Klasse als
 * Kabelteil aus, das nirgends hängt. Auf dem Client gibt es kein Netz, dort zeigt das Menü nur, was der Server schickt.
 */
final class HouseTerminal implements IPart, ITerminalHost, ISegmentedInventory, IActionHost, InternalInventoryHost {
    private static final String GRID = "grid";
    private static final MEStorage NOTHING = new MEStorage() {
        @Override
        public Component getDescription() {
            return Component.empty();
        }
    };

    /** Findet das Terminal auf beiden Seiten wieder. */
    record Locator(BlockPos nest) implements MenuHostLocator {
        @Nullable
        @Override
        public <T> T locate(Player player, Class<T> type) {
            if (!(player.level().getBlockEntity(nest) instanceof NestBlockEntity house)) {
                return null;
            }
            HouseTerminal terminal = house.nerves() instanceof MeNerves nerves ? nerves.terminal : new HouseTerminal(house, null);
            return type.isInstance(terminal) ? type.cast(terminal) : null;
        }
    }

    static void register() {
        MenuLocators.register(Locator.class, (locator, buf) -> buf.writeBlockPos(locator.nest), buf -> new Locator(buf.readBlockPos()));
    }

    private final NestBlockEntity nest;
    @Nullable
    private final MeNerves nerves;
    private final AppEngInternalInventory grid = new AppEngInternalInventory(this, 9);
    private final IConfigManager config;

    HouseTerminal(NestBlockEntity nest, @Nullable MeNerves nerves) {
        this.nest = nest;
        this.nerves = nerves;
        config = IConfigManager.builder(this::save).registerSetting(Settings.SORT_BY, SortOrder.NAME).registerSetting(Settings.VIEW_MODE, ViewItems.ALL)
                .registerSetting(Settings.SORT_DIRECTION, SortDir.ASCENDING).build();
        if (nerves != null) {
            grid.readFromNBT(nest.nerveData, GRID, nest.getLevel().registryAccess());
            config.readFromNBT(nest.nerveData, nest.getLevel().registryAccess());
        }
    }

    boolean open(Player player) {
        return MenuOpener.open(CraftingTermMenu.TYPE, player, new Locator(nest.getBlockPos()));
    }

    private void save() {
        if (nerves != null) {
            grid.writeToNBT(nest.nerveData, GRID, nest.getLevel().registryAccess());
            config.writeToNBT(nest.nerveData, nest.getLevel().registryAccess());
            nest.setChanged();
        }
    }

    @Override
    public void saveChangedInventory(AppEngInternalInventory inventory) {
        save();
    }

    @Override
    public boolean isClientSide() {
        return nerves == null;
    }

    @Override
    public MEStorage getInventory() {
        return nerves == null ? NOTHING : new Live(nerves);
    }

    /** Das Lager des Netzes, an dem das Haus gerade hängt. Ein offenes Menü überlebt so auch einen Umbau. */
    private record Live(MeNerves nerves) implements MEStorage {
        private MEStorage now() {
            MEStorage storage = nerves.storage();
            return storage == null ? NOTHING : storage;
        }

        @Override
        public boolean isPreferredStorageFor(AEKey what, appeng.api.networking.security.IActionSource source) {
            return now().isPreferredStorageFor(what, source);
        }

        @Override
        public long insert(AEKey what, long amount, appeng.api.config.Actionable mode, appeng.api.networking.security.IActionSource source) {
            return now().insert(what, amount, mode, source);
        }

        @Override
        public long extract(AEKey what, long amount, appeng.api.config.Actionable mode, appeng.api.networking.security.IActionSource source) {
            return now().extract(what, amount, mode, source);
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            now().getAvailableStacks(out);
        }

        @Override
        public Component getDescription() {
            return now().getDescription();
        }
    }

    @Override
    public ILinkStatus getLinkStatus() {
        return nerves != null && nerves.linked() ? ILinkStatus.ofConnected() : ILinkStatus.ofDisconnected();
    }

    @Override
    public IConfigManager getConfigManager() {
        return config;
    }

    @Nullable
    @Override
    public InternalInventory getSubInventory(ResourceLocation id) {
        return id.equals(CraftingTerminalPart.INV_CRAFTING) ? grid : null;
    }

    @Override
    public void returnToMainMenu(Player player, ISubMenu subMenu) {
        MenuOpener.returnTo(CraftingTermMenu.TYPE, player, subMenu.getLocator());
    }

    @Override
    public ItemStack getMainMenuIcon() {
        return Content.NEST.toStack();
    }

    @Nullable
    @Override
    public IGridNode getActionableNode() {
        return nerves == null ? null : nerves.node();
    }

    // ---------------------------------------------------------------- Kabelteil, nur dem Namen nach

    /** AE2 schlägt damit in seinen Fenstern die passende Hilfeseite nach. */
    @Override
    public IPartItem<?> getPartItem() {
        return AEParts.CRAFTING_TERMINAL.asItem();
    }

    @Nullable
    @Override
    public IGridNode getGridNode() {
        return getActionableNode();
    }

    @Override
    public void setPartHostInfo(@Nullable Direction side, IPartHost host, BlockEntity blockEntity) {}

    @Override
    public float getCableConnectionLength(AECableType cable) {
        return 0;
    }

    @Override
    public void getBoxes(IPartCollisionHelper boxes) {}

    @Override
    public void clearContent() {
        grid.clear();
    }
}
