package io.github.stanis360.schleimlabor.block;

import io.github.stanis360.schleimlabor.Awards;
import io.github.stanis360.schleimlabor.Content;
import io.github.stanis360.schleimlabor.LabConfig;
import io.github.stanis360.schleimlabor.item.SampleItem;
import io.github.stanis360.schleimlabor.item.SlimeItem;
import io.github.stanis360.schleimlabor.logic.Genes;
import io.github.stanis360.schleimlabor.logic.SlimeMath;
import io.github.stanis360.schleimlabor.logic.Species;
import io.github.stanis360.schleimlabor.menu.JarMenu;
import io.github.stanis360.schleimlabor.net.JarAction;
import io.github.stanis360.schleimlabor.work.Work;
import io.github.stanis360.schleimlabor.work.Works;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidActionResult;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.PlayerMainInvWrapper;
import org.jetbrains.annotations.Nullable;

/** Ein Schleimglas: Darin wohnt ein Schleim und arbeitet. */
public final class JarBlockEntity extends BlockEntity {
    public static final int INPUTS = 3;
    public static final int TANKS = 2;
    /** Von allein holt sich ein Schleim nur so viel Nährgel, damit für die Nachbarn etwas übrig bleibt. */
    private static final int GEL_ON_ITS_OWN = 16;
    private static final int GEL_ROOM = 256;
    private static final int TRADE_EVERY = 8;
    /** So viele Fächer einer Kiste sieht sich ein Schleim auf einmal an. */
    private static final int LOOK_AT = 256;

    public enum Status { EMPTY, HATCHING, WORKING, WAITING, FULL, RESTING }

    private ItemStack slime = ItemStack.EMPTY;
    private int hatched;
    private final Pile[] in = new Pile[INPUTS];
    private final FluidStack[] tanks = new FluidStack[TANKS];
    private final Pile gel = new Pile();
    private final Pile out = new Pile();
    private FluidStack outFluid = FluidStack.EMPTY;
    private final SideMode[] sides = new SideMode[6];
    @Nullable
    private ResourceLocation order;
    @Nullable
    private ResourceLocation current;
    private double progress;
    private double extraItems;
    private double extraFluid;
    private int fed;
    private Status status = Status.EMPTY;

    @Nullable
    private Work work;
    private boolean search = true;
    private int rest;
    private boolean dirty;
    private int turn;
    private int praise;

    /** Nur für die Anzeige. */
    public float yaw;
    public float yawBefore;
    public float shownProgress;
    public int age;

    public JarBlockEntity(BlockPos pos, BlockState state) {
        super(Content.JAR_ENTITY.get(), pos, state);
        for (int i = 0; i < INPUTS; i++) {
            in[i] = new Pile();
        }
        Arrays.fill(tanks, FluidStack.EMPTY);
        Arrays.fill(sides, SideMode.AUTO);
    }

    // ---------------------------------------------------------------- Auskunft

    public ItemStack slime() {
        return slime;
    }

    @Nullable
    public Species species() {
        return SlimeItem.species(slime);
    }

    public Genes genes() {
        return Content.genes(slime);
    }

    public Pile input(int slot) {
        return in[slot];
    }

    public FluidStack tank(int tank) {
        return tanks[tank];
    }

    public Pile gel() {
        return gel;
    }

    public Pile output() {
        return out;
    }

    public FluidStack outputFluid() {
        return outFluid;
    }

    public Status status() {
        return status;
    }

    public boolean isFed() {
        return fed > 0;
    }

    @Nullable
    public ResourceLocation order() {
        return order;
    }

    /** Woran er gerade arbeitet, auch auf der Seite des Spielers bekannt. */
    @Nullable
    public Work current() {
        Species species = species();
        ResourceLocation id = current != null ? current : order;
        return species == null || id == null || level == null ? null : Works.of(level, species).get(id);
    }

    public float hatching() {
        return hatched / (float) SlimeMath.HATCH_TICKS;
    }

    public SideMode side(Direction side) {
        return sides[side.get3DDataValue()];
    }

    /** Was „Von selbst“ auf dieser Seite gerade bedeutet. */
    public SideMode effective(Direction side) {
        SideMode mode = side(side);
        if (mode != SideMode.AUTO) {
            return mode;
        }
        BlockState state = level.getBlockState(worldPosition.relative(side));
        return state.is(Content.CHESTS) ? SideMode.BOTH : state.is(Content.GETS) ? SideMode.GIVE : SideMode.OFF;
    }

    public int itemRoom() {
        return SlimeMath.itemRoom(genes().size());
    }

    public int fluidRoom() {
        return SlimeMath.fluidRoom(genes().size());
    }

