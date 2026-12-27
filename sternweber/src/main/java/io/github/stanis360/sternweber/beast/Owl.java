package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Hält in ihren Kisten immer die gewünschte Menge vorrätig. */
final class Owl extends Beast {
    @Nullable
    private Place source;
    @Nullable
    private Place target;
    @Nullable
    private Wish wish;

    Owl() {
        super(BeastKind.OWL);
    }

    @Override
    Gait gait() {
        return Gait.FLY;
    }

    private static int missing(IItemHandler items, Wish wish) {
        return wish.count() - count(items, wish::matches);
    }

    @Override
    Vec3 plan(ServerLevel level, LoomBlockEntity loom) {
        MinecraftServer server = level.getServer();
        if (!cargo.isEmpty()) {
            if (target == null || !accepts(target.items(server), cargo.getFirst())) {
                target = places().stream().filter(p -> accepts(p.items(server), cargo.getFirst())).findFirst().orElse(null);
            }
            status = "full";
            return fly(server, target);
        }
        if (places(BeastRole.GIVE).isEmpty() || places(BeastRole.TAKE).isEmpty()) {
            status = "no_places";
            return null;
        }
        status = wishes().isEmpty() ? "no_wishes" : "waits";
        for (Place place : places(BeastRole.GIVE)) {
            IItemHandler items = place.items(server);
            for (Wish each : wishes()) {
                if (items == null || missing(items, each) <= 0 || !accepts(items, each.stack())) {
                    continue;
                }
                status = "missing";
                for (Place from : places(BeastRole.TAKE)) {
                    IItemHandler store = from.items(server);
                    if (store != null && count(store, each::matches) > 0) {
                        source = from;
                        target = place;
                        wish = each;
                        return fly(server, from);
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 fly(MinecraftServer server, @Nullable Place place) {
        ServerLevel level = place == null ? null : place.level(server);
        return level == null ? null : onTop(level, place);
    }

    @Override
    boolean arrived(ServerLevel level, LoomBlockEntity loom) {
        MinecraftServer server = level.getServer();
        if (!cargo.isEmpty()) {
            if (target != null && unload(target.items(server))) {
                sparkle(level, onTop(level, target));
            }
            target = null;
            return true;
        }
        IItemHandler store = source == null ? null : source.items(server);
        IItemHandler goal = target == null ? null : target.items(server);
        if (store != null && goal != null && wish != null) {
            int amount = Math.min(missing(goal, wish), BeastMath.load(level()));
            if (amount > 0 && take(store, (ItemStack stack) -> wish.matches(stack), amount) > 0) {
                pay(loom);
                sparkle(level, onTop(level, source));
            }
        }
        return true;
    }
}
