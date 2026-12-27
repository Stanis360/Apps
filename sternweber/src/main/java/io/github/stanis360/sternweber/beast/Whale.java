package io.github.stanis360.sternweber.beast;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.logic.BeastMath;
import io.github.stanis360.sternweber.logic.BeastRole;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/** Schwebt über seinen Plätzen, lässt Wasser in Tanks regnen und Fische in Kisten. */
final class Whale extends Beast {
    private static final int HEIGHT = 9;
    private static final int WATER_TICKS = 20;

    private int time;
    private int nextFish;

    Whale() {
        super(BeastKind.WHALE);
    }

    @Override
    Gait gait() {
        return Gait.FLOAT;
    }

    @Nullable
    private static IFluidHandler tank(ServerLevel level, BlockPos pos, Direction side) {
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, side);
        return handler != null ? handler : level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
    }

    @Override
    boolean fits(ServerLevel level, BlockPos pos, Direction side, BeastRole role) {
        return role == BeastRole.WORK ? tank(level, pos, side) != null : super.fits(level, pos, side, role);
    }

    /** Zieht langsam Kreise über der Mitte seiner Plätze. */
    @Override
    Vec3 plan(ServerLevel level, LoomBlockEntity loom) {
        if (places().isEmpty()) {
            status = "no_places";
            return null;
        }
        if (!hasWork(level)) {
            status = "waits";
            return null;
        }
        Vec3 middle = Vec3.ZERO;
        double top = loom.getBlockPos().getY();
        for (Place place : places()) {
            middle = middle.add(Vec3.atCenterOf(place.pos()).scale(1.0 / places().size()));
            top = Math.max(top, place.pos().getY());
        }
        double angle = level.getGameTime() * 0.006 + id();
        return new Vec3(middle.x + Math.cos(angle) * 5, top + HEIGHT + Math.sin(angle * 2.3) * 0.8, middle.z + Math.sin(angle) * 5);
    }

    @Override
    boolean arrived(ServerLevel level, LoomBlockEntity loom) {
        return true;
    }

    private boolean hasWork(ServerLevel level) {
        for (Place place : places()) {
            ServerLevel there = place.level(level.getServer());
            if (there == null) {
                continue;
            }
            if (place.role() == BeastRole.GIVE) {
                if (accepts(place.items(level.getServer()), new ItemStack(Items.COD))) {
                    return true;
                }
                continue;
            }
            IFluidHandler tank = tank(there, place.pos(), place.side());
            if (tank != null && tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.SIMULATE) > 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    void always(ServerLevel level, LoomBlockEntity loom) {
        Vec3 from = position();
        if (from == null || !loom.hasLight(BeastMath.cost(level()))) {
            return;
        }
        time++;
        if (time % WATER_TICKS == 0) {
            pour(level, loom, from);
        }
        if (--nextFish <= 0) {
            nextFish = BeastMath.fishTicks(level());
            fish(level, loom, from);
        }
    }

    private void pour(ServerLevel level, LoomBlockEntity loom, Vec3 from) {
        boolean any = false;
        for (Place place : places(BeastRole.WORK)) {
            ServerLevel there = place.level(level.getServer());
            IFluidHandler tank = there == null ? null : tank(there, place.pos(), place.side());
            if (tank != null && tank.fill(new FluidStack(Fluids.WATER, BeastMath.water(level())), IFluidHandler.FluidAction.EXECUTE) > 0) {
                any = true;
                FxPayload.send(level, FxPayload.Kind.BEAM, StarColor.BLUE, StarColor.WHITE, from.add(0, -0.4, 0), onTop(there, place), WATER_TICKS / 2);
            }
        }
        if (any) {
            pay(loom);
        }
    }

    private void fish(ServerLevel level, LoomBlockEntity loom, Vec3 from) {
        List<Place> chests = places(BeastRole.GIVE);
        if (chests.isEmpty()) {
            return;
        }
        Place place = chests.get(level.random.nextInt(chests.size()));
        var items = place.items(level.getServer());
        if (items == null || !accepts(items, new ItemStack(Items.COD))) {
            return;
        }
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, from)
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).create(LootContextParamSets.FISHING);
        for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_FISH).getRandomItems(params)) {
            put(items, stack);
        }
        pay(loom);
        FxPayload.send(level, FxPayload.Kind.STAR, StarColor.BLUE, from.add(0, -0.4, 0), onTop(level, place), 14);
    }
}
