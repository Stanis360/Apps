package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** Pflanzen und Tiere leben hinter dem Loch. Auf der Insel steht nur die Maschine, das spart Platz und Ruckler. */
final class Growers {
    private static final int[] COUNT = {1, 2, 4, 16, 48, 128, 512};
    private static final int[] TICKS = {200, 160, 120, 100, 80, 60, 40};

    private Growers() {}

    private abstract static class Grower extends Machine {
        Grower(Kind kind, BlockPos pos, BlockState state) {
            super(kind, pos, state);
        }

        abstract void harvest(ItemStack template, int count, List<ItemStack> out);

        @Override
        protected Status work() {
            int filled = 0;
            for (int slot = 0; slot < kind.inputs; slot++) {
                filled += items.getStackInSlot(slot).isEmpty() ? 0 : 1;
            }
            if (filled == 0) {
                return Status.NEED;
            }
            int power = kind.perTick(tier);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(TICKS[tier - 1], power)) {
                List<ItemStack> out = new ArrayList<>();
                int count = scaled(COUNT[tier - 1]);
                // Mehrere Vorlagen teilen sich die Arbeit, keine geht leer aus.
                for (int slot = 0; slot < kind.inputs; slot++) {
                    if (!items.getStackInSlot(slot).isEmpty()) {
                        harvest(items.getStackInSlot(slot), Math.max(1, count / filled), out);
                    }
                }
                produce(merge(out));
            }
            return Status.RUNNING;
        }

        private static List<ItemStack> merge(List<ItemStack> stacks) {
            List<ItemStack> merged = new ArrayList<>();
            for (ItemStack stack : stacks) {
                merged.stream().filter(m -> ItemStack.isSameItemSameComponents(m, stack)).findFirst()
                        .ifPresentOrElse(m -> m.grow(stack.getCount()), () -> merged.add(stack.copy()));
            }
            merged.removeIf(ItemStack::isEmpty);
            return merged;
        }
    }

    static final class GardenHole extends Grower {
        GardenHole(BlockPos pos, BlockState state) {
            super(Kind.GARDEN_HOLE, pos, state);
        }

        /** Alles, was wächst: Setzlinge, Feldfrüchte und was sich einfach vermehrt. */
        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.is(ModContent.GROWS);
        }

        @Override
        void harvest(ItemStack template, int count, List<ItemStack> out) {
            Item item = template.getItem();
            if (template.is(ItemTags.SAPLINGS)) {
                tree(item, count, out);
            } else if (item instanceof BlockItem block && ripe(block.getBlock()) != null) {
                BlockState state = ripe(block.getBlock());
                LootParams.Builder params = new LootParams.Builder((ServerLevel) level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                        .withParameter(LootContextParams.TOOL, ItemStack.EMPTY);
                for (int i = 0; i < count; i++) {
                    out.addAll(state.getDrops(params));
                }
            } else if (item == Items.PUMPKIN_SEEDS) {
                out.add(new ItemStack(Items.PUMPKIN, count));
            } else if (item == Items.MELON_SEEDS) {
                out.add(new ItemStack(Items.MELON_SLICE, count * 5));
            } else {
                out.add(new ItemStack(item, count * 3));
            }
        }

        private static BlockState ripe(Block block) {
            if (block instanceof CropBlock crop) {
                return crop.getStateForAge(crop.getMaxAge());
            }
            return block instanceof NetherWartBlock ? block.defaultBlockState().setValue(NetherWartBlock.AGE, NetherWartBlock.MAX_AGE) : null;
        }

        /** Der Stamm heißt bei fast allen Mods wie der Setzling. Wo nicht, wird es Eiche. */
        private void tree(Item sapling, int count, List<ItemStack> out) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(sapling);
            String wood = id.getPath().replace("_sapling", "").replace("_propagule", "").replace("flowering_azalea", "oak").replace("azalea", "oak");
            Item log = BuiltInRegistries.ITEM.get(id.withPath(wood + "_log"));
            out.add(new ItemStack(log == Items.AIR ? Items.OAK_LOG : log, count * 6));
            out.add(new ItemStack(sapling, count));
            out.add(new ItemStack(Items.STICK, count));
            if (sapling == Items.OAK_SAPLING || sapling == Items.DARK_OAK_SAPLING) {
                out.add(new ItemStack(Items.APPLE, count));
            }
        }
    }

    static final class PreyHole extends Grower {
        PreyHole(BlockPos pos, BlockState state) {
            super(Kind.PREY_HOLE, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.has(ModContent.CAUGHT.get());
        }

        @Override
        void harvest(ItemStack template, int count, List<ItemStack> out) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(template.get(ModContent.CAUGHT.get()));
            Entity entity = type.create(level);
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            living.setPos(Vec3.atCenterOf(worldPosition));
            ServerLevel server = (ServerLevel) level;
            LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.THIS_ENTITY, living)
                    .withParameter(LootContextParams.ORIGIN, living.position())
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, FakePlayerFactory.getMinecraft(server))
                    .withParameter(LootContextParams.DAMAGE_SOURCE, server.damageSources().generic()).create(LootContextParamSets.ENTITY);
            var table = server.getServer().reloadableRegistries().getLootTable(living.getLootTable());
            for (int i = 0; i < count; i++) {
                out.addAll(table.getRandomItems(params));
            }
            // Eier legt ein Huhn lebend, die Beutetabelle kennt sie nicht.
            if (type == EntityType.CHICKEN) {
                out.add(new ItemStack(Items.EGG, count));
            } else if (type.is(Tags.EntityTypes.BOSSES)) {
                out.clear();
            }
            out.add(new ItemStack(Items.EXPERIENCE_BOTTLE, Math.max(level.random.nextInt(4) == 0 ? 1 : 0, count / 4)));
            entity.discard();
        }
    }
}
