package io.github.stanis360.lebendeswerkzeug.offshoot;

import com.mojang.authlib.GameProfile;
import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.tool.Digging;
import io.github.stanis360.lebendeswerkzeug.tool.Drops;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import io.github.stanis360.lebendeswerkzeug.tool.Harvest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

public final class OffshootBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOTS = 9;
    /** Wartezeiten zur Auswahl im Menü, in Ticks. */
    public static final int[] PACES = {1, 2, 5, 10, 20, 40, 100, 200};
    public static final int MODE_ALWAYS = 0;
    public static final int MODE_LOW = 1;
    public static final int MODE_HIGH = 2;
    public static final int MODE_PULSE = 3;
    private static final int IDLE = 5;
    private static final int BITE = 1;
    private static final UUID NOBODY = UUID.fromString("7c1f2a54-3b2e-4d7a-9a52-6c65626e6467");

    Gene gene = Gene.PLAIN;
    @Nullable
    UUID owner;
    private int pace;
    private int mode;
    private int area = LifeMath.area(LifeMath.STAGES);
    /** Tippt mit links statt mit rechts. */
    private boolean left;
    private boolean powered;
    private boolean pulse;
    private int wait;
    private int cursor;
    private long lastBite;
    /** Nur im Spielfenster. */
    public int age;
    public int bitten = 100;

    @Nullable
    private BlockCapabilityCache<IItemHandler, Direction> behind;

    final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    /** Was Rohre und Trichter sehen: hinein nur Material, heraus nur Ertrag. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < kind().inputs() ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= kind().inputs() ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < kind().inputs();
        }
    };

    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> gene.stage();
                case 1 -> pace;
                case 2 -> mode;
                case 3 -> Math.min(area, LifeMath.area(gene.stage()));
                case 4 -> left ? 1 : 0;
                default -> gene.traits();
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return OffshootMenu.DATA;
        }
    };

    public OffshootBlockEntity(BlockPos pos, BlockState state) {
        super(Content.OFFSHOOT_ENTITY.get(), pos, state);
    }

    public Kind kind() {
        return ((OffshootBlock) getBlockState().getBlock()).kind;
    }

    public Gene gene() {
        return gene;
    }

    public void inherit(Gene from) {
        gene = from;
        changed();
    }

    public ItemStackHandler items() {
        return items;
    }

    public IItemHandler automation() {
        return automation;
    }

    void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---------------------------------------------------------------- Menü

    public void press(OffshootMenu.Button button) {
        switch (button) {
            case FASTER -> pace = Math.max(0, pace - 1);
            case SLOWER -> pace = Math.min(PACES.length - 1, pace + 1);
            case MODE -> mode = (mode + 1) % 4;
            case AREA -> area = (Math.min(area, LifeMath.area(gene.stage())) + 1) % (LifeMath.area(gene.stage()) + 1);
            case SIDE -> left = !left;
            case TURN -> level.setBlockAndUpdate(worldPosition, getBlockState().cycle(OffshootBlock.FACING));
        }
        wait = 0;
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OffshootMenu(id, inventory, this);
    }

    // ---------------------------------------------------------------- Takt

    void signal(boolean on) {
        if (on && !powered) {
            pulse = true;
        }
        powered = on;
    }

    private boolean mayRun() {
        return switch (mode) {
            case MODE_LOW -> !powered;
            case MODE_HIGH -> powered;
            case MODE_PULSE -> pulse;
            default -> true;
        };
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, OffshootBlockEntity offshoot) {
        offshoot.age++;
        offshoot.bitten++;
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == BITE) {
            if (bitten > 5) {
                bitten = 0;
            }
            return true;
        }
        return super.triggerEvent(id, value);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, OffshootBlockEntity offshoot) {
        if (offshoot.wait-- > 0) {
            return;
        }
        offshoot.wait = Math.max(LifeMath.interval(offshoot.gene.stage()), PACES[offshoot.pace]) - 1;
        if (!offshoot.mayRun()) {
            offshoot.wait = 0;
            return;
        }
        offshoot.pulse = false;
        boolean worked = switch (offshoot.kind()) {
            case NIBBLER -> offshoot.nibble((ServerLevel) level);
            case SETTER -> offshoot.place((ServerLevel) level);
            case TAPPER -> offshoot.tap((ServerLevel) level);
        };
        if (worked) {
            if (level.getGameTime() - offshoot.lastBite >= 6) {
                offshoot.lastBite = level.getGameTime();
                level.blockEvent(pos, state.getBlock(), BITE, 0);
            }
        } else {
            offshoot.wait = Math.max(offshoot.wait, IDLE);
        }
    }

    // ---------------------------------------------------------------- Kiste im Rücken

    @Nullable
    private IItemHandler behind(ServerLevel level) {
        Direction facing = getBlockState().getValue(OffshootBlock.FACING);
        if (behind == null || behind.context() != facing) {
            behind = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, worldPosition.relative(facing.getOpposite()), facing);
        }
        return behind.getCapability();
    }

    /** Leert die Ertragsfächer in die Kiste. {@code false}, wenn noch etwas liegen bleibt. */
    private boolean emptyOut(ServerLevel level) {
        IItemHandler chest = behind(level);
        boolean clean = true;
        for (int i = kind().inputs(); i < SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty()) {
                if (chest != null) {
                    stack = ItemHandlerHelper.insertItemStacked(chest, stack.copy(), false);
                    items.setStackInSlot(i, stack);
                }
                clean &= stack.isEmpty();
            }
        }
        return clean;
    }

    private void collect(ServerLevel level, List<ItemStack> loot) {
        IItemHandler chest = behind(level);
        for (ItemStack stack : loot) {
            ItemStack rest = chest == null ? stack : ItemHandlerHelper.insertItemStacked(chest, stack, false);
            for (int i = kind().inputs(); i < SLOTS && !rest.isEmpty(); i++) {
                rest = items.insertItem(i, rest, false);
            }
            if (!rest.isEmpty()) {
                Block.popResource(level, worldPosition, rest);
            }
        }
    }

    private boolean outputFull() {
        for (int i = kind().inputs(); i < SLOTS; i++) {
            if (items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return kind().inputs() < SLOTS;
    }

    // ---------------------------------------------------------------- Arbeiten

    private List<BlockPos> targets() {
        Direction facing = getBlockState().getValue(OffshootBlock.FACING);
        BlockPos center = worldPosition.relative(facing);
        int radius = Math.min(area, LifeMath.area(gene.stage()));
        List<BlockPos> out = new ArrayList<>();
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                out.add(switch (facing.getAxis()) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                });
            }
        }
        return out;
    }

    private FakePlayer hand(ServerLevel level) {
        FakePlayer fake = FakePlayerFactory.get(level, new GameProfile(owner == null ? NOBODY : owner, "[Ableger]"));
        Direction facing = getBlockState().getValue(OffshootBlock.FACING);
        Vec3 at = worldPosition.getCenter();
        fake.setYRot(facing.getAxis().isVertical() ? 0 : facing.toYRot());
        fake.setYHeadRot(fake.getYRot());
        fake.setXRot(facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0);
        fake.setPos(at.x, at.y - fake.getEyeHeight(), at.z);
        fake.setShiftKeyDown(false);
        fake.setHealth(fake.getMaxHealth());
        return fake;
    }

    private static boolean unripe(BlockState state) {
        boolean plant = state.getBlock() instanceof CropBlock || state.getBlock() instanceof NetherWartBlock || state.getBlock() instanceof CocoaBlock;
        return plant && !Digging.isRipe(state) || state.getBlock() instanceof AmethystBlock && !state.is(Blocks.AMETHYST_CLUSTER) && !state.is(Blocks.AMETHYST_BLOCK);
    }

    private boolean nibble(ServerLevel level) {
        if (!emptyOut(level) && outputFull()) {
            return false;
        }
        List<BlockPos> targets = targets();
        int left = LifeMath.work(gene.stage());
        FakePlayer fake = null;
        ItemStack tool = null;
        int size = targets.size();
        int start = cursor;
        for (int i = 0; i < size && left > 0 && !outputFull(); i++) {
            // Beginnt hinter dem zuletzt abgebauten Block, damit jede Stelle drankommt.
            int index = (start + i) % size;
            BlockPos pos = targets.get(index);
            if (pos.equals(worldPosition) || !level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty() && state.canBeReplaced() || state.getDestroySpeed(level, pos) < 0 || unripe(state)
                    || state.is(Content.NOT_NIBBLED)) {
                continue;
            }
            if (fake == null) {
                fake = hand(level);
                tool = tool(level);
                fake.setItemInHand(InteractionHand.MAIN_HAND, tool);
            }
            if (state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)
                    || CommonHooks.fireBlockBreak(level, fake.gameMode.getGameModeForPlayer(), fake, pos, state).isCanceled()) {
                continue;
            }
            BlockEntity entity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;
            List<ItemStack> loot = new ArrayList<>(Block.getDrops(state, level, pos, entity, fake, tool));
            if (Digging.isRipe(state)) {
                Harvest.replanted(state, loot, level, pos);
                level.levelEvent(2001, pos, Block.getId(state));
            } else {
                level.destroyBlock(pos, false, fake);
            }
            collect(level, Drops.treat(level, gene.life(), state, loot));
            cursor = (index + 1) % size;
            left--;
        }
        if (fake != null) {
            fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        return left < LifeMath.work(gene.stage());
    }

    private ItemStack tool(ServerLevel level) {
        ItemStack tool = Content.TOOL.toStack();
        tool.set(Content.LIFE.get(), gene.life());
        Growth.enchant(tool, level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)::getOrThrow);
        return tool;
    }

    private boolean place(ServerLevel level) {
        List<BlockPos> targets = targets();
        int left = LifeMath.work(gene.stage());
        int before = left;
        for (BlockPos pos : targets) {
            if (left <= 0) {
                break;
            }
            if (pos.equals(worldPosition) || !level.isLoaded(pos) || !level.getBlockState(pos).canBeReplaced()) {
                continue;
            }
            int slot = material(level);
            if (slot < 0) {
                break;
            }
            ItemStack stack = items.getStackInSlot(slot).copy();
            FakePlayer fake = hand(level);
            fake.setItemInHand(InteractionHand.MAIN_HAND, stack);
            Direction facing = getBlockState().getValue(OffshootBlock.FACING);
            var context = new BlockPlaceContext(level, fake, InteractionHand.MAIN_HAND, stack, new BlockHitResult(pos.getCenter(), facing.getOpposite(), pos, false));
            boolean done = context.canPlace() && ((BlockItem) stack.getItem()).place(context).consumesAction();
            fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (done) {
                items.setStackInSlot(slot, stack);
                left--;
            }
        }
        return left < before;
    }

    /** Ein Fach mit einem Block darin. Ist keins mehr da, kommt Nachschub aus der Kiste. */
    private int material(ServerLevel level) {
        for (int i = 0; i < SLOTS; i++) {
            if (items.getStackInSlot(i).getItem() instanceof BlockItem) {
                return i;
            }
        }
        IItemHandler chest = behind(level);
        for (int i = 0; chest != null && i < chest.getSlots(); i++) {
            if (chest.getStackInSlot(i).getItem() instanceof BlockItem) {
                ItemStack got = chest.extractItem(i, 64, false);
                if (!got.isEmpty()) {
                    ItemStack rest = ItemHandlerHelper.insertItem(items, got, false);
                    if (!rest.isEmpty()) {
                        Block.popResource(level, worldPosition, rest);
                    }
                    return material(level);
                }
            }
        }
        return -1;
    }

    private void refill(ServerLevel level) {
        IItemHandler chest = behind(level);
        for (int s = 0; chest != null && s < kind().inputs(); s++) {
            ItemStack stack = items.getStackInSlot(s);
            if (stack.isEmpty() || stack.getCount() > 1 || stack.getMaxStackSize() == 1) {
                continue;
            }
            for (int i = 0; i < chest.getSlots(); i++) {
                if (ItemStack.isSameItemSameComponents(stack, chest.getStackInSlot(i))) {
                    items.insertItem(s, chest.extractItem(i, stack.getMaxStackSize() - stack.getCount(), false), false);
                    break;
                }
            }
        }
    }

    private boolean tap(ServerLevel level) {
        if (!emptyOut(level) && outputFull()) {
            return false;
        }
        refill(level);
        Direction facing = getBlockState().getValue(OffshootBlock.FACING);
        BlockPos pos = worldPosition.relative(facing);
        if (!level.isLoaded(pos)) {
            return false;
        }
        int slot = 0;
        while (slot < kind().inputs() - 1 && items.getStackInSlot(slot).isEmpty()) {
            slot++;
        }
        FakePlayer fake = hand(level);
        fake.getInventory().clearContent();
        ItemStack stack = items.getStackInSlot(slot).copy();
        boolean done;
        fake.setItemInHand(InteractionHand.MAIN_HAND, stack);
        try {
            LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos), e -> e.isAlive() && !(e instanceof Player)).stream().findFirst().orElse(null);
            done = left ? hit(level, fake, stack, target, pos, facing) : click(level, fake, stack, target, pos, facing);
        } finally {
            items.setStackInSlot(slot, fake.getMainHandItem().copy());
            fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }
        List<ItemStack> gained = new ArrayList<>();
        for (int i = 0; i < fake.getInventory().getContainerSize(); i++) {
            ItemStack got = fake.getInventory().removeItemNoUpdate(i);
            if (!got.isEmpty()) {
                gained.add(got);
            }
        }
        collect(level, gained);
        return done;
    }

    private static boolean click(ServerLevel level, FakePlayer fake, ItemStack stack, @Nullable LivingEntity target, BlockPos pos, Direction facing) {
        if (target != null && fake.interactOn(target, InteractionHand.MAIN_HAND).consumesAction()) {
            return true;
        }
        BlockHitResult hit = new BlockHitResult(pos.getCenter().relative(facing.getOpposite(), 0.5), facing.getOpposite(), pos, false);
        if (!level.getBlockState(pos).isAir() && fake.gameMode.useItemOn(fake, level, stack, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            return true;
        }
        ItemStack held = fake.getMainHandItem();
        return !held.isEmpty() && fake.gameMode.useItem(fake, level, held, InteractionHand.MAIN_HAND).consumesAction();
    }

    private static boolean hit(ServerLevel level, FakePlayer fake, ItemStack stack, @Nullable LivingEntity target, BlockPos pos, Direction facing) {
        if (target == null) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || CommonHooks.onLeftClickBlock(fake, pos, facing.getOpposite(), net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK)
                    .isCanceled()) {
                return false;
            }
            state.attack(level, pos, fake);
            return true;
        }
        // Der gedachte Spieler tickt nicht, deshalb bekommt er die Waffenwerte hier von Hand.
        List<AttributeModifier> added = new ArrayList<>();
        AttributeInstance power = fake.getAttribute(Attributes.ATTACK_DAMAGE);
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (attribute.is(Attributes.ATTACK_DAMAGE)) {
                power.addOrUpdateTransientModifier(modifier);
                added.add(modifier);
            }
        });
        var source = level.damageSources().playerAttack(fake);
        float damage = net.minecraft.world.item.enchantment.EnchantmentHelper.modifyDamage(level, stack, target, source, (float) power.getValue());
        boolean hurt = target.hurt(source, Mth.clamp(damage, 0, Float.MAX_VALUE));
        added.forEach(power::removeModifier);
        if (hurt && !stack.isEmpty() && stack.hurtEnemy(target, fake)) {
            stack.postHurtEnemy(target, fake);
        }
        return hurt;
    }

    // ---------------------------------------------------------------- Speichern

    private void saveLooks(CompoundTag tag) {
        Gene.CODEC.encodeStart(NbtOps.INSTANCE, gene).ifSuccess(gene -> tag.put("gene", gene));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveLooks(tag);
        tag.put("items", items.serializeNBT(registries));
        tag.putByte("pace", (byte) pace);
        tag.putByte("mode", (byte) mode);
        tag.putByte("area", (byte) area);
        tag.putBoolean("left", left);
        tag.putBoolean("powered", powered);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Gene.CODEC.parse(NbtOps.INSTANCE, tag.getCompound("gene")).ifSuccess(loaded -> gene = loaded);
        if (tag.contains("items")) {
            items.deserializeNBT(registries, tag.getCompound("items"));
            pace = Math.clamp(tag.getByte("pace"), 0, PACES.length - 1);
            mode = tag.getByte("mode") & 3;
            area = Math.max(0, tag.getByte("area"));
            left = tag.getBoolean("left");
            powered = tag.getBoolean("powered");
            owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveLooks(tag);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
