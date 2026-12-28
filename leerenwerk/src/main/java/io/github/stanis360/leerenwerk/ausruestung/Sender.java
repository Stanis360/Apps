package io.github.stanis360.leerenwerk.ausruestung;

import appeng.api.config.Actionable;
import appeng.api.implementations.blockentities.IWirelessAccessPoint;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import io.github.stanis360.leerenwerk.Register;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.jetbrains.annotations.Nullable;

/** Wohin die Beute des Bohrers geht: Maschinen ins Inventar, alles andere mit ME-Sender ins Netz. */
final class Sender {
    private Sender() {}

    /** Lässt sich der Bohrer mit diesem Block verknüpfen? Auch der Client muss das wissen, darum zählt hier nicht, ob das Netz läuft. */
    static boolean amNetz(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof IInWorldGridNodeHost;
    }

    @Nullable
    static IGrid netz(ServerPlayer p, ItemStack s) {
        GlobalPos ort = s.get(Ausruestung.NETZ.get());
        ServerLevel level = ort == null ? null : p.server.getLevel(ort.dimension());
        if (level == null || !level.isLoaded(ort.pos())) {
            return null;
        }
        return switch (level.getBlockEntity(ort.pos())) {
            case IWirelessAccessPoint w -> w.isActive() ? w.getGrid() : null;
            case IInWorldGridNodeHost h -> {
                for (Direction d : Direction.values()) {
                    IGridNode k = h.getGridNode(d);
                    if (k != null && k.isActive()) {
                        yield k.getGrid();
                    }
                }
                yield null;
            }
            case null, default -> null;
        };
    }

    static void beute(BlockDropsEvent e) {
        if (!(e.getBreaker() instanceof ServerPlayer p) || !(e.getTool().getItem() instanceof BohrerItem) || e.getDrops().isEmpty()) {
            return;
        }
        if (BohrerItem.unserBlock(e.getState())) {
            for (ItemEntity d : e.getDrops()) {
                if (Register.gehoertUns(d.getItem().getItem())) {
                    // Nur der Rest, der nicht mehr ins Inventar passt, fällt zu Boden.
                    ItemStack s = d.getItem().copy();
                    p.getInventory().add(s);
                    d.setItem(s);
                }
            }
        } else if (Geraet.wirkt(e.getTool(), Modul.ME_SENDER)) {
            IGrid netz = netz(p, e.getTool());
            if (netz == null) {
                return;
            }
            for (ItemEntity d : e.getDrops()) {
                ItemStack s = d.getItem();
                long n = netz.getStorageService().getInventory().insert(AEItemKey.of(s), s.getCount(), Actionable.MODULATE, IActionSource.ofPlayer(p));
                d.setItem(s.copyWithCount((int) (s.getCount() - n)));
            }
            Geraet.verbrauche(p.getMainHandItem().getItem() instanceof BohrerItem ? p.getMainHandItem() : ItemStack.EMPTY, 20);
        }
        e.getDrops().removeIf(d -> d.getItem().isEmpty());
    }
}
