package io.github.stanis360.stahlhimmel.block;

import io.github.stanis360.stahlhimmel.Config;
import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import io.github.stanis360.stahlhimmel.data.Ledger;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Das Ziel: acht Säulen mit je einem Kern. Läuft sie, macht sie aus Strom jeden Rohstoff, den man schon einmal hergestellt hat. */
public final class WorldMachine extends Machine {
    /** Strom je Item. */
    private static final int PER_ITEM = 2000;
    /** Ein Weltsplitter steckt voller Strom. */
    private static final int PER_SHARD = 100_000_000;
    private static final String SHARD = "stahlhimmel:world_shard";
    private long charged;
    private List<String> made = List.of();

    WorldMachine(BlockPos pos, BlockState state) {
        super(Kind.WORLD_MACHINE, pos, state);
    }

    public boolean isOpen() {
        return charged >= Config.startEnergy();
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return stack.is(ModContent.CORES.get(slot).get());
    }

    @Override
    public int energyCapacity() {
        return 2_000_000_000;
    }

    @Override
    protected void beforeWork() {
        if (level.getGameTime() % 100 == 0 && level.getServer() != null) {
            List<String> now = List.copyOf(Ledger.of(level.getServer()).made());
            if (!now.equals(made)) {
                made = now;
                changed();
            }
        }
    }

    @Override
    protected Status work() {
        for (int slot = 0; slot < kind.inputs; slot++) {
            if (items.getStackInSlot(slot).isEmpty()) {
                needed = 1;
                return needItem(ModContent.CORES.get(slot).get());
            }
        }
        if (!isOpen()) {
            if (energy.stored == 0) {
                return noPower();
            }
            int taken = energy.take((int) Math.min(energy.stored, Config.startEnergy() - charged), false);
            charged += taken;
            flow = taken;
            setChanged();
            if (isOpen()) {
                changed();
                sound(ModContent.Sounds.OPEN, 3, 1);
                level.players().stream().filter(p -> p.distanceToSqr(worldPosition.getCenter()) < 128 * 128).forEach(p -> ModContent.OPENED.get().trigger((ServerPlayer) p));
            }
            return Status.CHARGING;
        }
        List<Option> options = options();
        if (!hasChosen()) {
            return Status.NEED;
        }
        Option chosen = options.get(choice());
        int price = price(chosen.id());
        int count = Math.min(64, energy.stored / price);
        if (count == 0) {
            return noPower();
        }
        flow = energy.take(count * price, false);
        produce(List.of(chosen.icon().copyWithCount(count)));
        return Status.RUNNING;
    }

    private static int price(String id) {
        return id.equals(SHARD) ? PER_SHARD : PER_ITEM;
    }

    @Override
    public List<Option> options() {
        return !isOpen() ? List.of() : Stream.concat(Stream.of(SHARD), made.stream()).map(ResourceLocation::parse).filter(BuiltInRegistries.ITEM::containsKey).map(id -> {
            ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
            return new Option(id.toString(), stack, stack.getHoverName(), Component.translatable("option.stahlhimmel.world", String.format("%,d", price(id.toString()))), 5);
        }).toList();
    }

    @Override
    public Component detail() {
        if (isOpen()) {
            List<Option> options = options();
            return !hasChosen() ? Component.empty() : options.get(choice()).name();
        }
        return charged == 0 ? Component.empty() : Component.translatable("detail.stahlhimmel.charge", String.format("%.1f", charged * 100.0 / Config.startEnergy()));
    }

    @Override
    public long extra() {
        return charged;
    }

    @Override
    public void setExtra(long value) {
        charged = value;
    }

    @Override
    protected void saveShared(CompoundTag tag) {
        super.saveShared(tag);
        tag.putLong("charged", charged);
        ListTag list = new ListTag();
        made.forEach(id -> list.add(StringTag.valueOf(id)));
        tag.put("made", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charged = tag.getLong("charged");
        made = tag.getList("made", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
    }
}
