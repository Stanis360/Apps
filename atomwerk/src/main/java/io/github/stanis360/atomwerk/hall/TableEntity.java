package io.github.stanis360.atomwerk.hall;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.machine.Ticks;
import io.github.stanis360.atomwerk.ring.RingNode;
import io.github.stanis360.atomwerk.ring.Taker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Herz des Periodensystems. Zieht von jedem Element im Ring einmal 1000 Atome und lässt das Feld dann leuchten. */
public final class TableEntity extends RingNode implements Taker, Ticks, Board {
    public static final int NEED = 1000;
    private int[] got = new int[Element.COUNT];
    private long lit;
    private int age;
    /** Nur auf dem Client: wann ein Feld angegangen ist, für das Aufblitzen. */
    public final long[] since = new long[Cell.ALL.length];

    public TableEntity(BlockPos pos, BlockState state) {
        super(Content.TABLE_ENTITY.get(), pos, state);
    }

    public long lit() {
        return lit;
    }

    public int got(Element e) {
        return got[e.ordinal()];
    }

    private static Cell cell(Element e) {
        return Cell.valueOf(e.name());
    }

    private Progress progress() {
        return Progress.of(level.getServer());
    }

    @Override
    public boolean misses(Element e) {
        return !progress().has(cell(e));
    }

    /** Nur was wirklich da ist. Sonst liefe der Spalter endlos weiter, obwohl in seinem Gestein kein Stickstoff steckt. */
    @Override
    public int wants(Element e) {
        return ring() != null && ring().get(e) > 0 && misses(e) ? NEED - got[e.ordinal()] : 0;
    }

    @Override
    public void take(Element e, int amount) {
        got[e.ordinal()] += amount;
        if (got[e.ordinal()] >= NEED) {
            got[e.ordinal()] = 0;
            accept(cell(e));
        }
        setChanged();
    }

    /** Lässt ein Feld leuchten. false, wenn es schon leuchtet. */
    public boolean accept(Cell cell) {
        if (!progress().light(level.getServer(), cell)) {
            return false;
        }
        WallBlock block = (WallBlock) getBlockState().getBlock();
        Direction front = getBlockState().getValue(WallBlock.FACING);
        var at = block.cell(worldPosition, front, cell.x, cell.y).relative(front).getCenter();
        ((ServerLevel) level).sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.06);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1, 1.3F);
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.atomwerk.lit", cell.label(), cell.bonus.text(1), progress().size(), Cell.ALL.length)
                .withColor(Cell.color(cell.x, cell.y)), false);
        if (progress().lit() == Cell.EVERY) {
            level.playSound(null, worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.BLOCKS, 2, 1);
        }
        refresh();
        return true;
    }

    private void refresh() {
        lit = progress().lit();
        WallBlock block = (WallBlock) getBlockState().getBlock();
        for (Cell cell : Cell.ALL) {
            BlockPos pos = block.cell(worldPosition, getBlockState().getValue(WallBlock.FACING), cell.x, cell.y);
            BlockState there = level.getBlockState(pos);
            boolean on = (lit & cell.bit()) != 0;
            if (there.is(block) && there.getValue(WallBlock.LIT) != on) {
                level.setBlock(pos, there.setValue(WallBlock.LIT, on), 2);
            }
        }
        sync();
    }

    @Override
    public void tick() {
        if (age++ % 20 == 0 && lit != progress().lit()) {
            refresh();
        }
    }

    @Override
    public CompoundTag look(HolderLookup.Provider registries) {
        return getUpdateTag(registries);
    }

    @Override
    public void press(ServerPlayer player, int button) {}

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("got", got.clone());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        got = tag.getIntArray("got").length == Element.COUNT ? tag.getIntArray("got") : new int[Element.COUNT];
        if (tag.contains("lit")) {
            long now = tag.getLong("lit");
            for (Cell cell : Cell.ALL) {
                if (level != null && (now & ~lit & cell.bit()) != 0) {
                    since[cell.ordinal()] = level.getGameTime();
                }
            }
            lit = now;
        }
    }

    @Override
    protected void view(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putIntArray("got", got.clone());
        tag.putLong("lit", lit);
    }

    /** Proben lassen sich auch mit Trichter oder ME-Netz einlegen. */
    public final IItemHandler input = new SampleInput(cell -> misses(cell), this::accept);

    private boolean misses(Cell cell) {
        return level != null && !level.isClientSide && !progress().has(cell);
    }
}
