package io.github.stanis360.sternengiesserei.block;

import io.github.stanis360.sternengiesserei.Content;
import io.github.stanis360.sternengiesserei.FoundryConfig;
import io.github.stanis360.sternengiesserei.Sternengiesserei;
import io.github.stanis360.sternengiesserei.cast.AlloyRecipe;
import io.github.stanis360.sternengiesserei.cast.Melting;
import io.github.stanis360.sternengiesserei.cast.Refining;
import io.github.stanis360.sternengiesserei.logic.FoundryMath;
import io.github.stanis360.sternengiesserei.logic.Metal;
import io.github.stanis360.sternengiesserei.menu.CrucibleMenu;
import io.github.stanis360.sternengiesserei.net.CrucibleAction;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/** Der ganze Tiegel: Er merkt sich seine Wände, schmilzt, mischt und fängt Sternschnuppen. */
public final class CrucibleBlockEntity extends BlockEntity {
    public static final int INPUTS = 9;
    public static final int FUEL = INPUTS;
    public static final int SLOTS = INPUTS + 1;
    /** So lange fliegt eine Sternschnuppe, bis sie eintaucht. */
    public static final int STAR_FLIGHT = 24;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FUEL ? isFuel(stack) : level == null || Melting.of(level, stack) != null;
        }

        @Override
        protected void onContentsChanged(int slot) {
            touch();
        }
    };
    private final List<FluidStack> metals = new ArrayList<>();
    private final Set<ResourceLocation> alloys = new HashSet<>();
    private int stage = 1;
    /** Übrige Brenndauer in Ofen-Ticks. */
    private double burn;
    private int lava;
    private boolean refining = true;
    private double starlightDebt;

    @Nullable
    private Room room;
    private List<BlockPos> shell = List.of();
    private int bellows;
    private int moonBellows;
    private int openColumns;
    private boolean recheck = true;

    private double work;
    private double needed = 1;
    private double alloyWork;
    private boolean working;
    private Status status = Status.IDLE;
    private boolean dirty;
    private int star = -1;
    private long starLands;

    /** Nur für die Anzeige, hier legt der Zeichner seinen Zustand ab. */
    @Nullable
    public Object view;
    public int clientStar = -1;
    public long clientStarTime;

    public enum Status { IDLE, WORKING, NO_FUEL, FULL, TOO_HOT }

    public CrucibleBlockEntity(BlockPos pos, BlockState state) {
        super(Content.CRUCIBLE_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- Auskunft

    public ItemStackHandler items() {
        return items;
    }

    public List<FluidStack> metals() {
        return metals;
    }

    public int stage() {
        return stage;
    }

    public int bellows() {
        return bellows;
    }

    public int moonBellows() {
        return moonBellows;
    }

    public int openColumns() {
        return openColumns;
    }

    public int lava() {
        return lava;
    }

    public double burn() {
        return burn;
    }

    public boolean refining() {
        return refining;
    }

    public Status status() {
        return status;
    }

    public boolean working() {
        return working;
    }

    /** Fortschritt des Stücks, das gerade schmilzt, von 0 bis 1. */
    public double progress() {
        return Math.min(1, work / needed);
    }

    @Nullable
    public Room room() {
        return room;
    }

    public Direction facing() {
        return getBlockState().getValue(CrucibleBlock.FACING);
    }

    public int capacity() {
        return room == null ? 0 : FoundryMath.capacity(stage, room.blocks());
    }

    public int total() {
        int sum = 0;
        for (FluidStack metal : metals) {
            sum += metal.getAmount();
        }
        return sum;
    }

    public int amount(Fluid fluid) {
        for (FluidStack metal : metals) {
            if (metal.is(fluid)) {
                return metal.getAmount();
            }
        }
        return 0;
    }

    /** Barren-Portionen pro Sekunde. */
    public double speed() {
        return FoundryMath.speed(stage, bellows - moonBellows, moonBellows) * FoundryConfig.SPEED.get();
    }

    public double fuelPerPortion() {
        return FoundryMath.fuel(stage) * FoundryConfig.FUEL.get();
    }

    public boolean mixes(ResourceLocation alloy) {
        return alloys.contains(alloy);
    }

    static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(null) > 0;
    }

    int signal() {
        int capacity = capacity();
        int total = total();
        return total == 0 || capacity == 0 ? 0 : 1 + Math.min(14, (int) (14L * total / capacity));
    }

    boolean isUntouched() {
        for (int i = 0; i < SLOTS; i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                return false;
            }
        }
        return stage == 1 && metals.isEmpty() && lava == 0 && alloys.isEmpty() && refining;
    }

    /** Was für den Tiegel noch zu bauen ist, leer sobald er steht. */
    public List<BlockPos> missing() {
        if (level == null || room != null) {
            return List.of();
        }
        return Room.plan(level, worldPosition, facing()).shell().stream()
                .filter(pos -> !pos.equals(worldPosition) && !(pos.getY() < worldPosition.getY() ? Room.isFloor(level, pos) : Room.isWall(level, pos))).toList();
    }

    // ---------------------------------------------------------------- Bauen

    void recheck() {
        recheck = true;
    }

    private void check() {
        recheck = false;
        Room found = Room.find(level, worldPosition, facing(), pos -> Crucibles.free(this, pos));
        if (found == null ? room != null : !found.equals(room)) {
            boolean first = room == null;
            setRoom(found);
            if (found != null && first && level instanceof ServerLevel server) {
                server.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 0.7f);
                for (BlockPos pos : shell) {
                    server.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.4, 0.4, 0.4, 0.01);
                }
                award("crucible");
            }
            touch();
        }
        if (room == null) {
            working = false;
            return;
        }
        int pumps = 0;
        int moon = 0;
        for (BlockPos pos : shell) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState state = level.getBlockState(pos.relative(side));
                if (state.getBlock() instanceof BellowsBlock && state.getValue(BellowsBlock.FACING) == side) {
                    pumps++;
                    moon += state.is(Content.MOON_BELLOWS) ? 1 : 0;
                }
            }
        }
        pumps = Math.min(pumps, FoundryMath.MAX_BELLOWS);
        moon = Math.min(moon, pumps);
        int open = 0;
        for (int x = room.min().getX(); x <= room.max().getX(); x++) {
            for (int z = room.min().getZ(); z <= room.max().getZ(); z++) {
                open += level.canSeeSky(new BlockPos(x, room.max().getY() + 1, z)) ? 1 : 0;
            }
        }
        if (pumps != bellows || moon != moonBellows || open != openColumns) {
            bellows = pumps;
            moonBellows = moon;
            openColumns = open;
            touch();
        }
        link();
        light(total() > 0);
    }

    private void setRoom(@Nullable Room next) {
        if (!level.isClientSide) {
            light(false);
        }
        shell.forEach(pos -> Crucibles.unlink(this, pos));
        List<BlockPos> old = shell;
        room = next;
        shell = next == null ? List.of() : next.shell();
        link();
        if (!level.isClientSide) {
            old.forEach(level::invalidateCapabilities);
            shell.forEach(level::invalidateCapabilities);
        }
    }

    private void link() {
        for (BlockPos pos : shell) {
            if (pos.equals(worldPosition) || Room.isWall(level, pos)) {
                Crucibles.link(this, pos);
            }
        }
    }

    /** Lässt die Scheiben mitleuchten, sobald Metall dahinter steht. */
    private void light(boolean on) {
        for (BlockPos pos : shell) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Content.GLASS) && state.getValue(FoundryGlassBlock.LIT) != on) {
                level.setBlock(pos, state.setValue(FoundryGlassBlock.LIT, on), 2 | 16);
            }
        }
    }

    @Override
    public void setRemoved() {
        if (level != null) {
            shell.forEach(pos -> Crucibles.unlink(this, pos));
        }
        super.setRemoved();
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        recheck = true;
    }

    // ---------------------------------------------------------------- Takt

    void clientTick() {
        if (level.getGameTime() % 10 == 0) {
            link();
        }
        if (room != null && total() > 0 && level.random.nextInt(6) == 0) {
            var random = level.random;
            double x = room.min().getX() + random.nextDouble() * room.width();
            double z = room.min().getZ() + random.nextDouble() * room.depth();
            double y = surface();
            level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.LAVA : ParticleTypes.SMOKE, x, y + 0.1, z, 0, 0.02, 0);
            if (random.nextInt(12) == 0) {
                level.playLocalSound(x, y, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.4f, 0.8f + random.nextFloat() * 0.3f, false);
            }
        }
    }

    /** Höhe der Oberfläche in der Welt. */
    public double surface() {
        return room == null ? 0 : room.min().getY() + Math.min(1, total() / (double) Math.max(1, capacity())) * (room.height() - 0.1);
    }

    void serverTick() {
        long time = level.getGameTime();
        if (recheck || (time + worldPosition.hashCode()) % 20 == 0) {
            check();
        }
        if (room != null) {
            melt();
            alloy();
            stars(time);
            if (time % 5 == 0) {
                swallow();
            }
            if (time % 10 == 0) {
                burnVisitors();
            }
        }
        BlockState state = getBlockState();
        if (state.getValue(CrucibleBlock.LIT) != working && time % 10 == 0 || state.getValue(CrucibleBlock.LEVEL) != stage) {
            level.setBlock(worldPosition, state.setValue(CrucibleBlock.LIT, working).setValue(CrucibleBlock.LEVEL, stage), 3);
        }
        if (dirty && time % 4 == 0) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, state, state, 2);
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
            light(total() > 0);
        }
    }

    private void touch() {
        dirty = true;
        setChanged();
    }

    private void melt() {
        Status next = Status.IDLE;
        double budget = speed() / 20;
        work += budget;
        boolean melted = false;
        for (int slot = 0; slot < INPUTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            Melting.Melt melt = Melting.of(level, stack);
            if (melt == null) {
                continue;
            }
            if (melt.level() > stage) {
                next = next == Status.IDLE ? Status.TOO_HOT : next;
                continue;
            }
            boolean light = refining && melt.ore() && amount(Content.molten(Metal.STARLIGHT)) >= starlight(melt, stack.getCount());
            int out = melt.output(stage, light);
            int room = (capacity() - total()) / Math.max(1, out);
            // Wer den Tiegel kleiner umbaut, hat danach mehr Metall darin, als hineinpasst.
            if (room <= 0) {
                next = Status.FULL;
                continue;
            }
            double fuel = fuelPerPortion() * melt.work();
            if (!heat(fuel)) {
                next = Status.NO_FUEL;
                break;
            }
            next = Status.WORKING;
            needed = melt.work();
            int count = Math.min(Math.min(stack.getCount(), room), (int) Math.min(64, work / needed + 1e-9));
            if (count == 0) {
                break;
            }
            heat(fuel * count);
            count = fuel <= 0 ? count : Math.min(count, (int) (burn / fuel + 1e-9));
            burn -= fuel * count;
            work -= needed * count;
            if (light) {
                double debt = starlightDebt + FoundryMath.starlight(stage) * melt.amount() / FoundryMath.INGOT * count;
                starlightDebt = debt - Math.floor(debt);
                take(Content.molten(Metal.STARLIGHT), (int) debt);
            }
            add(new FluidStack(melt.fluid(), out * count));
            items.extractItem(slot, count, false);
            melted = true;
            if (work < needed) {
                break;
            }
        }
        // Angesparte Arbeit verfällt, sonst käme nach einer Pause alles auf einmal.
        work = next == Status.WORKING ? Math.min(work, Math.max(needed, budget)) : 0;
        boolean works = next == Status.WORKING;
        if (melted) {
            award("melt");
        }
        if (works || status != next || working != works) {
            dirty = true;
        }
        status = next;
        working = works;
    }

    private int starlight(Melting.Melt melt, int count) {
        return (int) Math.ceil(FoundryMath.starlight(stage) * melt.amount() / FoundryMath.INGOT * count + 1);
    }

    /** Legt Brennstoff nach, bis {@code amount} da ist. */
    private boolean heat(double amount) {
        while (burn < amount) {
            if (lava > 0) {
                int use = Math.min(lava, (int) Math.ceil((amount - burn) / FoundryMath.TICKS_PER_LAVA));
                lava -= use;
                burn += use * FoundryMath.TICKS_PER_LAVA;
                continue;
            }
            ItemStack stack = items.getStackInSlot(FUEL);
            int time = stack.isEmpty() ? 0 : stack.getBurnTime(null);
            if (time <= 0) {
                return false;
            }
            ItemStack rest = stack.getCraftingRemainingItem();
            items.extractItem(FUEL, 1, false);
            if (!rest.isEmpty()) {
                if (items.getStackInSlot(FUEL).isEmpty()) {
                    items.setStackInSlot(FUEL, rest);
                } else {
                    eject(rest);
                }
            }
            burn += time;
        }
        return true;
    }

    private void eject(ItemStack stack) {
        Vec3 at = worldPosition.relative(facing()).getCenter();
        ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, stack);
        level.addFreshEntity(entity);
    }

    private void alloy() {
        if (alloys.isEmpty() || metals.size() < 2) {
            alloyWork = 0;
            return;
        }
        alloyWork = Math.min(alloyWork + speed() * FoundryMath.INGOT * 2 / 20, speed() * FoundryMath.INGOT + 200);
        for (ResourceLocation id : alloys) {
            RecipeHolder<?> holder = level.getRecipeManager().byKey(id).orElse(null);
            if (holder == null || !(holder.value() instanceof AlloyRecipe recipe) || recipe.level() > stage) {
                continue;
            }
            int divisor = recipe.divisor();
            int out = recipe.result().getAmount() / divisor;
            int count = (int) (alloyWork / out);
            int in = 0;
            for (FluidStack input : recipe.inputs()) {
                count = Math.min(count, amount(input.getFluid()) / (input.getAmount() / divisor));
                in += input.getAmount() / divisor;
            }
            if (out > in) {
                count = Math.min(count, (capacity() - total()) / (out - in));
            }
            if (count <= 0) {
                continue;
            }
            for (FluidStack input : recipe.inputs()) {
                take(input.getFluid(), input.getAmount() / divisor * count);
            }
            add(recipe.result().copyWithAmount(out * count));
            alloyWork -= out * count;
            Metal metal = Content.metal(recipe.result().getFluid());
            award("alloy");
            if (metal != null && metal.own) {
                award(metal.id());
            }
        }
    }

    // ---------------------------------------------------------------- Sternschnuppen

    private void stars(long time) {
        if (star >= 0) {
            if (time >= starLands) {
                land();
            }
        } else if (openColumns > 0 && Refining.isStarry(level)) {
            double chance = FoundryConfig.STARS.get() / FoundryMath.starInterval(openColumns);
            if (level.random.nextDouble() < chance) {
                throwStar();
            }
        }
    }

    /** Lässt eine Sternschnuppe in den Tiegel fallen. */
    public void throwStar() {
        if (room == null) {
            return;
        }
        List<Integer> open = new ArrayList<>();
        for (int i = 0; i < room.columns(); i++) {
            if (level.canSeeSky(column(i))) {
                open.add(i);
            }
        }
        if (open.isEmpty()) {
            return;
        }
        star = open.get(level.random.nextInt(open.size()));
        starLands = level.getGameTime() + STAR_FLIGHT;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, star);
    }

    /** Der Block über der Öffnung, in den der Stern Nummer {@code i} fällt. */
    public BlockPos column(int i) {
        return new BlockPos(room.min().getX() + i % room.width(), room.max().getY() + 1, room.min().getZ() + i / room.width());
    }

    private void land() {
        BlockPos at = column(Math.min(star, room.columns() - 1));
        star = -1;
        int gained = Math.min(FoundryMath.star(stage), capacity() - total());
        if (gained > 0) {
            add(Content.molten(Metal.STARLIGHT, gained));
            award("star");
        }
        ServerLevel server = (ServerLevel) level;
        double y = surface() + 0.2;
        server.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, y, at.getZ() + 0.5, 30, 0.2, 0.1, 0.2, 0.12);
        server.sendParticles(ParticleTypes.FIREWORK, at.getX() + 0.5, y, at.getZ() + 0.5, 12, 0.1, 0.1, 0.1, 0.15);
        server.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5f, 1.4f);
        server.playSound(null, at, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.BLOCKS, 0.6f, 1.2f);
    }

    @Override
    public boolean triggerEvent(int id, int value) {
        if (id == 1) {
            if (level.isClientSide) {
                clientStar = value;
                clientStarTime = level.getGameTime();
            }
            return true;
        }
        return super.triggerEvent(id, value);
    }

    // ---------------------------------------------------------------- Was hineinfällt

    private void swallow() {
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, room.box().expandTowards(0, 0.3, 0))) {
            ItemStack stack = entity.getItem();
            if (Melting.of(level, stack) == null) {
                // Was nicht schmilzt, fliegt vor dem Feuerloch wieder heraus.
                Vec3 out = worldPosition.relative(facing()).getCenter();
                entity.setPos(out.x, out.y, out.z);
                entity.setDeltaMovement(Vec3.atLowerCornerOf(facing().getNormal()).scale(0.15));
                continue;
            }
            ItemStack rest = ItemHandlerHelper.insertItem(new InputsOnly(), stack.copy(), false);
            if (rest.getCount() != stack.getCount()) {
                level.playSound(null, entity.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3f, 1.6f);
                if (rest.isEmpty()) {
                    entity.discard();
                } else {
                    entity.setItem(rest);
                }
            }
        }
    }

    private void burnVisitors() {
        float damage = FoundryConfig.DAMAGE.get().floatValue();
        if (damage <= 0 || total() == 0) {
            return;
        }
        double surface = surface();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, room.box().inflate(-0.05))) {
            if (entity.getY() < surface && !entity.fireImmune() && !entity.hasEffect(MobEffects.FIRE_RESISTANCE)) {
                entity.igniteForSeconds(2);
                entity.hurt(level.damageSources().lava(), damage);
            }
        }
    }

    // ---------------------------------------------------------------- Metall

    /** Gibt zurück, wie viel hineinpasste. */
    public int add(FluidStack fluid) {
        int amount = Math.min(fluid.getAmount(), capacity() - total());
        if (amount <= 0) {
            return 0;
        }
        touch();
        for (FluidStack metal : metals) {
            if (FluidStack.isSameFluidSameComponents(metal, fluid)) {
                metal.grow(amount);
                return amount;
            }
        }
        metals.add(fluid.copyWithAmount(amount));
        return amount;
    }

    public int take(Fluid fluid, int amount) {
        for (int i = 0; i < metals.size(); i++) {
            FluidStack metal = metals.get(i);
            if (metal.is(fluid)) {
                int taken = Math.min(amount, metal.getAmount());
                metal.shrink(taken);
                if (metal.isEmpty()) {
                    metals.remove(i);
                }
                if (taken > 0) {
                    touch();
                }
                return taken;
            }
        }
        return 0;
    }

    /** Was ein Zapfhahn ohne eigene Einstellung ausgibt: die unterste Schicht, die sich gießen lässt. */
    @Nullable
    Fluid bottom() {
        for (FluidStack metal : metals) {
            if (!metal.is(Content.molten(Metal.STARLIGHT))) {
                return metal.getFluid();
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Bedienung

    void open(Player player) {
        if (level.isClientSide) {
            return;
        }
        if (room == null) {
            check();
        }
        if (room == null) {
            int missing = missing().size();
            player.displayClientMessage(Component.translatable(missing > 0 ? "message.sternengiesserei.missing" : "message.sternengiesserei.blocked", missing), true);
            return;
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new CrucibleMenu(id, inventory, this), Component.translatable("block.sternengiesserei.crucible")),
                worldPosition);
    }

    /** Eimer leeren, Bauteile einsetzen. Gibt zurück, ob etwas damit gemacht wurde. */
    boolean useByHand(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.is(Items.LAVA_BUCKET)) {
            return room != null && (level.isClientSide || FluidUtil.interactWithFluidHandler(player, hand, fluids()));
        }
        if (room == null && stack.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().is(Content.WALLS)) {
            if (!level.isClientSide) {
                build(stack, item, player);
            }
            return true;
        }
        return false;
    }

    /** Setzt die nächsten fehlenden Blöcke aus der Hand an ihren Platz. */
    private void build(ItemStack stack, BlockItem item, Player player) {
        int placed = 0;
        for (BlockPos pos : missing()) {
            if (stack.isEmpty()) {
                break;
            }
            if (!level.getBlockState(pos).canBeReplaced() || !level.mayInteract(player, pos)
                    || !level.isUnobstructed(item.getBlock().defaultBlockState(), pos, CollisionContext.empty())) {
                continue;
            }
            level.setBlock(pos, Block.updateFromNeighbourShapes(item.getBlock().defaultBlockState(), level, pos), 3);
            stack.consume(1, player);
            placed++;
        }
        if (placed > 0) {
            SoundType sound = item.getBlock().defaultBlockState().getSoundType();
            level.playSound(null, worldPosition, sound.getPlaceSound(), SoundSource.BLOCKS, 1, 0.9f);
        }
        check();
        if (room == null) {
            open(player);
        }
    }

    public void act(Player player, CrucibleAction action) {
        int index = action.index();
        switch (action.op()) {
            case BOTTOM -> {
                if (index > 0 && index < metals.size()) {
                    metals.addFirst(metals.remove(index));
                }
            }
            case SPILL -> {
                if (index >= 0 && index < metals.size()) {
                    metals.remove(index);
                    level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 0.8f);
                }
            }
            case REFINE -> refining = !refining;
            case ALLOY -> {
                if (!alloys.remove(action.alloy()) && level.getRecipeManager().byKey(action.alloy()).map(r -> r.value() instanceof AlloyRecipe).orElse(false)) {
                    alloys.add(action.alloy());
                }
            }
            case UPGRADE -> upgrade();
        }
        touch();
    }

    public boolean canUpgrade() {
        return stage < FoundryMath.MAX_LEVEL && amount(Content.molten(Metal.forUpgrade(stage))) >= FoundryMath.upgradeCost(stage);
    }

    private void upgrade() {
        if (!canUpgrade()) {
            return;
        }
        take(Content.molten(Metal.forUpgrade(stage)), FoundryMath.upgradeCost(stage));
        stage++;
        ServerLevel server = (ServerLevel) level;
        server.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8f, 0.6f + stage * 0.15f);
        for (BlockPos pos : shell) {
            server.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.5, 0.5, 0.5, 0.03);
        }
        award("stage_" + stage);
    }

    /** Für Tests und Bilder. */
    public void cheat(int stage, double burn) {
        this.stage = stage;
        this.burn = burn;
        touch();
    }

    private void award(String name) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        AdvancementHolder advancement = server.getServer().getAdvancements().get(Sternengiesserei.id(name));
        if (advancement == null) {
            return;
        }
        for (ServerPlayer player : server.players()) {
            if (player.blockPosition().closerThan(worldPosition, 48) && !player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                player.getAdvancements().award(advancement, "done");
            }
        }
    }

    // ---------------------------------------------------------------- Anschlüsse

    private final class InputsOnly implements IItemHandler {
        @Override
        public int getSlots() {
            return INPUTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    }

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
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Heraus kommen nur leere Eimer aus dem Brennstoff-Fach.
            return slot == FUEL && !isFuel(items.getStackInSlot(FUEL)) ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return items.isItemValid(slot, stack);
        }
    };

    public IItemHandler automation() {
        return automation;
    }

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            return metals.size() + 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            if (tank == metals.size()) {
                return lava == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.LAVA, lava);
            }
            return tank < metals.size() ? metals.get(tank).copy() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == metals.size() ? FoundryMath.LAVA_TANK : capacity();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.is(Fluids.LAVA) || Content.metal(stack.getFluid()) != null;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.is(Fluids.LAVA)) {
                int amount = Math.min(resource.getAmount(), FoundryMath.LAVA_TANK - lava);
                if (action.execute() && amount > 0) {
                    lava += amount;
                    touch();
                }
                return amount;
            }
            if (resource.isEmpty() || Content.metal(resource.getFluid()) == null) {
                return 0;
            }
            return action.execute() ? add(resource) : Math.clamp(capacity() - total(), 0, resource.getAmount());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            int amount = Math.min(resource.getAmount(), amount(resource.getFluid()));
            if (amount <= 0) {
                return FluidStack.EMPTY;
            }
            if (action.execute()) {
                take(resource.getFluid(), amount);
            }
            return resource.copyWithAmount(amount);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            Fluid bottom = bottom();
            return bottom == null || maxDrain <= 0 ? FluidStack.EMPTY : drain(new FluidStack(bottom, maxDrain), action);
        }
    };

    public IFluidHandler fluids() {
        return fluids;
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("items", items.serializeNBT(registries));
        ListTag fluids = new ListTag();
        for (FluidStack metal : metals) {
            fluids.add(metal.save(registries));
        }
        tag.put("metals", fluids);
        ListTag mixing = new ListTag();
        alloys.forEach(id -> mixing.add(StringTag.valueOf(id.toString())));
        tag.put("alloys", mixing);
        tag.putInt("stage", stage);
        tag.putDouble("burn", burn);
        tag.putInt("lava", lava);
        tag.putBoolean("refining", refining);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("items"));
        metals.clear();
        for (Tag fluid : tag.getList("metals", Tag.TAG_COMPOUND)) {
            FluidStack.parse(registries, fluid).filter(f -> !f.isEmpty()).ifPresent(metals::add);
        }
        alloys.clear();
        for (Tag id : tag.getList("alloys", Tag.TAG_STRING)) {
            ResourceLocation alloy = ResourceLocation.tryParse(id.getAsString());
            if (alloy != null) {
                alloys.add(alloy);
            }
        }
        stage = Math.clamp(tag.getInt("stage"), 1, FoundryMath.MAX_LEVEL);
        burn = tag.getDouble("burn");
        lava = tag.getInt("lava");
        refining = !tag.contains("refining") || tag.getBoolean("refining");
        if (tag.contains("status")) {
            status = Status.values()[Math.clamp(tag.getInt("status"), 0, Status.values().length - 1)];
            working = status == Status.WORKING;
            work = tag.getDouble("work");
            needed = Math.max(0.01, tag.getDouble("needed"));
            bellows = tag.getInt("bellows");
            moonBellows = tag.getInt("moon_bellows");
            openColumns = tag.getInt("open");
            Room next = tag.contains("room") ? new Room(corner(tag.getIntArray("room"), 0), corner(tag.getIntArray("room"), 3)) : null;
            if (level != null && level.isClientSide && (next == null ? room != null : !next.equals(room))) {
                setRoom(next);
            } else if (level == null) {
                // Beim ersten Paket kennt der Block seine Welt noch nicht, verbunden wird im nächsten Takt.
                room = next;
                shell = next == null ? List.of() : next.shell();
            }
        }
    }

    private static BlockPos corner(int[] values, int at) {
        return new BlockPos(values[at], values[at + 1], values[at + 2]);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putInt("status", status.ordinal());
        tag.putDouble("work", work);
        tag.putDouble("needed", needed);
        tag.putInt("bellows", bellows);
        tag.putInt("moon_bellows", moonBellows);
        tag.putInt("open", openColumns);
        if (room != null) {
            tag.putIntArray("room", new int[] {room.min().getX(), room.min().getY(), room.min().getZ(), room.max().getX(), room.max().getY(), room.max().getZ()});
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
