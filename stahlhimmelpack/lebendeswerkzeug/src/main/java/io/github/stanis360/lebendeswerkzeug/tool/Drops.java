package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Was mit abgebauten Blöcken und Mob-Beute passiert: schmelzen, verdoppeln, nach Hause schicken, einsammeln. */
public final class Drops {
    /** Was aus {@link Content#CRUMBLY} zusätzlich fällt. Die Tabelle bringt das Pack mit. */
    private static final ResourceKey<LootTable> CRUMBS = ResourceKey.create(Registries.LOOT_TABLE, LebendesWerkzeug.id("crumbs"));
    /** Chance je Stufe des Erz-Talents. */
    private static final float[] CRUMB_CHANCE = {0.08f, 0.15f, 0.25f, 0.35f};

    private Drops() {}

    public static void onBlock(BlockDropsEvent event) {
        if (!Life.is(event.getTool()) || !(event.getBreaker() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Life life = Life.of(event.getTool());
        List<ItemStack> stacks = new ArrayList<>();
        event.getDrops().forEach(drop -> stacks.add(drop.getItem()));
        if (event.getState().is(Content.CRUMBLY)) {
            crumbs(event, player, life, stacks);
        }
        List<ItemStack> rest = handle(event.getLevel(), player, life, event.getState(), stacks);
        event.getDrops().clear();
        var at = event.getPos().getCenter();
        for (ItemStack stack : rest) {
            ItemEntity entity = new ItemEntity(event.getLevel(), at.x, at.y - 0.2, at.z, stack);
            entity.setDefaultPickUpDelay();
            event.getDrops().add(entity);
        }
        if (life.uses(Trait.MAGNET) && event.getDroppedExperience() > 0) {
            player.giveExperiencePoints(event.getDroppedExperience());
            event.setDroppedExperience(0);
        }
    }

    /** Himmelsinseln haben kein Erz. Dort übt sich das Erz-Talent an den Krümeln im Bruchstein. */
    private static void crumbs(BlockDropsEvent event, ServerPlayer player, Life life, List<ItemStack> stacks) {
        ServerLevel level = event.getLevel();
        int skill = life.isOff(Talent.ORE.ordinal()) ? 0 : life.level(Talent.ORE);
        if (life.hungry() || level.random.nextFloat() >= CRUMB_CHANCE[skill]) {
            return;
        }
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, event.getPos().getCenter()).create(LootContextParamSets.CHEST);
        List<ItemStack> found = level.getServer().reloadableRegistries().getLootTable(CRUMBS).getRandomItems(params);
        if (!found.isEmpty()) {
            for (ItemStack stack : found) {
                stacks.add(life.uses(Trait.DOUBLE) ? stack.copyWithCount(stack.getCount() * 2) : stack);
            }
            // Das Ereignis trägt nur eine Kopie des Werkzeugs.
            if (Life.is(player.getMainHandItem())) {
                Growth.use(player.getMainHandItem(), player, Talent.ORE, 1, 0);
            }
        }
    }

    public static void onKill(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player || !(event.getSource().getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer
                || event.getSource().getDirectEntity() != player || !Life.is(player.getMainHandItem())) {
            return;
        }
        Life life = Life.of(player.getMainHandItem());
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            stacks.add(drop.getItem());
            if (life.uses(Trait.SOUL)) {
                stacks.add(drop.getItem().copy());
            }
        }
        event.getDrops().clear();
        for (ItemStack stack : deliver(player, life, stacks)) {
            event.getDrops().add(new ItemEntity(player.level(), event.getEntity().getX(), event.getEntity().getY(), event.getEntity().getZ(), stack));
        }
    }

    /** Gibt zurück, was am Boden landen soll. */
    static List<ItemStack> handle(ServerLevel level, ServerPlayer player, Life life, BlockState state, List<ItemStack> stacks) {
        Digging.keepSapling(player, stacks);
        List<ItemStack> out = treat(level, life, state, stacks);
        return deliver(player, life, out);
    }

    /** Schmelzen und verdoppeln. Gilt auch für Ableger. */
    public static List<ItemStack> treat(ServerLevel level, Life life, BlockState state, List<ItemStack> stacks) {
        List<ItemStack> out = new ArrayList<>();
        boolean twice = life.uses(Trait.DOUBLE) && state.is(Tags.Blocks.ORES);
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            if (twice && !stack.is(state.getBlock().asItem())) {
                stack = stack.copyWithCount(stack.getCount() * 2);
            }
            out.addAll(split(life.uses(Trait.SMELT) && !state.is(BlockTags.LOGS) && !stack.is(ItemTags.SAPLINGS) ? smelted(level, stack) : stack));
        }
        return out;
    }

    private static List<ItemStack> split(ItemStack stack) {
        List<ItemStack> out = new ArrayList<>();
        while (!stack.isEmpty()) {
            out.add(stack.split(stack.getMaxStackSize()));
        }
        return out;
    }

    static ItemStack smelted(ServerLevel level, ItemStack stack) {
        var input = new SingleRecipeInput(stack);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).map(recipe -> {
            ItemStack result = recipe.value().assemble(input, level.registryAccess());
            return result.isEmpty() ? stack : result.copyWithCount(result.getCount() * stack.getCount());
        }).orElse(stack);
    }

    static List<ItemStack> deliver(ServerPlayer player, Life life, List<ItemStack> stacks) {
        List<ItemStack> out = new ArrayList<>(stacks);
        if (life.uses(Trait.HOME) && life.home().isPresent()) {
            IItemHandler chest = home(player, life.home().get());
            if (chest != null) {
                boolean sent = false;
                for (int i = 0; i < out.size(); i++) {
                    ItemStack rest = ItemHandlerHelper.insertItemStacked(chest, out.get(i), false);
                    sent |= rest.getCount() < out.get(i).getCount();
                    out.set(i, rest);
                }
                if (sent) {
                    Goals.give(player, "sent_home");
                }
            }
        }
        if (life.uses(Trait.MAGNET)) {
            boolean got = false;
            for (ItemStack stack : out) {
                int before = stack.getCount();
                player.getInventory().add(stack);
                got |= stack.getCount() < before;
            }
            if (got) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.15f, 1.6f);
            }
        }
        out.removeIf(ItemStack::isEmpty);
        return out;
    }

    /** Das Lager, an das das Werkzeug alles schickt. Ist es nicht geladen, bleibt die Beute hier. */
    @org.jetbrains.annotations.Nullable
    static IItemHandler home(ServerPlayer player, GlobalPos where) {
        ServerLevel level = player.server.getLevel(where.dimension());
        if (level == null || !level.isLoaded(where.pos())) {
            return null;
        }
        return handler(level, where.pos());
    }

    @org.jetbrains.annotations.Nullable
    static IItemHandler handler(ServerLevel level, net.minecraft.core.BlockPos pos) {
        IItemHandler found = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        for (Direction side : Direction.values()) {
            if (found == null) {
                found = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
            }
        }
        return found;
    }

    static void puff(ServerLevel level, net.minecraft.core.BlockPos pos) {
        var c = pos.getCenter();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y, c.z, 8, 0.5, 0.5, 0.5, 0);
    }
}
