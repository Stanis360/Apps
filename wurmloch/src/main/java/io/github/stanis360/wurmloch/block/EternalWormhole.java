package io.github.stanis360.wurmloch.block;

import io.github.stanis360.wurmloch.Config;
import io.github.stanis360.wurmloch.Kind;
import io.github.stanis360.wurmloch.ModContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Das Endziel. Acht Segmente und sehr viel Strom, danach holt es jedes Item. */
public final class EternalWormhole extends Machine {
    private static final int FETCH_POWER = 2_000_000;
    private static final int FETCH_TICKS = 20;
    /** So oft tropft ein Ewigkeitssplitter heraus, auch ohne Wunsch. */
    private static final int SHARD_TICKS = 200;
    private static final int IDLE_POWER = 200_000;
    private int shard;
    private long charge;
    private boolean open;
    private ItemStack wish = ItemStack.EMPTY;

    EternalWormhole(BlockPos pos, BlockState state) {
        super(Kind.ETERNAL_WORMHOLE, pos, state);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.is(ModContent.SEGMENTS.get(slot).get());
    }

    @Override
    protected void inputChanged() {
        changed();
    }

    public boolean hasSegment(int index) {
        return open || !items.getStackInSlot(index).isEmpty();
    }

    public boolean isOpen() {
        return open;
    }

    public ItemStack wish() {
        return wish;
    }

    public static boolean canFetch(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(ModContent.NOT_FETCHABLE) && !BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("creative");
    }

    /** Geholt wird immer die einfache Fassung ohne Inhalt, sonst käme eine volle Kiste endlos wieder heraus. */
    public void wish(ItemStack stack) {
        if (stack.isEmpty() || canFetch(stack)) {
            wish = stack.isEmpty() ? ItemStack.EMPTY : new ItemStack(stack.getItem());
            progress = 0;
            changed();
        }
    }

    @Override
    protected Status work() {
        if (!open) {
            for (int slot = 0; slot < kind.inputs; slot++) {
                if (items.getStackInSlot(slot).isEmpty()) {
                    return Status.NEED;
                }
            }
            flow = energy.take(energy.stored, false);
            charge += flow;
            if (charge < Config.eternalEnergy()) {
                return flow > 0 ? Status.RUNNING : Status.NO_POWER;
            }
            open = true;
            for (int slot = 0; slot < kind.inputs; slot++) {
                items.setStackInSlot(slot, ItemStack.EMPTY);
            }
            // Lautstärke 4 heißt: bis 64 Blöcke weit zu hören.
            sound(ModContent.Sounds.OPEN, 4, 1);
            for (var player : level.players()) {
                if (player instanceof ServerPlayer near && near.distanceToSqr(worldPosition.getCenter()) < 128 * 128) {
                    ModContent.OPENED.get().trigger(near);
                }
            }
            changed();
        }
        if (!powered(wish.isEmpty() ? IDLE_POWER : FETCH_POWER)) {
            return Status.NO_POWER;
        }
        if (++shard >= SHARD_TICKS) {
            shard = 0;
            sound(ModContent.Sounds.SHARD, 0.6f, 0.9f + level.random.nextFloat() * 0.2f);
            produce(List.of(ModContent.ETERNITY.toStack()));
        }
        if (wish.isEmpty()) {
            flow = IDLE_POWER;
            energy.take(IDLE_POWER, false);
            return Status.RUNNING;
        }
        if (advance(FETCH_TICKS, FETCH_POWER)) {
            produce(List.of(wish.copyWithCount(wish.getMaxStackSize())));
        }
        return Status.RUNNING;
    }

    @Override
    public int energyCapacity() {
        return 2_000_000_000;
    }

    @Override
    public Component detail() {
        return open ? wish.isEmpty() ? Component.translatable("detail.wurmloch.wish") : wish.getHoverName()
                : Component.translatable("detail.wurmloch.charge", String.format("%.2f", charge * 100.0 / Config.eternalEnergy()));
    }

    @Override
    public long extra() {
        return charge;
    }

    @Override
    public void setExtra(long value) {
        charge = value;
    }

    @Override
    protected void saveShared(CompoundTag tag) {
        super.saveShared(tag);
        tag.putBoolean("open", open);
        tag.putLong("charge", charge);
        tag.putString("wish", wish.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(wish.getItem()).toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        open = tag.getBoolean("open");
        charge = tag.getLong("charge");
        String id = tag.getString("wish");
        wish = id.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(id)));
    }
}
