package io.github.stanis360.beutegolem.block;

import io.github.stanis360.beutegolem.data.Area;
import io.github.stanis360.beutegolem.item.Rune;
import io.github.stanis360.beutegolem.logic.GolemMath;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * Werte des Golems aus Stufe, Körper, Runen und der echten Ausrüstung samt allem, was andere Mods daran hängen.
 * {@code damage} ist noch ohne den Faktor {@code strength}, weil dazwischen die Verzauberungen der Waffe kommen.
 */
public record GearStats(double health, double damage, double strength, double speed, double armor, double toughness,
                        boolean ranged, boolean shield, boolean totem, Set<Area.Hazard> safeFrom) {
    private static final double UNARMED_SPEED = 1.2;

    /** Teile kurz vor dem Zerbrechen wirken nicht mehr, dafür gehen sie auch nie kaputt. */
    public static boolean worn(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
    }

    static GearStats of(Map<EquipmentSlot, ItemStack> gear, int level, int body, ToIntFunction<Rune> runes) {
        ItemStack weapon = gear.getOrDefault(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        ItemStack offhand = gear.getOrDefault(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        double strength = GolemMath.bodyFactor(body) * GolemMath.wrath(runes.applyAsInt(Rune.WRATH));
        double damage = value(gear, Attributes.ATTACK_DAMAGE, GolemMath.baseDamage(level));
        double speed = value(gear, Attributes.ATTACK_SPEED, 4);
        boolean ranged = weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem;
        if (ranged) {
            damage += (weapon.getItem() instanceof CrossbowItem ? 8 : 6) + 1.5 * powerLevel(weapon);
            speed = weapon.getItem() instanceof CrossbowItem ? 0.9 : 1.1;
        } else if (speed >= 4) {
            // Ohne Waffe schlägt ein Spieler sehr schnell, ein Golem aus Stein nicht.
            speed = UNARMED_SPEED + speed - 4;
        }
        double health = value(gear, Attributes.MAX_HEALTH, GolemMath.baseHealth(level)) * GolemMath.bodyFactor(body) * GolemMath.bulwark(runes.applyAsInt(Rune.BULWARK));
        Set<Area.Hazard> safe = EnumSet.of(Area.Hazard.NONE);
        for (Area.Hazard hazard : Area.Hazard.values()) {
            if (runes.applyAsInt(Rune.WARD) > 0 || gear.values().stream().anyMatch(s -> helpsAgainst(s, hazard))) {
                safe.add(hazard);
            }
        }
        return new GearStats(health, damage, strength, speed, value(gear, Attributes.ARMOR, 0), value(gear, Attributes.ARMOR_TOUGHNESS, 0),
                ranged, offhand.canPerformAction(ItemAbilities.SHIELD_BLOCK), offhand.is(Items.TOTEM_OF_UNDYING), safe);
    }

    public static boolean helpsAgainst(ItemStack stack, Area.Hazard hazard) {
        return stack.is(hazard.items) || EnchantmentHelper.hasTag(stack, hazard.enchantments);
    }

    private static int powerLevel(ItemStack weapon) {
        for (var entry : EnchantmentHelper.getEnchantmentsForCrafting(weapon).entrySet()) {
            if (entry.getKey().is(Enchantments.POWER)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }

    /** Rechnet wie Minecraft: erst addieren, dann die beiden Arten von Prozenten. */
    private static double value(Map<EquipmentSlot, ItemStack> gear, Holder<Attribute> attribute, double base) {
        double[] sum = {base, 1, 1};
        gear.forEach((slot, stack) -> stack.forEachModifier(slot, (holder, modifier) -> {
            if (holder.is(attribute)) {
                if (modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                    sum[0] += modifier.amount();
                } else if (modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
                    sum[1] += modifier.amount();
                } else {
                    sum[2] *= 1 + modifier.amount();
                }
            }
        }));
        return Math.max(0, sum[0] * sum[1] * sum[2]);
    }
}
