package io.github.stanis360.schwarzesloch.item;

import io.github.stanis360.schwarzesloch.ModContent;
import io.github.stanis360.schwarzesloch.logic.HoleMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Der eingefangene Schatten eines Mobs. */
public final class ShadowItem extends Item {
    private static final int BAR_COLOR = 0xFFB36B;

    public ShadowItem(Properties properties) {
        super(properties);
    }

    public static ItemStack of(ResourceLocation mob, long kills) {
        ItemStack stack = ModContent.SHADOW.toStack();
        stack.set(ModContent.SHADOW_DATA, new ShadowData(mob, kills));
        return stack;
    }

    @Nullable
    public static ShadowData data(ItemStack stack) {
        return stack.get(ModContent.SHADOW_DATA);
    }

    /** Leben laut Grundwerten der Art, ohne dass dafür ein Mob entstehen muss. */
    @SuppressWarnings("unchecked")
    public static double maxHealth(EntityType<?> type) {
        return DefaultAttributes.hasSupplier(type) ? DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type).getValue(Attributes.MAX_HEALTH) : 20;
    }

    public static int stageFor(ShadowData data) {
        return data.type().map(type -> HoleMath.stageFor(maxHealth(type))).orElse(HoleMath.MAX_STAGE);
    }

    public static Component mobName(ResourceLocation mob) {
        return Component.translatable(mob.toLanguageKey("entity"));
    }

    @Override
    public Component getName(ItemStack stack) {
        ShadowData data = data(stack);
        return data == null ? super.getName(stack) : Component.translatable(getDescriptionId() + ".of", mobName(data.mob()));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        ShadowData data = data(stack);
        return data != null && data.kills() > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        ShadowData data = data(stack);
        return data == null ? 0 : Math.round(13 * data.progress());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    /** Sonst wackelt der Gegenstand bei jeder neuen Zahl in der Hand. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        ShadowData data = data(stack);
        if (data == null) {
            return;
        }
        String key = "tooltip.schwarzesloch.shadow.";
        lines.add(Component.translatable(key + "level", data.level(), HoleMath.MAX_LEVEL).withStyle(ChatFormatting.GOLD));
        lines.add(data.level() == HoleMath.MAX_LEVEL
                ? Component.translatable(key + "full", data.kills()).withStyle(ChatFormatting.GRAY)
                : Component.translatable(key + "kills", data.kills(), HoleMath.killsForLevel(data.level() + 1)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(key + "stage", Component.translatable("gui.schwarzesloch.stage." + stageFor(data))).withStyle(ChatFormatting.DARK_GRAY));
    }
}
