package io.github.stanis360.schleimlabor.block;

import io.github.stanis360.schleimlabor.Awards;
import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.LabConfig;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.menu.BreederMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Kreuzt zwei Schleime. Die Eltern bleiben dabei erhalten. */
public final class BreederBlockEntity extends BlockEntity {
    public static final int MOTHER = 0;
    public static final int FATHER = 1;
    public static final int GEL = 2;
    public static final int CHILD = 3;

    private final ItemStackHandler items = new ItemStackHandler(4) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == GEL ? stack.is(Content.GEL) : slot != CHILD && stack.getItem() instanceof SlimeItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == GEL ? 64 : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == MOTHER || slot == FATHER) {
                time = 0;
            }
            touch();
        }
    };

    private boolean started;
    private boolean program;
    private int time;
    private int crossings;
    private boolean dirty;

    public int age;

    public BreederBlockEntity(BlockPos pos, BlockState state) {
        super(Content.BREEDER_ENTITY.get(), pos, state);
    }

    public ItemStackHandler items() {
        return items;
    }

    public boolean program() {
        return program;
    }

    public boolean busy() {
        return started;
    }

    public float progress() {
        return time / (float) SlimeMath.CROSS_TICKS;
    }

    /** Kreuzungen seit dem Start des Zuchtprogramms. */
    public int crossings() {
        return crossings;
    }

    private void touch() {
        dirty = true;
        setChanged();
    }

    private boolean paired() {
        return !items.getStackInSlot(MOTHER).isEmpty() && !items.getStackInSlot(FATHER).isEmpty();
    }

    public boolean canStart() {
        return !started && paired() && items.getStackInSlot(GEL).getCount() >= SlimeMath.CROSS_GEL && items.getStackInSlot(CHILD).isEmpty();
    }

    void serverTick() {
        if (program && !started && canStart()) {
            if (finished()) {
                program = false;
                touch();
            } else {
                start();
            }
        }
        if (started) {
            if (!paired()) {
                started = false;
                time = 0;
                touch();
            } else {
                time += Math.max(1, (int) Math.round(LabConfig.BREEDING.get()));
                if (time % 20 == 0) {
                    ((ServerLevel) level).sendParticles(ParticleTypes.HEART, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 1, 0.2, 0.1, 0.2, 0);
                    touch();
                }
                if (time >= SlimeMath.CROSS_TICKS) {
                    birth();
                }
            }
        }
        if (dirty && level.getGameTime() % 2 == 0) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    /** Beide Eltern gleicher Art und reinrassig: Besser wird es nicht. */
    private boolean finished() {
        ItemStack a = items.getStackInSlot(MOTHER);
        ItemStack b = items.getStackInSlot(FATHER);
        return Content.genes(a).pure() && Content.genes(b).pure() && Species.cross(SlimeItem.species(a), SlimeItem.species(b)) == null;
    }

    private void start() {
        // Bezahlt wird beim Start, damit niemand das Gel unterwegs herausnimmt.
        items.getStackInSlot(GEL).shrink(SlimeMath.CROSS_GEL);
        started = true;
        time = 0;
        touch();
    }

    private void birth() {
        started = false;
        time = 0;
        crossings++;
        ItemStack a = items.getStackInSlot(MOTHER);
        ItemStack b = items.getStackInSlot(FATHER);
        Species species = pick(SlimeItem.species(a), SlimeItem.species(b));
        Genes genes = Genes.child(Content.genes(a), Content.genes(b), level.random::nextInt);
        boolean fresh = species != SlimeItem.species(a) && species != SlimeItem.species(b);
        if (fresh || !program) {
            items.setStackInSlot(CHILD, Content.slime(species, genes));
        } else {
            improve(species, genes);
        }
        ServerLevel serverLevel = (ServerLevel) level;
        serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, 16, 0.25, 0.1, 0.25, 0.05);
        level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 1, fresh ? 1.6f : 1.2f);
        Awards.near(level, worldPosition, "child");
        if (fresh) {
            Awards.near(level, worldPosition, "new_species");
            if (species == Species.KING) {
                Awards.near(level, worldPosition, "king");
            }
        }
        if (genes.pure()) {
            Awards.near(level, worldPosition, "pure");
        }
        touch();
    }

    private Species pick(Species a, Species b) {
        Species cross = Species.cross(a, b);
        if (cross != null && level.random.nextInt(100) < SlimeMath.NEW_SPECIES) {
            return cross;
        }
        return level.random.nextBoolean() ? a : b;
    }

    /** Im Zuchtprogramm tritt ein besseres Kind an die Stelle des schwächeren Elternteils gleicher Art und übernimmt dessen Größe. */
    private void improve(Species species, Genes genes) {
        int slot = -1;
        for (int i : new int[] {MOTHER, FATHER}) {
            ItemStack parent = items.getStackInSlot(i);
            int sum = Content.genes(parent).sum();
            if (SlimeItem.species(parent) == species && sum < genes.sum() && (slot < 0 || sum < Content.genes(items.getStackInSlot(slot)).sum())) {
                slot = i;
            }
        }
        if (slot >= 0) {
            items.setStackInSlot(slot, Content.slime(species, genes.withSize(Content.genes(items.getStackInSlot(slot)).size())));
        }
    }

    // ---------------------------------------------------------------- Bedienung

    boolean useByHand(ItemStack stack, Player player) {
        int slot = stack.is(Content.GEL) ? GEL : !(stack.getItem() instanceof SlimeItem) ? -1 : items.getStackInSlot(MOTHER).isEmpty() ? MOTHER
                : items.getStackInSlot(FATHER).isEmpty() ? FATHER : -1;
        if (slot < 0) {
            return false;
        }
        if (!level.isClientSide) {
            int before = stack.getCount();
            int left = items.insertItem(slot, stack.copy(), false).getCount();
            stack.consume(before - left, player);
        }
        return true;
    }

    /** Knopf 0 kreuzt einmal, Knopf 1 schaltet das Zuchtprogramm um. */
    public boolean press(int button) {
        if (button == 0 && canStart()) {
            start();
            return true;
        }
        if (button == 1) {
            program = !program;
            crossings = 0;
            touch();
            return true;
        }
        return false;
    }

    void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BreederMenu(id, inventory, this), getBlockState().getBlock().getName()), worldPosition);
    }

    /** Rohre und Nachbarschleime liefern Nährgel und holen das Kind ab, an die Eltern kommen sie nicht. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot + GEL);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == 0 ? items.insertItem(GEL, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == 1 ? items.extractItem(CHILD, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot + GEL);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && items.isItemValid(GEL, stack);
        }
    };

    public IItemHandler automation() {
        return automation;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        tag.putBoolean("started", started);
        tag.putBoolean("program", program);
        tag.putInt("time", time);
        tag.putInt("crossings", crossings);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
        started = tag.getBoolean("started");
        program = tag.getBoolean("program");
        time = tag.getInt("time");
        crossings = tag.getInt("crossings");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
