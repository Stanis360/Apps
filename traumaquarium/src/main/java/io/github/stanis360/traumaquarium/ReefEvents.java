package io.github.stanis360.traumaquarium;

import io.github.stanis360.traumaquarium.logic.ReefMath;
import io.github.stanis360.traumaquarium.logic.Species;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Boni, die ohne andere Mods auskommen. Alles hängt an Ereignissen, darum kostet ein Riff fast keine Rechenzeit. */
public final class ReefEvents {
    /** In so vielen Sekunden macht der Honigkarpfen bei einem Punkt Wirkung einmal satt. */
    private static final int MEAL_TICKS = 1200;
    private static final String MEAL = "traumaquarium_meal";

    private record Gift(Species species, Holder<Attribute> attribute, Operation operation) {
        double amount(double effect) {
            return attribute == NeoForgeMod.CREATIVE_FLIGHT ? (effect > 0 ? 1 : 0) : effect;
        }
    }

    private static final List<Gift> GIFTS = List.of(
            new Gift(Species.KIESELBEISSER, Attributes.BLOCK_BREAK_SPEED, Operation.ADD_MULTIPLIED_BASE),
            new Gift(Species.FEDERFLOSSER, Attributes.MOVEMENT_SPEED, Operation.ADD_MULTIPLIED_BASE),
            new Gift(Species.GREIFKRAKE, Attributes.BLOCK_INTERACTION_RANGE, Operation.ADD_VALUE),
            new Gift(Species.GREIFKRAKE, Attributes.ENTITY_INTERACTION_RANGE, Operation.ADD_VALUE),
            new Gift(Species.HERZQUALLE, Attributes.MAX_HEALTH, Operation.ADD_VALUE),
            new Gift(Species.HIMMELSMANTA, NeoForgeMod.CREATIVE_FLIGHT, Operation.ADD_VALUE));

    private ReefEvents() {}

