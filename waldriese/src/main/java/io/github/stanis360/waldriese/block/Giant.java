package io.github.stanis360.waldriese.block;

import io.github.stanis360.waldriese.Upgrade;
import io.github.stanis360.waldriese.WaldContent;
import io.github.stanis360.waldriese.entity.GiantEntity;
import io.github.stanis360.waldriese.entity.GiantEntity.Doing;
import io.github.stanis360.waldriese.logic.GiantMath;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Ein Riese der Herde. Alles Wichtige steht hier im Nest, die Figur in der Welt zeigt es nur. */
public final class Giant {
    enum Task { TREE, REAP, SOW, HOME, REST }

    private static final int THINK_EVERY = 5;
    private static final int SIT_AFTER = 80;
    private static final int RETRY_FULL = 20;
    /** Spätestens nach dieser Zeit bringt er die Ernte heim, auch wenn noch Platz im Korb ist. */
    private static final int TRIP_TICKS = 600;
    /** So viele Stapel gibt er je Tick ab. */
    private static final int UNLOAD_STACKS = 4;

    final Basket basket = new Basket();
    String name;
    int growth;
    int look;
    Vec3 pos;
    @Nullable
    private GiantEntity entity;
    private final Deque<BlockPos> path = new ArrayDeque<>();
    @Nullable
    private Task task;
    @Nullable
    private BlockPos target;
    private boolean working;
    private int timer;
    private int workTicks;
    private int idle;
    private int trip;
    private float yaw;

    Giant(String name, int look, Vec3 pos) {
        this.name = name;
        this.look = look;
        this.pos = pos;
    }

    public int stage() {
        return GiantMath.stage(growth);
    }

    public int cargo() {
        return basket.total();
    }

    @Nullable
    public GiantEntity entity() {
        return entity;
    }

    /** Das Feld, um das er sich gerade kümmert, damit kein zweiter hinläuft. */
    @Nullable
    BlockPos claimed() {
        return task == Task.TREE || task == Task.REAP || task == Task.SOW ? target : null;
    }

    @Nullable
    Task task() {
        return task;
    }

    void dismiss() {
        if (entity != null) {
            entity.discard();
            entity = null;
        }
    }

    void forgetTask() {
        task = null;
        target = null;
        working = false;
        path.clear();
    }

    void tick(NestBlockEntity nest, ServerLevel level, int index) {
        trip = basket.total() == 0 ? 0 : trip + 1;
        if (nest.forest().tiles().isEmpty()) {
            forgetTask();
            pos = nest.getBlockPos().above().getBottomCenter();
            show(nest, level, Doing.SIT, 0);
            return;
        }
        if (task == null) {
            stepOntoSoil(nest);
            if (idle == 0 || (level.getGameTime() + index) % THINK_EVERY == 0) {
                choose(nest, level, index);
            }
            if (task == null) {
                show(nest, level, ++idle > SIT_AFTER ? Doing.SIT : Doing.STAND, 0);
                return;
            }
        }
        if (target == null) {
            forgetTask();
        } else if (working) {
            face(target.getCenter(), 25);
            work(nest, level);
        } else {
            walk(nest, level);
        }
    }

    private void choose(NestBlockEntity nest, ServerLevel level, int index) {
        BlockPos rest = nest.restingPlace(index);
        boolean full = basket.total() >= GiantMath.capacity(stage()) || basket.total() > 0 && trip > TRIP_TICKS;
        if (!nest.paused() && !full && nest.claim(level, this)) {
            return;
        }
        if (basket.total() > 0) {
            assign(nest, Task.HOME, rest);
        } else if (horizontal(rest.getCenter()) > 1.2) {
            assign(nest, Task.REST, rest);
        }
    }

    /** Schickt ihn los. Gibt es keinen Weg dorthin, bleibt er stehen. */
    boolean assign(NestBlockEntity nest, Task task, BlockPos target) {
        path.clear();
        BlockPos here = nest.forest().nearest(pos);
        if (here == null) {
            return false;
        }
        path.addAll(nest.forest().path(pos, here, target));
        if (path.isEmpty()) {
            return false;
        }
        this.task = task;
        this.target = target;
        working = false;
        idle = 0;
        return true;
    }

    /** Frisch geschlüpft, oder jemand hat ihm den Boden weggenommen: Er stellt sich aufs nächste Feld. */
    private void stepOntoSoil(NestBlockEntity nest) {
        BlockPos under = nest.forest().at(Mth.floor(pos.x), Mth.floor(pos.z));
        if (under == null || Math.abs(under.getY() + 1 - pos.y) > 1.5) {
            pos = nest.forest().nearest(pos).above().getBottomCenter();
        }
    }

    private double horizontal(Vec3 to) {
        return Math.hypot(to.x - pos.x, to.z - pos.z);
    }

