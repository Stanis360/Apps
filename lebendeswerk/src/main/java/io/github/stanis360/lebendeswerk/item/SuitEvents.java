package io.github.stanis360.lebendeswerk.item;

import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.logic.Graft;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Was die Module bewirken. */
public final class SuitEvents {
    private static final EquipmentSlot[] SUIT = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private SuitEvents() {}

    public static void register(IEventBus bus) {
        bus.addListener(SuitEvents::attributes);
        bus.addListener(SuitEvents::tick);
        bus.addListener(SuitEvents::hurt);
        bus.addListener(SuitEvents::fall);
    }

    // ---------------------------------------------------------------- Werte

    private static void attributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!Living.is(stack)) {
            return;
        }
        switch (Living.part(stack)) {
            case CHEST -> add(event, NeoForgeMod.CREATIVE_FLIGHT, "flight", Living.level(stack, Graft.FLIGHT), Operation.ADD_VALUE, EquipmentSlotGroup.CHEST);
            case LEGS -> {
                int stride = Living.level(stack, Graft.STRIDE);
                add(event, Attributes.MOVEMENT_SPEED, "stride", 0.25 * stride, Operation.ADD_MULTIPLIED_BASE, EquipmentSlotGroup.LEGS);
                add(event, NeoForgeMod.SWIM_SPEED, "stride", 0.5 * stride, Operation.ADD_MULTIPLIED_BASE, EquipmentSlotGroup.LEGS);
                add(event, Attributes.STEP_HEIGHT, "stride", stride > 0 ? 0.5 : 0, Operation.ADD_VALUE, EquipmentSlotGroup.LEGS);
            }
            case FEET -> add(event, Attributes.JUMP_STRENGTH, "jump", 0.12 * Living.level(stack, Graft.JUMP), Operation.ADD_VALUE, EquipmentSlotGroup.FEET);
            default -> { }
        }
    }

    private static void add(ItemAttributeModifierEvent event, Holder<Attribute> attribute, String name, double value, Operation operation, EquipmentSlotGroup slot) {
        if (value > 0) {
            event.addModifier(attribute, new AttributeModifier(Lebendeswerk.id(name), value, operation), slot);
        }
    }

    // ---------------------------------------------------------------- Jede Sekunde

    private static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || player.isDeadOrDying()) {
            return;
        }
        if (player.tickCount % 5 == 0 && !player.isShiftKeyDown() && Living.level(player.getItemBySlot(EquipmentSlot.FEET), Graft.MAGNET) > 0) {
            pull(player);
        }
        if (player.tickCount % 20 != 0) {
            return;
        }
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (Living.level(head, Graft.SIGHT) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
            Living.drain(head, Graft.COST_SIGHT, player);
        } else if (Living.is(head) && Living.installed(head, Graft.SIGHT) > 0) {
            MobEffectInstance sight = player.getEffect(MobEffects.NIGHT_VISION);
            // Nur die eigene Nachtsicht beenden, keinen Trank.
            if (sight != null && sight.isAmbient() && sight.getDuration() <= 260) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
        if (Living.level(head, Graft.BREATH) > 0 && player.getAirSupply() < player.getMaxAirSupply()) {
            player.setAirSupply(player.getMaxAirSupply());
            Living.drain(head, Graft.COST_SIGHT, player);
        }
        if (Living.level(head, Graft.FEED) > 0 && player.getFoodData().needsFood()) {
            player.getFoodData().eat(1, 1);
            Living.drain(head, Graft.COST_FOOD, player);
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        int heal = Living.level(chest, Graft.HEAL);
        if (heal > 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(heal);
            Living.drain(chest, (long) heal * Graft.COST_HEAL, player);
        }
        if (Living.level(chest, Graft.FLIGHT) > 0 && player.getAbilities().flying) {
            Living.drain(chest, Graft.COST_FLIGHT, player);
        }
        boolean whole = true;
        for (EquipmentSlot slot : SUIT) {
            whole &= player.getItemBySlot(slot).getItem() instanceof SuitItem;
        }
        if (whole) {
            var advancement = player.server.getAdvancements().get(Lebendeswerk.id("suit"));
            if (advancement != null) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    /** Zieht Gegenstände und Erfahrung heran. Was andere Mods festhalten, bleibt liegen. */
    private static void pull(ServerPlayer player) {
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(Graft.MAGNET_RANGE), e -> e instanceof ExperienceOrb
                || e instanceof ItemEntity item && !item.hasPickUpDelay() && !item.getPersistentData().getBoolean("PreventRemoteMovement"))) {
            entity.setPos(player.getX(), player.getY() + 0.2, player.getZ());
        }
    }

    // ---------------------------------------------------------------- Schutz

    private static void hurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        List<ItemStack> worn = new ArrayList<>();
        int levels = 0;
        for (EquipmentSlot slot : SUIT) {
            ItemStack stack = player.getItemBySlot(slot);
            int level = Living.level(stack, Graft.SHIELD);
            if (level > 0) {
                worn.add(stack);
                levels += level;
            }
        }
        if (worn.isEmpty()) {
            return;
        }
        float kept = event.getNewDamage() * Graft.shield(levels);
        event.setNewDamage(event.getNewDamage() - kept);
        for (ItemStack stack : worn) {
            Living.drain(stack, (long) Math.ceil((double) kept * Graft.COST_HURT / worn.size()), player);
        }
    }

    private static void fall(LivingFallEvent event) {
        ItemStack boots = event.getEntity().getItemBySlot(EquipmentSlot.FEET);
        if (Living.level(boots, Graft.SOFT) > 0) {
            event.setDamageMultiplier(0);
        } else if (Living.level(boots, Graft.JUMP) > 0) {
            // Wer höher springt, soll sich dabei nicht wehtun.
            event.setDistance(event.getDistance() - 3 * Living.level(boots, Graft.JUMP));
        }
    }
}