    @SubscribeEvent
    static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            Reefs.forget(level);
        }
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || (player.tickCount + player.getId()) % 20 != 0) {
            return;
        }
        refresh(player);
        double meal = Reefs.bonus(player.level(), player.blockPosition(), Species.HONIGKARPFEN);
        if (meal > 0 && player.getFoodData().needsFood()) {
            double saved = player.getPersistentData().getDouble(MEAL) + meal * 20 / MEAL_TICKS;
            if (saved >= 1) {
                player.getFoodData().eat((int) saved, 0.6f);
                saved -= (int) saved;
            }
            player.getPersistentData().putDouble(MEAL, saved);
        }
    }

    /** Gibt dem Spieler genau die Boni, die an seinem Ort gelten, und nimmt ihm die anderen. */
    public static void refresh(Player player) {
        for (Gift gift : GIFTS) {
            AttributeInstance instance = player.getAttribute(gift.attribute);
            if (instance == null) {
                continue;
            }
            double amount = gift.amount(Reefs.bonus(player.level(), player.blockPosition(), gift.species));
            var id = Traumaquarium.id(gift.species.id());
            AttributeModifier old = instance.getModifier(id);
            if (amount <= 0) {
                if (old != null) {
                    instance.removeModifier(id);
                }
            } else if (old == null || old.amount() != amount) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, gift.operation));
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    @SubscribeEvent
    static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) {
            double bonus = Reefs.bonus(player.level(), player.blockPosition(), Species.FEDERFLOSSER);
            // Schon ein mittlerer Federflosser fängt jeden Sturz ab.
            event.setDamageMultiplier((float) (event.getDamageMultiplier() * Math.max(0, 1 - bonus * 5)));
        }
    }

    /** Wächst eine Pflanze, wächst sie durch den Ährling gleich noch ein Stück. */
    @SubscribeEvent
    static void crop(CropGrowEvent.Post event) {
        if (!(event.getLevel() instanceof Level level) || level.isClientSide) {
            return;
        }
        double bonus = Reefs.bonus(level, event.getPos(), Species.AEHRLING);
        int extra = bonus <= 0 ? 0 : ReefMath.roundRandomly(bonus, level.random.nextDouble());
        if (extra == 0) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        IntegerProperty age = age(state);
        if (age != null && state.is(event.getState().getBlock())) {
            int max = age.getPossibleValues().stream().mapToInt(i -> i).max().orElse(0);
            int now = state.getValue(age);
            if (now < max) {
                level.setBlock(pos, state.setValue(age, Math.min(max, now + extra)), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static IntegerProperty age(BlockState state) {
        for (IntegerProperty property : new IntegerProperty[] {BlockStateProperties.AGE_7, BlockStateProperties.AGE_3, BlockStateProperties.AGE_2,
                BlockStateProperties.AGE_15, BlockStateProperties.AGE_5, BlockStateProperties.AGE_4, BlockStateProperties.AGE_1, BlockStateProperties.AGE_25}) {
            if (state.hasProperty(property)) {
                return property;
            }
        }
        return null;
    }

    @SubscribeEvent
    static void spawn(FinalizeSpawnEvent event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && event.getEntity().getType().getCategory() == MobCategory.MONSTER) {
            Level level = event.getEntity().level();
            double bonus = Reefs.bonus(level, event.getEntity().blockPosition(), Species.LATERNENFISCH);
            if (bonus > 0 && level.random.nextDouble() < bonus) {
                event.setSpawnCancelled(true);
            }
        }
    }

    @SubscribeEvent
    static void mobExperience(LivingExperienceDropEvent event) {
        event.setDroppedExperience(more(event.getEntity().level(), event.getEntity().blockPosition(), event.getDroppedExperience()));
    }

    private static int more(Level level, BlockPos pos, int experience) {
        double bonus = experience <= 0 ? 0 : Reefs.bonus(level, pos, Species.LAPISBARSCH);
        return bonus <= 0 ? experience : ReefMath.roundRandomly(experience * (1 + bonus), level.random.nextDouble());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void mobLoot(LivingDropsEvent event) {
        Level level = event.getEntity().level();
        if (event.getEntity() instanceof Player || !(event.getSource().getEntity() instanceof Player)) {
            return;
        }
        double bonus = Reefs.bonus(level, event.getEntity().blockPosition(), Species.SCHATTENAAL);
        if (bonus <= 0) {
            return;
        }
        for (ItemEntity drop : List.copyOf(event.getDrops())) {
            ItemStack stack = drop.getItem();
            // Ausrüstung bleibt einzeln.
            int extra = stack.getMaxStackSize() == 1 ? 0 : ReefMath.roundRandomly(stack.getCount() * bonus, level.random.nextDouble());
            if (extra > 0) {
                event.getDrops().add(new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), stack.copyWithCount(Math.min(extra, stack.getMaxStackSize()))));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    static void blockLoot(BlockDropsEvent event) {
        event.setDroppedExperience(more(event.getLevel(), event.getPos(), event.getDroppedExperience()));
        if (!(event.getBreaker() instanceof Player) || !event.getState().is(Tags.Blocks.ORES)) {
            return;
        }
        double bonus = Reefs.bonus(event.getLevel(), event.getPos(), Species.GLUECKSKROETE);
        if (bonus <= 0) {
            return;
        }
        List<ItemEntity> more = new ArrayList<>();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            // Mit Behutsamkeit fällt das Erz selbst heraus. Das darf sich nicht verdoppeln, sonst könnte man es endlos setzen und abbauen.
            int extra = stack.getItem() instanceof BlockItem ? 0 : ReefMath.roundRandomly(stack.getCount() * bonus, event.getLevel().random.nextDouble());
            if (extra > 0) {
                more.add(new ItemEntity(event.getLevel(), drop.getX(), drop.getY(), drop.getZ(), stack.copyWithCount(Math.min(extra, stack.getMaxStackSize()))));
            }
        }
        event.getDrops().addAll(more);
    }
}
