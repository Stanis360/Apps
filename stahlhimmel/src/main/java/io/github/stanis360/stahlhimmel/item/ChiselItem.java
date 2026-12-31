package io.github.stanis360.stahlhimmel.item;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import io.github.stanis360.stahlhimmel.Stahlhimmel;

/** Der Anfang ohne Strom: klopft aus Bruchstein die ersten Erzkrümel. Was herausfällt, steht in der Beutetabelle chisel. */
public final class ChiselItem extends HintItem {
    private static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, Stahlhimmel.id("chisel"));

    public ChiselItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        if (!context.getLevel().getBlockState(pos).is(Blocks.COBBLESTONE)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos.getCenter()).create(LootContextParamSets.CHEST);
            List<ItemStack> finds = level.getServer().reloadableRegistries().getLootTable(FINDS).getRandomItems(params);
            level.levelEvent(2001, pos, Block.getId(Blocks.COBBLESTONE.defaultBlockState()));
            level.removeBlock(pos, false);
            finds.forEach(stack -> Block.popResource(level, pos, stack));
            level.playSound(null, pos, SoundEvents.CHISELED_BOOKSHELF_BREAK, SoundSource.BLOCKS, 0.6f, 1.4f);
            if (context.getPlayer() != null) {
                context.getItemInHand().hurtAndBreak(1, context.getPlayer(), LivingEntity.getSlotForHand(context.getHand()));
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