    private void walk(NestBlockEntity nest, ServerLevel level) {
        double enough = switch (task) {
            case REST -> 0.3;
            case HOME -> 0.5;
            default -> GiantMath.reach(stage());
        };
        double step = GiantMath.speed(stage(), nest.level(Upgrade.SWIFT));
        while (step > 0 && !path.isEmpty() && horizontal(target.getCenter()) > enough) {
            BlockPos next = path.peek();
            if (!nest.forest().contains(next)) {
                // Unterwegs hat sich der Wald geändert, neu überlegen.
                forgetTask();
                return;
            }
            Vec3 to = next.getCenter();
            double distance = horizontal(to);
            if (distance <= step) {
                pos = new Vec3(to.x, pos.y, to.z);
                step -= distance;
                path.poll();
            } else {
                pos = pos.add((to.x - pos.x) / distance * step, 0, (to.z - pos.z) / distance * step);
                step = 0;
            }
            face(to, 18);
        }
        BlockPos under = nest.forest().at(Mth.floor(pos.x), Mth.floor(pos.z));
        if (under != null) {
            pos = new Vec3(pos.x, Mth.approach((float) pos.y, under.getY() + 1, 0.25f), pos.z);
        }
        if (path.isEmpty() || horizontal(target.getCenter()) <= enough) {
            arrive(nest, level);
        } else {
            show(nest, level, Doing.WALK, 0);
        }
    }

    private void arrive(NestBlockEntity nest, ServerLevel level) {
        int swift = nest.level(Upgrade.SWIFT);
        timer = 0;
        switch (task) {
            case REST -> {
                forgetTask();
                face(nest.getBlockPos().getCenter(), 360);
                show(nest, level, Doing.STAND, 0);
                return;
            }
            case HOME -> {
                target = nest.getBlockPos();
                workTicks = 0;
            }
            case TREE -> {
                if (!nest.isTree(level, target)) {
                    forgetTask();
                    return;
                }
                workTicks = GiantMath.pullTicks(stage(), swift);
            }
            default -> workTicks = GiantMath.handTicks(stage(), swift);
        }
        working = true;
        show(nest, level, switch (task) {
            case TREE -> Doing.PULL;
            case HOME -> Doing.UNLOAD;
            default -> Doing.HAND;
        }, workTicks);
    }

    private void work(NestBlockEntity nest, ServerLevel level) {
        timer++;
        if (task == Task.HOME) {
            if (basket.total() == 0) {
                forgetTask();
            } else if (!nest.isFull() || timer % RETRY_FULL == 0) {
                nest.setFull(!basket.empty(UNLOAD_STACKS, nest::deliver) && basket.total() > 0);
            }
            if (entity != null) {
                entity.showCargo(basket.total(), GiantMath.capacity(stage()), basket.log());
            }
            return;
        }
        if (task == Task.TREE && timer == workTicks * 2 / 5) {
            nest.fell(level, this, target, workTicks - timer);
        } else if (task != Task.TREE && timer == workTicks / 2) {
            nest.tend(level, this, target);
        }
        if (timer >= workTicks) {
            forgetTask();
        }
    }

    void grow(NestBlockEntity nest, ServerLevel level, int amount) {
        int before = stage();
        growth = (int) Math.min(Integer.MAX_VALUE / 2, (long) growth + amount);
        if (stage() > before) {
            nest.celebrate(level, this);
        }
    }

    private void face(Vec3 to, float turn) {
        if (horizontal(to) > 0.05) {
            yaw = Mth.approachDegrees(yaw, (float) Math.toDegrees(Math.atan2(-(to.x - pos.x), to.z - pos.z)), turn);
        }
    }

    private void show(NestBlockEntity nest, ServerLevel level, Doing doing, int ticks) {
        if (!level.isLoaded(BlockPos.containing(pos))) {
            return;
        }
        if (entity == null || entity.isRemoved()) {
            entity = new GiantEntity(WaldContent.GIANT.get(), level);
            entity.attach(nest, this);
            entity.moveTo(pos.x, pos.y, pos.z, yaw, 0);
            level.addFreshEntity(entity);
        }
        entity.moveTo(pos.x, pos.y, pos.z, yaw, 0);
        entity.show(stage(), look, doing, ticks);
        entity.showCargo(basket.total(), GiantMath.capacity(stage()), basket.log());
        if (entity.getCustomName() == null || !entity.getCustomName().getString().equals(name)) {
            entity.setCustomName(Component.literal(name));
        }
    }

    public CompoundTag save(BlockPos nest, HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Name", name);
        tag.putInt("Growth", growth);
        tag.putInt("Look", look);
        tag.put("Basket", basket.save(registries));
        tag.putDouble("X", pos.x - nest.getX());
        tag.putDouble("Y", pos.y - nest.getY());
        tag.putDouble("Z", pos.z - nest.getZ());
        return tag;
    }

    static Giant load(CompoundTag tag, BlockPos nest, HolderLookup.Provider registries) {
        Giant giant = new Giant(tag.getString("Name"), tag.getInt("Look"),
                new Vec3(nest.getX() + tag.getDouble("X"), nest.getY() + tag.getDouble("Y"), nest.getZ() + tag.getDouble("Z")));
        giant.growth = tag.getInt("Growth");
        giant.basket.load(tag.getList("Basket", Tag.TAG_COMPOUND), registries);
        return giant;
    }
}
