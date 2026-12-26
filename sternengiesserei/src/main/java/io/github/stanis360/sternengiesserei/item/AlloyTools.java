package io.github.stanis360.sternengiesserei.item;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.logic.Metal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.SimpleTier;

/** Gegossenes Werkzeug. Was jede Legierung kann, steht in {@link Gifts}. */
public final class AlloyTools {
    /** Alle vier Werkzeuge haben eine Legierung. */
    public interface Alloyed {
        Metal metal();
    }

    private AlloyTools() {}

    static Tier tier(Metal metal) {
        return switch (metal) {
            case EMBER_COPPER -> new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 600, 7, 2.5f, 16, () -> Ingredient.of(Content.INGOTS.get(metal)));
            case STAR_STEEL -> new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1800, 9.5f, 3.5f, 18, () -> Ingredient.of(Content.INGOTS.get(metal)));
            case COMET_GOLD -> new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2600, 13, 4.5f, 26, () -> Ingredient.of(Content.INGOTS.get(metal)));
            case NOVA -> new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4000, 18, 7, 24, () -> Ingredient.of(Content.INGOTS.get(metal)));
            case MOON_SILVER -> new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 5000, 60, 7, 26, () -> Ingredient.of(Content.INGOTS.get(metal)));
            case LIGHTNING_GOLD -> new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 6000, 25, 10, 30, () -> Ingredient.of(Content.INGOTS.get(metal)));
            default -> new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 9000, 45, 18, 30, () -> Ingredient.of(Content.INGOTS.get(metal)));
        };
    }

    private static Item.Properties properties(Metal metal, Item.Properties properties) {
        return metal == Metal.NOVA || metal.stellar() ? properties.fireResistant().component(DataComponents.UNBREAKABLE, new Unbreakable(true)) : properties;
    }

    private static void describe(Metal metal, boolean sword, List<Component> lines) {
        String key = "tooltip.sternengiesserei.gift." + metal.id() + (sword ? ".sword" : "");
        lines.add(Component.translatable(key).withStyle(ChatFormatting.GOLD));
    }

    public static final class Pickaxe extends PickaxeItem implements Alloyed {
        private final Metal metal;

        public Pickaxe(Metal metal, Properties p) {
            super(tier(metal), properties(metal, p).attributes(createAttributes(tier(metal), 1, -2.8f)));
            this.metal = metal;
        }

        @Override
        public Metal metal() {
            return metal;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
            Gifts.mend(metal, stack, level, holder);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            describe(metal, false, lines);
        }
    }

    public static final class Axe extends AxeItem implements Alloyed {
        private final Metal metal;

        public Axe(Metal metal, Properties p) {
            super(tier(metal), properties(metal, p).attributes(createAttributes(tier(metal), 5.5f, -3)));
            this.metal = metal;
        }

        @Override
        public Metal metal() {
            return metal;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
            Gifts.mend(metal, stack, level, holder);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            describe(metal, false, lines);
        }
    }

    public static final class Shovel extends ShovelItem implements Alloyed {
        private final Metal metal;

        public Shovel(Metal metal, Properties p) {
            super(tier(metal), properties(metal, p).attributes(createAttributes(tier(metal), 1.5f, -3)));
            this.metal = metal;
        }

        @Override
        public Metal metal() {
            return metal;
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
            Gifts.mend(metal, stack, level, holder);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            describe(metal, false, lines);
        }
    }

    public static final class Sword extends SwordItem implements Alloyed {
        private final Metal metal;

        public Sword(Metal metal, Properties p) {
            super(tier(metal), properties(metal, p).attributes(createAttributes(tier(metal), 3, metal == Metal.MOON_SILVER ? -1 : -2.4f)));
            this.metal = metal;
        }

        @Override
        public Metal metal() {
            return metal;
        }

        @Override
        public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
            return Gifts.nightBonus(metal, target.level()) + Gifts.voidBonus(metal, target);
        }

        @Override
        public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            super.postHurtEnemy(stack, target, attacker);
            Gifts.strike(metal, target, attacker);
        }

        @Override
        public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
            Gifts.mend(metal, stack, level, holder);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            describe(metal, true, lines);
        }
    }
}