    public int growGel() {
        return cost(SlimeMath.growGel(genes().size()));
    }

    public int growPlastic() {
        return cost(SlimeMath.growPlastic(genes().size()));
    }

    private static int cost(int base) {
        return base == 0 ? 0 : (int) Math.round(base * LabConfig.GROWING.get());
    }

    boolean isUntouched() {
        return slime.isEmpty() && gel.isEmpty() && out.isEmpty() && outFluid.isEmpty() && Arrays.stream(in).allMatch(Pile::isEmpty)
                && Arrays.stream(tanks).allMatch(FluidStack::isEmpty) && order == null && Arrays.stream(sides).allMatch(mode -> mode == SideMode.AUTO);
    }

    int signal() {
        return out.isEmpty() ? 0 : 1 + (int) (14L * Math.min(out.count(), itemRoom()) / itemRoom());
    }

    // ---------------------------------------------------------------- Takt

    void clientTick() {
        age++;
        yawBefore = yaw;
        Player near = level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 7, false);
        // Schaut Besucher an, sonst träumt er vor sich hin.
        float wanted = near == null ? Mth.sin((age + worldPosition.hashCode() % 400) / 60f) * 70 + (worldPosition.hashCode() & 3) * 90
                : (float) Math.toDegrees(Math.atan2(near.getX() - worldPosition.getX() - 0.5, near.getZ() - worldPosition.getZ() - 0.5));
        yaw += Mth.wrapDegrees(wanted - yaw) * 0.12f;
        Work now = current();
        if (status == Status.WORKING && now != null) {
            double step = pace() / now.time();
            shownProgress = step >= 0.2 ? 1 : (float) ((shownProgress + step) % 1);
        } else {
            shownProgress = 0;
        }
        if (status == Status.WORKING && level.random.nextInt(24) == 0) {
            level.addParticle(isFed() ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.ITEM_SLIME, worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6,
                    worldPosition.getY() + 0.75, worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.02, 0);
        }
    }

    private double pace() {
        Species species = species();
        return species == null ? 0 : SlimeMath.speed(species, genes(), isFed()) * LabConfig.SPEED.get();
    }

    void serverTick() {
        if (slime.getItem() instanceof SampleItem sample) {
            hatch(sample);
        } else if (species() != null) {
            if (rest > 0) {
                rest--;
            } else {
                toil(species());
            }
            if ((level.getGameTime() + worldPosition.hashCode()) % TRADE_EVERY == 0) {
                trade();
            }
        } else {
            show(Status.EMPTY);
        }
        // Wer das Menü offen hat, bekommt es flüssig zu sehen.
        if (dirty && (level.getGameTime() % 10 == 0 || level.getGameTime() % 2 == 0 && watched())) {
            dirty = false;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private boolean watched() {
        for (Player player : level.players()) {
            if (player.containerMenu instanceof JarMenu menu && menu.jar == this) {
                return true;
            }
        }
        return false;
    }

    private void touch() {
        dirty = true;
        setChanged();
    }

    private void show(Status now) {
        if (status != now) {
            status = now;
            touch();
        }
    }

    private void hatch(SampleItem sample) {
        show(Status.HATCHING);
        hatched += Math.max(1, (int) Math.round(LabConfig.BREEDING.get()));
        if (hatched >= SlimeMath.HATCH_TICKS) {
            setSlime(Content.slime(sample.species, Genes.START));
            ((ServerLevel) level).sendParticles(ParticleTypes.ITEM_SLIME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 20, 0.2, 0.2, 0.2, 0.05);
            level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1, 1.3f);
            Awards.near(level, worldPosition, "hatched");
        } else if (hatched % 20 == 0) {
            touch();
        }
    }

    private void setSlime(ItemStack stack) {
        slime = stack;
        hatched = 0;
        fed = 0;
        progress = 0;
        work = null;
        current = null;
        search = true;
        if (order != null && (species() == null || Works.of(level, species()).get(order) == null)) {
            order = null;
        }
        touch();
    }

    // ---------------------------------------------------------------- Arbeiten

    private void toil(Species species) {
        if (search) {
            search = false;
            if (work == null || !ready(work) || order != null && !order.equals(work.id())) {
                Work found = find(species);
                if (found != work) {
                    work = found;
                    progress = 0;
                }
                ResourceLocation id = found == null ? null : found.id();
                if (!Objects.equals(id, current)) {
                    current = id;
                    touch();
                }
            }
        }
        if (work == null) {
            show(Status.WAITING);
            return;
        }
        int room = room(work);
        if (room <= 0) {
            show(Status.FULL);
            return;
        }
        if (fed > 0) {
            fed--;
        } else if (!gel.isEmpty()) {
            gel.take(1);
            fed = SlimeMath.snack(genes());
            touch();
        }
        show(Status.WORKING);
        progress += pace() / work.time();
        int ops = (int) Math.min(progress, 1 << 20);
        if (ops <= 0) {
            return;
        }
        int possible = Math.min(room, stock(work));
        int now = Math.min(ops, possible);
        progress = now < ops ? 0 : progress - now;
        if (work.spreads()) {
            now = Gardening.sweep((ServerLevel) level, worldPosition, SlimeMath.reach(genes().size()), Math.min(now, 64));
            if (now == 0) {
                rest = 20;
                show(Status.RESTING);
            }
        }
        perform(work, now);
        if (now > 0 && praise-- <= 0) {
            praise = 50;
            Awards.work(level, worldPosition, work);
        }
    }

    @Nullable
    private Work find(Species species) {
        Works.Skills skills = Works.of(level, species);
        if (order != null) {
            Work wanted = skills.get(order);
            return wanted != null && ready(wanted) ? wanted : null;
        }
        for (Pile pile : in) {
            if (!pile.isEmpty()) {
                for (Work candidate : skills.startingWith(pile.kind().getItem())) {
                    if (!candidate.manual() && ready(candidate)) {
                        return candidate;
                    }
                }
            }
        }
        for (Work candidate : skills.fluidOnly()) {
            if (!candidate.manual() && ready(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean ready(Work work) {
        return stock(work) > 0;
    }

    /** Für wie viele Durchgänge die Zutaten reichen. */
    private int stock(Work work) {
        int ops = Integer.MAX_VALUE;
        for (SizedIngredient ingredient : work.items()) {
            Pile pile = pile(ingredient);
            ops = Math.min(ops, pile == null ? 0 : pile.count() / ingredient.count());
        }
        for (SizedFluidIngredient ingredient : work.fluids()) {
            int tank = tankWith(ingredient);
            int amount = tank < 0 ? 0 : tanks[tank].getAmount() / ingredient.amount();
            ops = Math.min(ops, work.keepFluids() && amount > 0 ? Integer.MAX_VALUE : amount);
        }
        return ops;
    }

    @Nullable
    private Pile pile(SizedIngredient ingredient) {
        for (Pile pile : in) {
            if (!pile.isEmpty() && pile.count() >= ingredient.count() && ingredient.ingredient().test(pile.kind())) {
                return pile;
            }
        }
        return null;
    }

    private int tankWith(SizedFluidIngredient ingredient) {
        for (int i = 0; i < TANKS; i++) {
            if (!tanks[i].isEmpty() && ingredient.ingredient().test(tanks[i])) {
                return i;
            }
        }
        return -1;
    }

    /** Wie viele Durchgänge noch in die Ausgabe passen. */
    private int room(Work work) {
        int ops = Integer.MAX_VALUE;
        if (!work.result().isEmpty()) {
            ops = out.fits(work.result()) ? (itemRoom() - out.count()) / work.result().getCount() : 0;
        }
        if (!work.resultFluid().isEmpty()) {
            boolean fits = outFluid.isEmpty() || FluidStack.isSameFluidSameComponents(outFluid, work.resultFluid());
            ops = Math.min(ops, fits ? (fluidRoom() - outFluid.getAmount()) / work.resultFluid().getAmount() : 0);
        }
        return ops;
    }

    private void perform(Work work, int ops) {
        if (ops <= 0) {
            return;
        }
        for (SizedIngredient ingredient : work.items()) {
            Pile pile = pile(ingredient);
            if (pile != null) {
                pile.take(ops * ingredient.count());
            }
        }
        if (!work.keepFluids()) {
            for (SizedFluidIngredient ingredient : work.fluids()) {
                int tank = tankWith(ingredient);
                if (tank >= 0) {
                    tanks[tank] = shrink(tanks[tank], ops * ingredient.amount());
                }
            }
        }
        double rate = work.bonus() ? SlimeMath.bonus(genes()) * LabConfig.BONUS.get() : 0;
        if (!work.result().isEmpty()) {
            extraItems += rate * ops * work.result().getCount();
            int extra = (int) extraItems;
            extraItems -= extra;
            out.add(work.result(), ops * work.result().getCount() + extra);
        }
        if (!work.resultFluid().isEmpty()) {
            extraFluid += rate * ops * work.resultFluid().getAmount();
            int extra = (int) extraFluid;
            extraFluid -= extra;
            outFluid = work.resultFluid().copyWithAmount(outFluid.getAmount() + ops * work.resultFluid().getAmount() + extra);
        }
        search = true;
        touch();
    }

    private static FluidStack shrink(FluidStack stack, int amount) {
        int left = stack.getAmount() - amount;
        return left <= 0 ? FluidStack.EMPTY : stack.copyWithAmount(left);
    }

    // ---------------------------------------------------------------- Vorräte annehmen

    /** In welches Fach ein Gegenstand gehört, oder -1. */
    private int slotFor(ItemStack stack) {
        Species species = species();
        if (stack.isEmpty() || species == null) {
            return -1;
        }
        Works.Skills skills = Works.of(level, species);
        if (order != null) {
            Work wanted = skills.get(order);
            return wanted == null ? -1 : slotFor(stack, wanted);
        }
        if (!skills.wants(stack)) {
            return -1;
        }
        int free = -1;
        for (int i = 0; i < INPUTS; i++) {
            if (in[i].isEmpty()) {
                free = free < 0 ? i : free;
            } else if (in[i].fits(stack)) {
                return i;
            }
        }
        return free;
    }

    /** Mit Auftrag hat jede Zutat ihr festes Fach, damit nichts verstopft. */
    private int slotFor(ItemStack stack, Work wanted) {
        for (int i = 0; i < wanted.items().size(); i++) {
            if (wanted.items().get(i).ingredient().test(stack) && in[i].fits(stack)) {
                return i;
            }
        }
        return -1;
    }

    /** Nimmt so viel wie möglich an und sagt, wie viel das war. */
    public int offer(ItemStack stack, int amount, boolean byHand, boolean simulate) {
        if (stack.is(Content.GEL) && species() != null) {
            int room = Math.min(amount, (byHand ? GEL_ROOM : GEL_ON_ITS_OWN) - gel.count());
            if (room > 0 && !simulate) {
                gel.add(stack, room);
                touch();
            }
            return Math.max(0, room);
        }
        int slot = slotFor(stack);
        if (slot < 0) {
            return 0;
        }
        int room = Math.min(amount, itemRoom() - in[slot].count());
        if (room > 0 && !simulate) {
            in[slot].add(stack, room);
            search = true;
            touch();
        }
        return Math.max(0, room);
    }

    public int offer(FluidStack fluid, boolean simulate) {
        Species species = species();
        if (fluid.isEmpty() || species == null) {
            return 0;
        }
        Works.Skills skills = Works.of(level, species);
        Work wanted = order == null ? null : skills.get(order);
        boolean welcome = wanted == null ? skills.wants(fluid) : wanted.fluids().stream().anyMatch(i -> i.ingredient().test(fluid));
        if (!welcome) {
            return 0;
        }
        int tank = -1;
        for (int i = 0; i < TANKS; i++) {
            if (!tanks[i].isEmpty() && FluidStack.isSameFluidSameComponents(tanks[i], fluid)) {
                tank = i;
                break;
            } else if (tanks[i].isEmpty() && tank < 0) {
                tank = i;
            }
        }
        int room = tank < 0 ? 0 : Math.min(fluid.getAmount(), fluidRoom() - tanks[tank].getAmount());
        if (room > 0 && !simulate) {
            tanks[tank] = fluid.copyWithAmount(tanks[tank].getAmount() + room);
            search = true;
            touch();
        }
        return Math.max(0, room);
    }

    // ---------------------------------------------------------------- Handel mit den Nachbarn

    private void trade() {
        turn = (turn + 1) % 6;
        boolean reserved = passOn();
        for (int i = 0; i < 6; i++) {
            Direction side = Direction.from3DDataValue((turn + i) % 6);
            SideMode mode = effective(side);
            BlockPos next = worldPosition.relative(side);
            if (mode == SideMode.OFF || !level.isLoaded(next) || level.getBlockEntity(next) instanceof JarBlockEntity) {
                continue;
            }
            IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, next, side.getOpposite());
            if (items != null) {
                if (mode.gives() && !out.isEmpty() && !(reserved && mode.takes())) {
                    give(items);
                }
                if (mode.takes()) {
                    take(items);
                }
            }
            IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, next, side.getOpposite());
            if (fluids != null) {
                if (mode.gives() && !outFluid.isEmpty()) {
                    int moved = fluids.fill(outFluid.copy(), IFluidHandler.FluidAction.EXECUTE);
                    if (moved > 0) {
                        outFluid = shrink(outFluid, moved);
                        touch();
                    }
                }
                if (mode.takes()) {
                    take(fluids);
                }
            }
        }
    }

    /**
     * Beliefert zuerst die Nachbarschleime.
     *
     * @return ob einer von ihnen das Ergebnis weiterverarbeitet. Dann kommt es nicht in die Kiste, aus der dieser Schleim auch holt.
     */
    private boolean passOn() {
        boolean reserved = false;
        for (int i = 0; i < 6; i++) {
            Direction side = Direction.from3DDataValue((turn + i) % 6);
            BlockPos next = worldPosition.relative(side);
            if (effective(side).gives() && level.isLoaded(next) && level.getBlockEntity(next) instanceof JarBlockEntity neighbour) {
                reserved |= !out.isEmpty() && !out.kind().is(Content.GEL) && neighbour.slotFor(out.kind()) >= 0 && neighbour.needs(out.kind());
                pass(neighbour);
            }
        }
        return reserved;
    }

    /** Ein Brauschleim nimmt jeden Trank. Damit zwei davon sich nichts hin und her reichen, muss er eine passende Zutat dafür haben. */
    private boolean needs(ItemStack stack) {
        if (species() != Species.BREW || order != null || !stack.has(DataComponents.POTION_CONTENTS)) {
            return true;
        }
        for (Pile pile : in) {
            for (Work candidate : Works.of(level, Species.BREW).startingWith(pile.kind().getItem())) {
                if (candidate.items().size() > 1 && candidate.items().get(1).ingredient().test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Von Glas zu Glas, ganz ohne Rohr. */
    private void pass(JarBlockEntity neighbour) {
        if (!out.isEmpty() && neighbour.needs(out.kind())) {
            int moved = neighbour.offer(out.kind(), out.count(), false, false);
            if (moved > 0) {
                out.take(moved);
                touch();
                Awards.near(level, worldPosition, "passed");
            }
        }
        if (!outFluid.isEmpty()) {
            int moved = neighbour.offer(outFluid, false);
            if (moved > 0) {
                outFluid = shrink(outFluid, moved);
                touch();
            }
        }
    }

    private void give(IItemHandler items) {
        int budget = Math.min(out.count(), 64 * 64);
        while (budget > 0) {
            ItemStack stack = out.kind().copyWithCount(Math.min(budget, out.kind().getMaxStackSize()));
            int moved = stack.getCount() - ItemHandlerHelper.insertItemStacked(items, stack, false).getCount();
            if (moved <= 0) {
                return;
            }
            out.take(moved);
            budget -= moved;
            touch();
            if (out.isEmpty()) {
                return;
            }
        }
    }

    private void take(IItemHandler items) {
        int slots = Math.min(items.getSlots(), LOOK_AT);
        for (int slot = 0; slot < slots; slot++) {
            ItemStack seen = items.getStackInSlot(slot);
            if (seen.isEmpty()) {
                continue;
            }
            int wish = Math.min(offer(seen, wish(seen), false, true), seen.getCount());
            while (wish > 0) {
                ItemStack got = items.extractItem(slot, wish, false);
                if (got.isEmpty()) {
                    break;
                }
                int stored = offer(got, got.getCount(), false, false);
                if (stored < got.getCount()) {
                    ItemHandlerHelper.insertItemStacked(items, got.copyWithCount(got.getCount() - stored), false);
                    break;
                }
                wish -= got.getCount();
            }
        }
    }

    /** Holt nur halb voll nach, damit andere auch etwas abbekommen. */
    private int wish(ItemStack seen) {
        int slot = seen.is(Content.GEL) ? -1 : slotFor(seen);
        return slot < 0 ? GEL_ON_ITS_OWN : Math.max(0, Math.max(itemRoom() / 2, 32) - in[slot].count());
    }

    private void take(IFluidHandler fluids) {
        for (int i = 0; i < fluids.getTanks(); i++) {
            FluidStack seen = fluids.getFluidInTank(i);
            int wish = offer(seen, true);
            if (wish > 0) {
                FluidStack got = fluids.drain(seen.copyWithAmount(wish), IFluidHandler.FluidAction.EXECUTE);
                offer(got, false);
            }
        }
    }

    // ---------------------------------------------------------------- Bedienung

    boolean useByHand(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.getItem() instanceof SlimeItem || stack.getItem() instanceof SampleItem) {
            if (!slime.isEmpty()) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("message.schleimlabor.jar.taken"), true);
                }
            } else if (!level.isClientSide) {
                setSlime(stack.consumeAndReturn(1, player));
                level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 1.1f);
            }
            return true;
        }
        if (stack.is(Content.GEL) && species() != null) {
            if (!level.isClientSide) {
                int moved = offer(stack, stack.getCount(), true, false);
                stack.consume(moved, player);
                if (moved > 0) {
                    level.playSound(null, worldPosition, SoundEvents.GENERIC_EAT, SoundSource.BLOCKS, 0.7f, 1.4f);
                }
            }
            return true;
        }
        if (stack.getCapability(Capabilities.FluidHandler.ITEM) != null) {
            if (!level.isClientSide) {
                FluidUtil.interactWithFluidHandler(player, hand, byHand);
            }
            return true;
        }
        return false;
    }

    /** Mit leerer Hand beim Schleichen kommt der Schleim heraus. */
    boolean takeOut(Player player) {
        if (slime.isEmpty()) {
            return false;
        }
        if (!level.isClientSide) {
            ItemHandlerHelper.giveItemToPlayer(player, removeSlime());
        }
        return true;
    }

    private ItemStack removeSlime() {
        ItemStack taken = slime;
        setSlime(ItemStack.EMPTY);
        level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 1, 1);
        return taken;
    }

    void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new JarMenu(id, inventory, this), getBlockState().getBlock().getName()), worldPosition);
    }

    /** Ein Klick im Menü. */
    public void act(Player player, JarAction action) {
        ItemStack held = player.containerMenu.getCarried();
        boolean half = action.value() == 1;
        switch (action.op()) {
            case INPUT -> {
                if (action.index() >= 0 && action.index() < INPUTS) {
                    if (held.isEmpty()) {
                        Pile pile = in[action.index()];
                        player.containerMenu.setCarried(pile.take(amount(pile, half)));
                        search = true;
                        work = null;
                        touch();
                    } else {
                        held.shrink(offer(held, half ? 1 : held.getCount(), true, false));
                    }
                }
            }
            case GEL -> {
                if (held.isEmpty()) {
                    player.containerMenu.setCarried(gel.take(amount(gel, half)));
                    touch();
                } else if (held.is(Content.GEL)) {
                    held.shrink(offer(held, half ? 1 : held.getCount(), true, false));
                }
            }
            case OUTPUT -> {
                if (action.value() == 2) {
                    ItemStack all = out.take(Math.min(out.count(), 27 * out.kind().getMaxStackSize()));
                    ItemStack rest = moveToPlayer(player, all);
                    out.add(rest, rest.getCount());
                } else if (held.isEmpty()) {
                    player.containerMenu.setCarried(out.take(amount(out, half)));
                } else if (!out.isEmpty() && out.fits(held)) {
                    held.grow(out.take(Math.min(out.count(), held.getMaxStackSize() - held.getCount())).getCount());
                }
                search = true;
                touch();
            }
            case SLIME -> {
                if (held.isEmpty()) {
                    if (!slime.isEmpty()) {
                        player.containerMenu.setCarried(removeSlime());
                    }
                } else if (slime.isEmpty() && (held.getItem() instanceof SlimeItem || held.getItem() instanceof SampleItem)) {
                    setSlime(held.split(1));
                }
            }
            case TANK -> {
                if (action.value() == 2) {
                    if (action.index() < TANKS) {
                        tanks[Math.max(0, action.index())] = FluidStack.EMPTY;
                    } else {
                        outFluid = FluidStack.EMPTY;
                    }
                    search = true;
                    touch();
                } else if (!held.isEmpty()) {
                    bucket(player, held);
                }
            }
            case ORDER -> {
                Species species = species();
                boolean clear = action.work().equals(JarAction.NONE);
                if (species != null && (clear || Works.of(level, species).get(action.work()) != null)) {
                    order = clear ? null : action.work();
                    work = null;
                    current = null;
                    progress = 0;
                    search = true;
                    makeRoom(player);
                    touch();
                }
            }
            case SIDE -> {
                if (action.index() >= 0 && action.index() < 6) {
                    sides[action.index()] = sides[action.index()].next(half);
                    touch();
                }
            }
            case GROW -> grow(player);
        }
    }

    private static int amount(Pile pile, boolean half) {
        int stack = Math.min(pile.count(), pile.kind().getMaxStackSize());
        return half ? (stack + 1) / 2 : stack;
    }

    private static ItemStack moveToPlayer(Player player, ItemStack stack) {
        var inventory = new PlayerMainInvWrapper(player.getInventory());
        int left = stack.getCount();
        while (left > 0) {
            ItemStack part = stack.copyWithCount(Math.min(left, stack.getMaxStackSize()));
            int moved = part.getCount() - ItemHandlerHelper.insertItemStacked(inventory, part, false).getCount();
            left -= moved;
            if (moved == 0) {
                break;
            }
        }
        return stack.copyWithCount(left);
    }

    private void bucket(Player player, ItemStack held) {
        var inventory = new PlayerMainInvWrapper(player.getInventory());
        ItemStack one = held.copyWithCount(1);
        FluidActionResult result = FluidUtil.tryEmptyContainer(one, byHand, Integer.MAX_VALUE, player, true);
        if (!result.isSuccess()) {
            result = FluidUtil.tryFillContainer(one, byHand, Integer.MAX_VALUE, player, true);
        }
        if (result.isSuccess()) {
            held.shrink(1);
            if (held.isEmpty()) {
                player.containerMenu.setCarried(result.getResult());
            } else {
                ItemStack rest = ItemHandlerHelper.insertItemStacked(inventory, result.getResult(), false);
                if (!rest.isEmpty()) {
                    player.drop(rest, false);
                }
            }
        }
    }

    /** Was zum neuen Auftrag nicht passt, geht an den Spieler zurück oder rückt ins richtige Fach. */
    private void makeRoom(Player player) {
        Pile[] old = in.clone();
        for (int i = 0; i < INPUTS; i++) {
            in[i] = new Pile();
        }
        for (Pile pile : old) {
            if (pile.isEmpty()) {
                continue;
            }
            int slot = slotFor(pile.kind());
            if (slot >= 0 && in[slot].isEmpty()) {
                in[slot] = pile;
                continue;
            }
            ItemStack rest = moveToPlayer(player, pile.shown());
            if (!rest.isEmpty()) {
                // Kein Platz im Inventar: Es bleibt liegen, wo noch ein Fach frei ist.
                for (int i = INPUTS - 1; i >= 0; i--) {
                    if (in[i].isEmpty()) {
                        in[i].add(rest, rest.getCount());
                        break;
                    }
                }
            }
        }
        Work wanted = order == null || species() == null ? null : Works.of(level, species()).get(order);
        if (wanted != null) {
            for (int i = 0; i < TANKS; i++) {
                FluidStack fluid = tanks[i];
                if (!fluid.isEmpty() && wanted.fluids().stream().noneMatch(f -> f.ingredient().test(fluid))) {
                    tanks[i] = FluidStack.EMPTY;
                }
            }
        }
    }

    public boolean canPay(Player player) {
        return player.hasInfiniteMaterials() || count(player, Content.GEL.get()) + gel.count() >= growGel() && count(player, Content.PLASTIC.get()) >= growPlastic();
    }

    private static int count(Player player, Item item) {
        return player.getInventory().countItem(item);
    }

    private void grow(Player player) {
        if (species() == null || genes().size() >= SlimeMath.MAX_SIZE || !canPay(player)) {
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            int fromJar = gel.take(growGel()).getCount();
            int plastic = growPlastic();
            int gelLeft = growGel() - fromJar;
            // Eine 0 würde hier nur zählen und nichts nehmen, das passt.
            player.getInventory().clearOrCountMatchingItems(s -> s.is(Content.GEL), gelLeft, player.inventoryMenu.getCraftSlots());
            player.getInventory().clearOrCountMatchingItems(s -> s.is(Content.PLASTIC), plastic, player.inventoryMenu.getCraftSlots());
        }
        Genes grown = genes().withSize(genes().size() + 1);
        slime = slime.copy();
        slime.set(Content.GENES.get(), grown);
        search = true;
        touch();
        level.playSound(null, worldPosition, SoundEvents.SLIME_JUMP, SoundSource.BLOCKS, 1, 1.2f - grown.size() * 0.15f);
        ((ServerLevel) level).sendParticles(ParticleTypes.ITEM_SLIME, worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 24, 0.25, 0.25, 0.25, 0.05);
        if (player instanceof ServerPlayer serverPlayer) {
            Awards.give(serverPlayer, "grown");
            if (grown.size() == SlimeMath.MAX_SIZE) {
                Awards.give(serverPlayer, "giant");
            }
        }
    }

    // ---------------------------------------------------------------- Anschlüsse

    /** Fächer 0 bis 2 sind Zutaten, 3 ist Nährgel, 4 die Ausgabe. */
    private final IItemHandler automation = new IItemHandler() {
        @Override
        public int getSlots() {
            return INPUTS + 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < INPUTS ? in[slot].shown() : slot == INPUTS ? gel.shown() : out.shown();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            int moved = offer(stack, stack.getCount(), false, simulate);
            return moved == 0 ? stack : moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != INPUTS + 1 || out.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int count = Math.min(Math.min(amount, out.count()), out.kind().getMaxStackSize());
            if (simulate) {
                return out.kind().copyWithCount(count);
            }
            touch();
            return out.take(count);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == INPUTS ? GEL_ON_ITS_OWN : itemRoom();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Content.GEL) ? slot == INPUTS && species() != null : slot < INPUTS && slotFor(stack) == slot;
        }
    };

    private final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            return TANKS + 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return (tank < TANKS ? tanks[tank] : outFluid).copy();
        }

        @Override
        public int getTankCapacity(int tank) {
            return fluidRoom();
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank < TANKS && species() != null && Works.of(level, species()).wants(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return offer(resource, action.simulate());
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.isSameFluidSameComponents(resource, outFluid) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (outFluid.isEmpty() || maxDrain <= 0) {
                return FluidStack.EMPTY;
            }
            FluidStack taken = outFluid.copyWithAmount(Math.min(maxDrain, outFluid.getAmount()));
            if (action.execute()) {
                outFluid = shrink(outFluid, taken.getAmount());
                touch();
            }
            return taken;
        }
    };

    /** Mit dem Eimer bekommt man auch wieder heraus, was man hineingekippt hat. */
    private final IFluidHandler byHand = new IFluidHandler() {
        @Override
        public int getTanks() {
            return fluids.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return fluids.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return fluids.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return fluids.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return fluids.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            FluidStack taken = fluids.drain(resource, action);
            for (int i = 0; i < TANKS && taken.isEmpty(); i++) {
                if (FluidStack.isSameFluidSameComponents(tanks[i], resource)) {
                    taken = fromTank(i, resource.getAmount(), action);
                }
            }
            return taken;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack taken = fluids.drain(maxDrain, action);
            for (int i = 0; i < TANKS && taken.isEmpty(); i++) {
                taken = fromTank(i, maxDrain, action);
            }
            return taken;
        }

        private FluidStack fromTank(int tank, int amount, FluidAction action) {
            if (tanks[tank].isEmpty()) {
                return FluidStack.EMPTY;
            }
            FluidStack taken = tanks[tank].copyWithAmount(Math.min(amount, tanks[tank].getAmount()));
            if (action.execute()) {
                tanks[tank] = shrink(tanks[tank], taken.getAmount());
                search = true;
                touch();
            }
            return taken;
        }
    };

    public IItemHandler automation() {
        return automation;
    }

    public IFluidHandler fluids() {
        return fluids;
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("slime", slime.saveOptional(registries));
        tag.putInt("hatched", hatched);
        ListTag inputs = new ListTag();
        for (Pile pile : in) {
            inputs.add(pile.save(registries));
        }
        tag.put("in", inputs);
        ListTag fluidTags = new ListTag();
        for (FluidStack fluid : tanks) {
            fluidTags.add(fluid.saveOptional(registries));
        }
        tag.put("tanks", fluidTags);
        tag.put("gel", gel.save(registries));
        tag.put("out", out.save(registries));
        tag.put("out_fluid", outFluid.saveOptional(registries));
        tag.putIntArray("sides", Arrays.stream(sides).mapToInt(Enum::ordinal).toArray());
        if (order != null) {
            tag.putString("order", order.toString());
        }
        if (current != null) {
            tag.putString("current", current.toString());
        }
        tag.putDouble("progress", progress);
        tag.putDouble("extra_items", extraItems);
        tag.putDouble("extra_fluid", extraFluid);
        tag.putInt("fed", fed);
        tag.putString("status", status.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        slime = ItemStack.parseOptional(registries, tag.getCompound("slime"));
        hatched = tag.getInt("hatched");
        ListTag inputs = tag.getList("in", Tag.TAG_COMPOUND);
        for (int i = 0; i < INPUTS; i++) {
            in[i].load(inputs.getCompound(i), registries);
        }
        ListTag fluidTags = tag.getList("tanks", Tag.TAG_COMPOUND);
        for (int i = 0; i < TANKS; i++) {
            tanks[i] = FluidStack.parseOptional(registries, fluidTags.getCompound(i));
        }
        gel.load(tag.getCompound("gel"), registries);
        out.load(tag.getCompound("out"), registries);
        outFluid = FluidStack.parseOptional(registries, tag.getCompound("out_fluid"));
        int[] modes = tag.getIntArray("sides");
        for (int i = 0; i < Math.min(6, modes.length); i++) {
            sides[i] = SideMode.values()[Math.clamp(modes[i], 0, SideMode.values().length - 1)];
        }
        order = tag.contains("order") ? ResourceLocation.tryParse(tag.getString("order")) : null;
        current = tag.contains("current") ? ResourceLocation.tryParse(tag.getString("current")) : null;
        progress = tag.getDouble("progress");
        extraItems = tag.getDouble("extra_items");
        extraFluid = tag.getDouble("extra_fluid");
        fed = tag.getInt("fed");
        status = Arrays.stream(Status.values()).filter(s -> s.name().equalsIgnoreCase(tag.getString("status"))).findFirst().orElse(Status.EMPTY);
        search = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
