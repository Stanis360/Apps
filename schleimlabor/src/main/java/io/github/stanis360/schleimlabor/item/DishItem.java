package io.github.stanis360.schleimlabor.item;

import io.github.stanis360.schleimlabor.Awards;
import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.logic.Species;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** Die leere Petrischale. Ein Klick auf Wasser, Holz, Stein, Erde oder Lava nimmt eine Probe. */
public final class DishItem extends Item {
    public DishItem(Properties properties) {
        super(properties);
    }

    @Nullable
    private static Species find(BlockState state) {
        for (var entry : Content.SAMPLED.entrySet()) {
            if (state.is(entry.getValue())) {
                return entry.getKey();
            }
        }
        return null;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        // Wasser vor dem Block geht vor, sonst bekäme man am Teichgrund immer nur Erde.
        Species species = liquid(context.getLevel(), player);
        if (species == null) {
            species = find(context.getLevel().getBlockState(context.getClickedPos()));
        }
        return species == null ? InteractionResult.PASS : collect(context.getLevel(), player, context.getItemInHand(), species);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Species species = liquid(level, player);
        return species == null ? InteractionResultHolder.pass(stack) : new InteractionResultHolder<>(collect(level, player, stack, species), player.getItemInHand(hand));
    }

    @Nullable
    private static Species liquid(Level level, Player player) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        FluidState fluid = level.getFluidState(hit.getBlockPos());
        return fluid.is(FluidTags.WATER) ? Species.WATER : fluid.is(FluidTags.LAVA) ? Species.EMBER : null;
    }

    private static InteractionResult collect(Level level, Player player, ItemStack stack, Species species) {
        if (!level.isClientSide) {
            stack.consume(1, player);
            ItemStack sample = new ItemStack(Content.SAMPLES.get(species).get());
            if (!player.getInventory().add(sample)) {
                player.drop(sample, false);
            }
            level.playSound(null, player.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1, 1.2f);
            if (player instanceof ServerPlayer serverPlayer) {
                Awards.give(serverPlayer, "sample");
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.schleimlabor.petri_dish.hint").withStyle(ChatFormatting.GRAY));
    }
}
