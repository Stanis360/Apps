package io.github.stanis360.wetterwerkstatt.world;

import io.github.stanis360.wetterwerkstatt.Wetterwerkstatt;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import io.github.stanis360.wetterwerkstatt.logic.WeatherMath;
import io.github.stanis360.wetterwerkstatt.net.CellsPayload;
import io.github.stanis360.wetterwerkstatt.net.Send;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = Wetterwerkstatt.ID)
final class WeatherEvents {
    private WeatherEvents() {}

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.tickRateManager().runsNormally()) {
            WeatherMap.of(level).tick(level);
        }
    }

    private static void send(Player player) {
        if (player instanceof ServerPlayer target) {
            Send.to(target, new CellsPayload(List.copyOf(WeatherMap.of(target.serverLevel()).cells())));
        }
    }

    @SubscribeEvent
    static void login(PlayerEvent.PlayerLoggedInEvent event) {
        send(event.getEntity());
    }

    @SubscribeEvent
    static void travel(PlayerEvent.PlayerChangedDimensionEvent event) {
        send(event.getEntity());
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        send(event.getEntity());
    }

    /** Nebel: Es entstehen keine Monster von selbst. Der Geistersturm lockt sie dagegen an. */
    @SubscribeEvent
    static void spawn(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && event.getEntity() instanceof Enemy) {
            WeatherCell cell = Weathers.at(event.getLevel().getLevel(), event.getEntity().blockPosition());
            if (cell != null && cell.weather().contains(Weather.FOG) && !cell.weather().contains(Weather.GHOST)) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        }
    }

    /** Nebel: Monster sehen dich nicht, solange du sie nicht angreifst. */
    @SubscribeEvent
    static void target(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && event.getEntity() instanceof Mob mob && mob instanceof Enemy
                && !mob.getType().is(Tags.EntityTypes.BOSSES) && mob.getLastHurtByMob() != player) {
            WeatherCell cell = Weathers.at(mob.level(), mob.blockPosition());
            if (cell != null && cell.weather().contains(Weather.FOG)) {
                event.setCanceled(true);
            }
        }
    }

    /** Wind: Er fängt Stürze ab. */
    @SubscribeEvent
    static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            WeatherCell cell = Weathers.at(player.level(), player.blockPosition());
            if (cell != null && cell.weather().contains(Weather.WIND)) {
                event.setDamageMultiplier(0);
            }
        }
    }

    /** Regenbogen verdoppelt Funde, Gluthitze schmilzt sie. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void drops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();
        WeatherCell cell = event.getBreaker() instanceof Player ? Weathers.at(level, event.getPos()) : null;
        if (cell == null) {
            return;
        }
        BlockState state = event.getState();
        if (cell.weather().contains(Weather.RAINBOW) && lucky(state)) {
            List<ItemEntity> extra = new ArrayList<>();
            for (ItemEntity drop : event.getDrops()) {
                ItemStack stack = drop.getItem();
                // Erz, das als Block herauskommt, ließe sich sonst immer wieder hinstellen und verdoppeln.
                boolean sameBlock = state.is(Tags.Blocks.ORES) && stack.getItem() instanceof BlockItem;
                if (!sameBlock && level.random.nextDouble() < WeatherMath.luckyChance(cell.grade())) {
                    extra.add(copy(level, drop, stack.copy()));
                }
            }
            event.getDrops().addAll(extra);
        }
        if (cell.weather().contains(Weather.EMBER)) {
            for (ItemEntity drop : event.getDrops()) {
                drop.setItem(smelt(level, drop.getItem()));
            }
        }
    }

    private static boolean lucky(BlockState state) {
        return state.is(Tags.Blocks.ORES) || state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    private static ItemEntity copy(ServerLevel level, ItemEntity from, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, from.getX(), from.getY(), from.getZ(), stack);
        item.setDefaultPickUpDelay();
        return item;
    }

    private static ItemStack smelt(ServerLevel level, ItemStack stack) {
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<RecipeHolder<SmeltingRecipe>> recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
        ItemStack result = recipe.map(r -> r.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        return result.isEmpty() ? stack : result.copyWithCount(Math.min(result.getMaxStackSize(), result.getCount() * stack.getCount()));
    }

    /** Geistersturm: Monster lassen mehr fallen. */
    @SubscribeEvent(priority = EventPriority.LOW)
    static void loot(LivingDropsEvent event) {
        WeatherCell cell = ghost(event.getEntity() instanceof Mob mob ? mob : null);
        if (cell == null || !event.isRecentlyHit() || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        List<ItemEntity> extra = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            // Getragene Ausrüstung bleibt einmalig.
            if (drop.getItem().getMaxStackSize() > 1 && level.random.nextDouble() < WeatherMath.ghostChance(cell.grade())) {
                extra.add(copy(level, drop, drop.getItem().copy()));
            }
        }
        event.getDrops().addAll(extra);
    }

    @SubscribeEvent
    static void experience(LivingExperienceDropEvent event) {
        if (ghost(event.getEntity() instanceof Mob mob ? mob : null) != null) {
            event.setDroppedExperience(event.getDroppedExperience() * 2);
        }
    }

    private static WeatherCell ghost(Mob mob) {
        if (!(mob instanceof Enemy) || mob.getType().is(Tags.EntityTypes.BOSSES)) {
            return null;
        }
        WeatherCell cell = Weathers.at(mob.level(), mob.blockPosition());
        return cell != null && cell.weather().contains(Weather.GHOST) ? cell : null;
    }
}
