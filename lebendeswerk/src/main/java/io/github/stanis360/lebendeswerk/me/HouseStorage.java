package io.github.stanis360.lebendeswerk.me;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import io.github.stanis360.lebendeswerk.block.NestBlockEntity;
import io.github.stanis360.lebendeswerk.work.Stock;
import net.minecraft.network.chat.Component;

/**
 * Der Vorrat vom Haus als Teil vom ME-Lager. Herausnehmen geht, hineinlegen nicht, sonst landete dort, was das Haus gar nicht brauchen kann.
 * Was der Einkaufszettel gerade braucht, ist nicht dabei.
 */
final class HouseStorage implements MEStorage {
    private final NestBlockEntity nest;
    /** Ob ein Storage Bus an der Hauswand schon einen Teil vom Vorrat ins Netz bringt. Der zählt hier dann nicht noch einmal. */
    boolean bus;

    HouseStorage(NestBlockEntity nest) {
        this.nest = nest;
    }

    private int free(Stock.Entry entry) {
        return Math.max(0, entry.count - nest.metabolism.kept(entry.item));
    }

    private int offered(Stock.Entry entry) {
        return free(entry) - (bus ? nest.metabolism.spare(entry) : 0);
    }

    @Override
    public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
        // Holt das Haus sich etwas aus dem Netz, darf es nicht bei sich selbst fündig werden.
        if (nest.fetching || !(what instanceof AEItemKey key)) {
            return 0;
        }
        for (Stock.Entry entry : nest.metabolism.stock.entries) {
            if (key.matches(entry.item)) {
                int n = (int) Math.min(amount, offered(entry));
                if (n > 0 && mode == Actionable.MODULATE) {
                    nest.metabolism.stock.give(entry, n);
                    nest.setChanged();
                }
                return n;
            }
        }
        return 0;
    }

    @Override
    public void getAvailableStacks(KeyCounter out) {
        for (Stock.Entry entry : nest.metabolism.stock.entries) {
            int n = offered(entry);
            if (n > 0) {
                out.add(AEItemKey.of(entry.item), n);
            }
        }
    }

    /** Wie viel davon das Netz von diesem Haus kennt, mit oder ohne Storage Bus. */
    int shown(AEItemKey key) {
        for (Stock.Entry entry : nest.metabolism.stock.entries) {
            if (key.matches(entry.item)) {
                return free(entry);
            }
        }
        return 0;
    }

    @Override
    public Component getDescription() {
        return nest.getBlockState().getBlock().getName();
    }
}
