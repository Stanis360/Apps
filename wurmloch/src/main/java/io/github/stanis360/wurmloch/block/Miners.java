package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.data.Goods;
import io.github.stanis360.wurmloch.data.Trade;
import io.github.stanis360.wurmloch.data.Worlds;
import io.github.stanis360.wurmloch.item.LensItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Die Wege zu Rohstoffen. */
final class Miners {
    private Miners() {}

    /** Das Loch vom Anfang. Es braucht keinen Strom und lässt sich auch von Hand leeren. */
    static final class TinyHole extends Machine {
        private long lastPull;

        TinyHole(BlockPos pos, BlockState state) {
            super(Kind.TINY_HOLE, pos, state);
        }

        private Worlds.Tiny shelf() {
            return Worlds.Tiny.values()[choice];
        }

        @Override
        protected Status work() {
            if (advance(shelf().ticks >> (tier - 1), 0)) {
                produce(List.of(shelf().roll(level.random)));
            }
            return Status.RUNNING;
        }

        /** Mit der Hand hineingreifen: sofort ein Fund, viermal pro Sekunde. */
        @Override
        public boolean handUse(Player player) {
            if (level.getGameTime() - lastPull >= 5) {
                lastPull = level.getGameTime();
                ItemHandlerHelper.giveItemToPlayer(player, shelf().roll(level.random));
                level.playSound(null, worldPosition, SoundEvents.ENDER_EYE_DEATH, SoundSource.BLOCKS, 0.5f, 1.4f);
                player.causeFoodExhaustion(0.05f);
            }
            return true;
        }

        @Override
        public List<Option> options() {
            List<Option> list = new ArrayList<>();
            ItemStack[] icons = {new ItemStack(Items.COBBLESTONE), new ItemStack(Items.RAW_IRON), new ItemStack(Items.OAK_SAPLING), new ItemStack(Items.MAGMA_BLOCK)};
            for (Worlds.Tiny shelf : Worlds.Tiny.values()) {
                String key = "option.wurmloch.tiny." + shelf.name().toLowerCase(java.util.Locale.ROOT);
                list.add(new Option(icons[shelf.ordinal()], Component.translatable(key), Component.translatable(key + ".detail"), 1));
            }
            return list;
        }
    }

    /** Greift durch das Loch in eine fremde Welt. Die Linse bestimmt welche, die Tiefe wie selten die Funde sind. */
    static final class Excavator extends Machine {
        private static final int[] COUNT = {1, 2, 4, 16, 64, 256, 1024};
        private static final int[] TICKS = {60, 40, 30, 20, 20, 20, 20};

        Excavator(BlockPos pos, BlockState state) {
            super(Kind.EXCAVATOR, pos, state);
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.getItem() instanceof LensItem;
        }

        @Override
        protected void inputChanged() {
            progress = 0;
            changed();
        }

        @Override
        protected Status work() {
            if (!(items.getStackInSlot(0).getItem() instanceof LensItem lens)) {
                return Status.NEED;
            }
            if (choiceLocked()) {
                return Status.NEED_TIER;
            }
            int power = (int) Math.min(Integer.MAX_VALUE, kind.perTick(tier) * (1 + choice * 0.5));
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(TICKS[tier - 1], power)) {
                produce(lens.lens.roll(choice, scaled(COUNT[tier - 1]), level.random));
            }
            return Status.RUNNING;
        }

