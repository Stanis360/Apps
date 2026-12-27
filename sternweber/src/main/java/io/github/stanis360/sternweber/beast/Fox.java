package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.magic.Net;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Trägt Gegenstände von Kiste zu Kiste. */
final class Fox extends Beast {
    @Nullable
    private Place target;
    private int next;

    Fox() {
        super(BeastKind.FOX);
    }

    @Override
    Gait gait() {
        return Gait.WALK;
    }

    @Override
    boolean usesGates() {
        return true;
    }

    @Override
    Place destination() {
        return target;
    }

    private boolean wanted(ItemStack stack) {
        return wishes().isEmpty() || wishes().stream().anyMatch(wish -> wish.matches(stack));
    }

    /** Ein Ziel, das wenigstens einen davon nimmt, reihum. */
    @Nullable
    private Place taker(MinecraftServer server, ItemStack stack) {
        List<Place> all = places(BeastRole.GIVE);
        for (int i = 0; i < all.size(); i++) {
            Place place = all.get((next + i) % all.size());
            if (accepts(place.items(server), stack)) {
                return place;
            }
        }
        return null;
    }

    @Override
    Vec3 plan(ServerLevel level, LoomBlockEntity loom) {
        MinecraftServer server = level.getServer();
        target = null;
        for (ItemStack stack : cargo) {
            target = taker(server, stack);
            if (target != null) {
                return stand(server);
            }
        }
        List<Place> sources = places(BeastRole.TAKE);
        if (sources.isEmpty() || places(BeastRole.GIVE).isEmpty()) {
            status = "no_places";
            return null;
        }
        status = cargo.isEmpty() ? "waits" : "full";
        for (int i = 0; i < sources.size() && target == null; i++) {
            Place place = sources.get((next + i) % sources.size());
            IItemHandler items = place.items(server);
            if (items == null) {
                continue;
            }
            // Ohne Auswahl trüge er sonst das ganze ME-Netz davon.
            if (cargo.isEmpty() && wishes().isEmpty() && items instanceof Net.Items) {
                status = "no_wishes";
                continue;
            }
            // Was nirgends mehr hineinpasst, kommt zurück, damit der Fuchs nicht darauf sitzen bleibt.
            if (!cargo.isEmpty() ? accepts(items, cargo.getFirst()) : count(items, stack -> wanted(stack) && taker(server, stack) != null) > 0) {
                target = place;
            }
        }
        return target == null ? null : stand(server);
    }

    @Nullable
    private Vec3 stand(MinecraftServer server) {
        ServerLevel level = target == null ? null : target.level(server);
        return level == null ? null : beside(level, target);
    }

    @Override
    boolean arrived(ServerLevel level, LoomBlockEntity loom) {
        MinecraftServer server = level.getServer();
        IItemHandler items = target == null ? null : target.items(server);
        if (items == null) {
            return true;
        }
        boolean moved = !cargo.isEmpty() && unload(items);
        if (!moved && target.role() == BeastRole.TAKE && cargo.isEmpty()) {
            moved = take(items, stack -> wanted(stack) && taker(server, stack) != null, BeastMath.load(level())) > 0
                    && pay(loom);
        }
        if (moved) {
            sparkle(target.level(server), Vec3.atCenterOf(target.pos()));
        }
        next++;
        return true;
    }
}
