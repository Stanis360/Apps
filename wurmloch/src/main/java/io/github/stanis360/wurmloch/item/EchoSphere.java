package io.github.stanis360.wurmloch.item;

import io.github.stanis360.wurmloch.ModContent;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Fängt mit einem Rechtsklick ein Tier oder Monster für das Beuteloch. */
public final class EchoSphere extends HintItem {
    public EchoSphere(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        boolean owned = target instanceof TamableAnimal pet && pet.isTame();
        if (stack.has(ModContent.CAUGHT.get()) || target instanceof Player || owned || target.hasCustomName() || target.getType().is(Tags.EntityTypes.BOSSES)
                || target.getType().is(Tags.EntityTypes.CAPTURING_NOT_SUPPORTED) || !target.isAlive()) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide) {
            ItemStack caught = new ItemStack(this);
            caught.set(ModContent.CAUGHT.get(), BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()));
            target.discard();
            // Im Kreativmodus reicht der Klick eine Kopie der Hand herein, deshalb zählt die Hand selbst.
            player.getItemInHand(hand).consume(1, player);
            ItemHandlerHelper.giveItemToPlayer(player, caught);
            player.playNotifySound(SoundEvents.ENDER_EYE_LAUNCH, player.getSoundSource(), 0.7f, 1.2f);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public Component getName(ItemStack stack) {
        ResourceLocation id = stack.get(ModContent.CAUGHT.get());
        return id == null ? super.getName(stack)
                : Component.translatable("item.wurmloch.echo_sphere.filled", BuiltInRegistries.ENTITY_TYPE.get(id).getDescription());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModContent.CAUGHT.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + (stack.has(ModContent.CAUGHT.get()) ? ".filled.hint" : ".hint")).withStyle(ChatFormatting.GRAY));
    }
}