        @Override
        public List<Option> options() {
            List<Option> list = new ArrayList<>();
            ItemStack[] icons = {new ItemStack(Items.STONE), new ItemStack(Items.TUFF), new ItemStack(Items.DEEPSLATE), new ItemStack(Items.CRYING_OBSIDIAN)};
            for (int depth = 0; depth < Worlds.DEPTHS; depth++) {
                list.add(new Option(icons[depth], Component.translatable("option.wurmloch.depth", depth + 1),
                        Component.translatable("option.wurmloch.depth." + (depth + 1)), depth + 1));
            }
            return list;
        }
    }

    /** Bruchstein fällt zwischen zwei Löchern im Kreis. Jede Runde macht ihn wertvoller, du sagst wann er herausdarf. */
    static final class EndlessFall extends Machine {
        private static final int[] COUNT = {1, 2, 8, 32, 96, 384, 512};
        private static final int[] TICKS = {40, 30, 20, 15, 10, 10, 3};
        private int falling;

        EndlessFall(BlockPos pos, BlockState state) {
            super(Kind.ENDLESS_FALL, pos, state);
            choice = 1;
        }

        @Override
        protected boolean accepts(int slot, ItemStack stack) {
            return stack.is(Tags.Items.COBBLESTONES);
        }

        @Override
        protected Status work() {
            if (choiceLocked()) {
                return Status.NEED_TIER;
            }
            List<Goods> chain = Worlds.fall();
            if (choice >= chain.size()) {
                return Status.NEED;
            }
            if (falling == 0) {
                int wanted = COUNT[tier - 1];
                for (int slot = 0; slot < kind.inputs && falling < wanted; slot++) {
                    falling += items.extractItem(slot, wanted - falling, false).getCount();
                }
                if (falling == 0) {
                    return Status.NEED;
                }
                progress = 0;
            }
            int power = kind.perTick(tier);
            if (!powered(power)) {
                return Status.NO_POWER;
            }
            if (advance(TICKS[tier - 1] * (choice + 1), power)) {
                Goods goods = chain.get(choice);
                produce(List.of(goods.stack().copyWithCount(scaled(falling * goods.count()))));
                falling = 0;
            }
            return Status.RUNNING;
        }

        @Override
        public List<Option> options() {
            List<Option> list = new ArrayList<>();
            List<Goods> chain = Worlds.fall();
            for (int i = 0; i < chain.size(); i++) {
                ItemStack stack = chain.get(i).stack();
                list.add(new Option(stack, stack.getHoverName(), Component.translatable("option.wurmloch.rounds", i + 1), Worlds.fallTier(i + 1)));
            }
            return list;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putInt("falling", falling);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            falling = tag.getInt("falling");
        }
    }

    /** Überschuss gegen Gewünschtes. Braucht keinen Strom, dafür Nachschub. */
    static final class TradeGate extends Machine {
        private static final int[] PER_OP = {4, 16, 64, 256, 576, 576, 576};
        private static final int[] TICKS = {20, 20, 20, 20, 20, 5, 1};
        private long points;

        TradeGate(BlockPos pos, BlockState state) {
            super(Kind.TRADE_GATE, pos, state);
        }

        @Override
        protected Status work() {
            if (choiceLocked()) {
                return Status.NEED_TIER;
            }
            List<Trade.Offer> offers = Trade.offers();
            if (choice >= offers.size()) {
                return Status.NEED;
            }
            Trade.Offer offer = offers.get(choice);
            boolean stocked = false;
            for (int slot = 0; slot < kind.inputs && !stocked; slot++) {
                stocked = !items.getStackInSlot(slot).isEmpty();
            }
            if (!stocked && points < offer.price()) {
                progress = 0;
                return Status.NEED;
            }
            if (advance(TICKS[tier - 1], 0)) {
                int room = PER_OP[tier - 1];
                for (int slot = 0; slot < kind.inputs && room > 0; slot++) {
                    ItemStack taken = items.extractItem(slot, room, false);
                    room -= taken.getCount();
                    points += (long) Trade.value(taken) * taken.getCount();
                }
                int bought = (int) Math.min(kind.outputs * 64L, points / offer.price());
                if (bought > 0) {
                    points -= (long) bought * offer.price();
                    produce(List.of(offer.goods().stack().copyWithCount(bought)));
                }
            }
            return Status.RUNNING;
        }

        @Override
        public List<Option> options() {
            return Trade.offers().stream().map(o -> {
                ItemStack stack = o.goods().stack();
                return new Option(stack, stack.getHoverName(), Component.translatable("option.wurmloch.price", o.price()), o.tier());
            }).toList();
        }

        @Override
        public Component detail() {
            return Component.translatable("detail.wurmloch.points", points);
        }

        @Override
        public long extra() {
            return points;
        }

        @Override
        public void setExtra(long value) {
            points = value;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putLong("points", points);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            points = tag.getLong("points");
        }
    }
}
