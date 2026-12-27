package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.Shape;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.net.FxPayload;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Wirkt einen selbst zusammengesetzten Zauber. Zuerst sucht die Form ihre Ziele, dann arbeiten die Farben der Reihe nach darauf.
 * Was dabei abgebaut wird, wandert von Stern zu Stern weiter: Rot schmilzt es, Grün sät daraus nach, Violett lagert es ein.
 */
public final class OwnCasting {
    private static final TagKey<Block> GROWS = TagKey.create(Registries.BLOCK, Sternweber.id("grows"));
    /** Boden, auf dem man steht. Eine Ader daraus risse ein Loch in die Insel. */
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, Sternweber.id("ground"));
    private static final int KITE_RADIUS = 2;
    private static final int TRAP_TICKS = 600;
    private static final int TRAP_PULSE = 40;
    private static final double JUMP = 9;
    private static final int BLESSING_TICKS = 1200;

    /**
     * Wer den Zauber wirkt.
     *
     * @param player  für ein Sternenauge ein Stellvertreter des Besitzers
     * @param storage Ziel für violette Sterne, wird bei jedem Gebrauch neu gesucht, weil die Kiste inzwischen weg sein kann
     */
    public record Caster(ServerLevel level, ServerPlayer player, boolean eye, Vec3 origin, Vec3 look, LoomBlockEntity loom,
                         Supplier<@Nullable IItemHandler> storage) {
        int power(StarColor color) {
            return loom.ownLevel() + (loom.sky().focus() == color ? StarMath.FOCUS_BONUS : 0);
        }
    }

    private final Caster caster;
    private final ServerLevel level;
    private final OwnSpell spell;
    private final List<BlockPos> blocks = new ArrayList<>();
    private final List<LivingEntity> entities = new ArrayList<>();
    private final List<ItemStack> loot = new ArrayList<>();
    private final Map<BlockPos, BlockState> harvested = new HashMap<>();
    private Vec3 center;
    private Direction face = Direction.UP;
    private boolean hitSomething = true;
    private boolean goldUsed;
    private boolean teleported;
    private boolean worked;

    private OwnCasting(Caster caster, OwnSpell spell) {
        this.caster = caster;
        this.level = caster.level;
        this.spell = spell;
        this.center = caster.origin;
    }

    public static int cooldown(Shape shape) {
        return shape == Shape.HOURGLASS ? 40 : shape == Shape.CHAIN ? 8 : 15;
    }

    /** @return null wenn der Zauber etwas bewirkt hat, sonst der Name der Meldung */
    @Nullable
    public static String cast(Caster caster, OwnSpell spell) {
        if (spell.isEmpty()) {
            return "empty_spell";
        }
        OwnCasting casting = new OwnCasting(caster, spell);
        return switch (spell.shape()) {
            case TRIANGLE -> casting.onSelf();
            case CHAIN, CROWN -> casting.along();
            case RING -> casting.around();
            case KITE -> casting.thrown();
            case HOURGLASS -> casting.trap();
        };
    }

    // ---- Formen

    private String onSelf() {
        if (caster.eye) {
            entities.addAll(level.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(8), p -> !p.isSpectator()));
        } else {
            entities.add(caster.player);
        }
        String problem = run();
        if (problem == null) {
            Vec3 at = caster.eye ? center : caster.player.position();
            FxPayload.send(level, FxPayload.Kind.NOVA, spell.colors().getFirst(), at, at.add(0, 0.2, 0), 16);
        }
        return problem;
    }

    private String along() {
        HitResult hit = aim();
        center = hit.getLocation();
        hitSomething = hit.getType() != HitResult.Type.MISS;
        int gold = spell.strength(StarColor.GOLD);
        if (hit instanceof EntityHitResult found && found.getEntity() instanceof LivingEntity target) {
            center = target.position().add(0, target.getBbHeight() * 0.6, 0);
            entities.add(target);
            if (spell.shape() == Shape.CROWN) {
                jump(target);
            }
        } else if (hit instanceof BlockHitResult block && hitSomething) {
            face = block.getDirection();
            if (spell.shape() == Shape.CROWN) {
                vein(block.getBlockPos(), gold > 0 && level.getBlockState(block.getBlockPos()).is(GROUND) ? 1
                        : StarMath.veinSize(caster.power(StarColor.GOLD), gold));
            } else {
                square(block.getBlockPos(), Math.max(0, gold - 1));
            }
        }
        String problem = run();
        if (problem == null) {
            Vec3 from = caster.eye ? caster.origin : wandTip();
            List<StarColor> colors = spell.colors();
            for (int i = 0; i < colors.size(); i++) {
                FxPayload.send(level, FxPayload.Kind.BEAM, colors.get(i), colors.get(Math.min(i + 1, colors.size() - 1)),
                        from.lerp(center, i / (double) colors.size()), from.lerp(center, (i + 1) / (double) colors.size()), 9);
            }
        }
        return problem;
    }

    /** Ungefähr dort, wo der Stern des Stabs schwebt. */
    private Vec3 wandTip() {
        double yaw = Math.toRadians(caster.player.getYRot());
        return caster.origin.add(caster.look.scale(1.1)).add(-Math.cos(yaw) * 0.45, -0.2, -Math.sin(yaw) * 0.45);
    }

    private String around() {
        int radius = StarMath.ownRadius(caster.power(spell.colors().getFirst()), spell.strength(StarColor.GOLD));
        collectArea(radius);
        String problem = run();
        if (problem == null) {
            Vec3 ground = center.add(0, caster.eye ? 0 : -1.2, 0);
            for (int i = 0; i < Math.min(3, spell.steps().size()); i++) {
                StarColor color = spell.steps().get(i).color();
                int ticks = (int) Math.ceil(radius / 0.28);
                Tasks.later(i * 4, () -> FxPayload.send(level, FxPayload.Kind.NOVA, color, ground, ground, ticks));
            }
        }
        return problem;
    }

    private String thrown() {
        HitResult hit = aim();
        Vec3 at = hit.getLocation();
        int fly = Math.clamp((int) (at.distanceTo(caster.origin) / 2), 3, 20);
        FxPayload.send(level, FxPayload.Kind.STAR, spell.colors().getFirst(), caster.origin.add(caster.look), at, fly);
        Tasks.later(fly, () -> {
            center = at;
            hitSomething = hit.getType() != HitResult.Type.MISS;
            if (hit instanceof BlockHitResult block && hitSomething) {
                face = block.getDirection();
                int radius = KITE_RADIUS - 1 + spell.strength(StarColor.GOLD);
                for (BlockPos pos : BlockPos.betweenClosed(block.getBlockPos().offset(-radius, -radius, -radius), block.getBlockPos().offset(radius, radius, radius))) {
                    if (pos.distSqr(block.getBlockPos()) <= radius * radius + 0.5) {
                        blocks.add(pos.immutable());
                    }
                }
            }
            entities.addAll(level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(KITE_RADIUS + 1.5), OwnCasting::isTarget));
            run();
            for (int i = 0; i < Math.min(3, spell.steps().size()); i++) {
                FxPayload.send(level, FxPayload.Kind.NOVA, spell.steps().get(i).color(), at, at.add(0, 0.1 + i * 0.5, 0), 12);
            }
            level.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2f, 0.8f);
        });
        return null;
    }

    private String trap() {
        HitResult hit = aim();
        if (hit.getType() == HitResult.Type.MISS) {
            return "no_target";
        }
        Vec3 at = hit instanceof BlockHitResult block ? Vec3.atCenterOf(block.getBlockPos().relative(block.getDirection())) : hit.getLocation().add(0, 0.5, 0);
        List<OwnSpell.Step> steps = spell.steps();
        int radius = StarMath.ownRadius(caster.power(steps.getFirst().color()), spell.strength(StarColor.GOLD));
        Tasks.run(TRAP_TICKS, tick -> {
            if (tick % TRAP_PULSE != 0 || !caster.eye && caster.player.hasDisconnected()) {
                return;
            }
            OwnCasting pulse = new OwnCasting(caster, spell);
            pulse.center = at;
            pulse.collectArea(radius);
            pulse.run();
            FxPayload.send(level, FxPayload.Kind.NOVA, steps.get(tick / TRAP_PULSE % steps.size()).color(), at, at.add(0, -0.3, 0), (int) Math.ceil(radius / 0.28));
        });
        return null;
    }

    private HitResult aim() {
        double reach = StarMath.ownReach(caster.power(spell.colors().getFirst()));
        Vec3 from = caster.origin;
        Vec3 to = from.add(caster.look.scale(reach));
        boolean water = spell.colors().getFirst() == StarColor.BLUE;
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE,
                water ? ClipContext.Fluid.SOURCE_ONLY : ClipContext.Fluid.NONE, caster.player));
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, caster.player, from, block.getLocation(),
                new AABB(from, block.getLocation()).inflate(1.5), OwnCasting::isTarget, 0.5f);
        return entity != null ? entity : block;
    }

    private static boolean isTarget(Entity entity) {
        return entity instanceof LivingEntity living && living.isAlive() && !entity.isSpectator()
                && (living instanceof Player || living instanceof Animal || Zap.isEnemy(living));
    }

    private void collectArea(int radius) {
        Harvest.disc(BlockPos.containing(center), radius).forEach(blocks::add);
        entities.addAll(level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius, 3, radius), OwnCasting::isTarget));
    }

    private void jump(LivingEntity first) {
        int jumps = 2 + caster.power(spell.colors().getFirst());
        LivingEntity last = first;
        for (int i = 0; i < jumps; i++) {
            Vec3 from = last.position();
            LivingEntity next = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(JUMP),
                    e -> isTarget(e) && Zap.isEnemy(e) == Zap.isEnemy(first) && !entities.contains(e)).stream()
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
            if (next == null) {
                return;
            }
            FxPayload.send(level, FxPayload.Kind.BOLT, spell.colors().getLast(), from.add(0, 1, 0), next.position().add(0, 1, 0), 8);
            entities.add(next);
            last = next;
        }
    }

    /** Alle gleichen Blöcke, die zusammenhängen, etwa eine Erzader oder ein Baumstamm. */
    private void vein(BlockPos start, int limit) {
        Block wanted = level.getBlockState(start).getBlock();
        Set<BlockPos> seen = new HashSet<>(Set.of(start));
        Deque<BlockPos> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty() && blocks.size() < limit) {
            BlockPos pos = open.poll();
            blocks.add(pos);
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (level.getBlockState(next).is(wanted) && !seen.contains(next)) {
                    seen.add(next.immutable());
                    open.add(next.immutable());
                }
            }
        }
    }

    private void square(BlockPos middle, int radius) {
        Direction.Axis axis = face.getAxis();
        int x = axis == Direction.Axis.X ? 0 : radius;
        int y = axis == Direction.Axis.Y ? 0 : radius;
        int z = axis == Direction.Axis.Z ? 0 : radius;
        blocks.add(middle);
        BlockPos.betweenClosed(middle.offset(-x, -y, -z), middle.offset(x, y, z)).forEach(pos -> {
            if (!pos.equals(middle)) {
                blocks.add(pos.immutable());
            }
        });
    }

    // ---- Farben

    @Nullable
    private String run() {
        String problem = null;
        for (OwnSpell.Step step : spell.steps()) {
            int power = caster.power(step.color());
            String result = switch (step.color()) {
                case RED -> heat(step.strength(), power);
                case GOLD -> force(step.strength(), power);
                case GREEN -> life(step.strength(), power);
                case BLUE -> water(step.strength(), power);
                case VIOLET -> space();
                case WHITE -> guard(step.strength(), power);
            };
            problem = problem == null ? result : problem;
        }
        for (ItemStack stack : loot) {
            give(stack);
        }
        if (!worked) {
            return problem != null ? problem : hitSomething ? "nothing_happened" : "no_target";
        }
        BlockPos at = BlockPos.containing(caster.origin);
        level.playSound(null, at, SoundEvents.ILLUSIONER_CAST_SPELL, caster.eye ? SoundSource.BLOCKS : SoundSource.PLAYERS, caster.eye ? 0.15f : 0.6f, 1.4f);
        return null;
    }

    private void give(ItemStack stack) {
        if (!stack.isEmpty()) {
            ItemEntity entity = new ItemEntity(level, center.x, center.y + 0.2, center.z, stack);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
    }

    private String heat(int strength, int power) {
        for (int i = 0; i < loot.size(); i++) {
            ItemStack raw = loot.get(i);
            var input = new SingleRecipeInput(raw);
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
            if (!raw.isEmpty() && recipe.isPresent()) {
                ItemStack result = recipe.get().value().assemble(input, level.registryAccess());
                loot.set(i, result.copyWithCount(result.getCount() * raw.getCount()));
            }
        }
        if (!goldUsed && !spell.harvestsOnly()) {
            for (BlockPos pos : blocks) {
                bake(pos);
            }
        }
        for (LivingEntity target : entities) {
            if (Zap.isEnemy(target)) {
                target.igniteForSeconds(4 + 4 * strength);
                hurt(target, StarMath.zapDamage(power) * 0.5f * strength);
            } else if (target instanceof Player player) {
                add(player, new MobEffectInstance(MobEffects.FIRE_RESISTANCE, BLESSING_TICKS * strength));
                add(player, new MobEffectInstance(MobEffects.DAMAGE_BOOST, BLESSING_TICKS, strength - 1));
            }
        }
        return null;
    }

    /** Schmilzt einen Block an Ort und Stelle, aus Sand wird Glas und aus Bruchstein Stein. */
    private void bake(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.ICE) || state.is(BlockTags.SNOW)) {
            place(pos, state.is(Blocks.ICE) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState());
            return;
        }
        if (state.isAir() || state.hasBlockEntity()) {
            return;
        }
        var input = new SingleRecipeInput(new ItemStack(state.getBlock()));
        level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).ifPresent(recipe -> {
            if (recipe.value().assemble(input, level.registryAccess()).getItem() instanceof BlockItem item) {
                place(pos, item.getBlock().defaultBlockState());
            }
        });
    }

    private String force(int strength, int power) {
        if (spell.shape() == Shape.TRIANGLE) {
            for (LivingEntity target : entities) {
                add(target, new MobEffectInstance(MobEffects.DIG_SPEED, BLESSING_TICKS, strength - 1));
            }
            return null;
        }
        goldUsed = true;
        boolean denied = false;
        for (BlockPos pos : blocks) {
            if (spell.harvestsOnly() ? !Harvest.isRipe(level, pos) : !Harvest.canBreak(level, pos, power)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            List<ItemStack> drops = Harvest.breakBlock(level, caster.player, pos, power);
            if (drops == null) {
                denied = true;
                continue;
            }
            worked = true;
            harvested.put(pos, state);
            drops.forEach(this::keep);
        }
        for (LivingEntity target : entities) {
            if (Zap.isEnemy(target)) {
                hurt(target, StarMath.zapDamage(power) * (0.5f + 0.5f * strength));
            }
        }
        return denied ? "protected" : null;
    }

    private void keep(ItemStack stack) {
        for (ItemStack there : loot) {
            if (ItemStack.isSameItemSameComponents(there, stack)) {
                int moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                there.grow(moved);
                stack.shrink(moved);
            }
        }
        if (!stack.isEmpty()) {
            loot.add(stack);
        }
    }

    private String life(int strength, int power) {
        harvested.forEach((pos, state) -> {
            BlockState young = Harvest.replanted(state);
            if (young != null && level.getBlockState(pos).isAir() && young.canSurvive(level, pos) && Harvest.takeSeed(level, pos, state, loot)) {
                place(pos, young);
            }
        });
        if (harvested.isEmpty()) {
            for (BlockPos pos : blocks) {
                // Ein Feld wächst von der getroffenen Erde nach oben.
                grow(pos, strength, power);
                if (!spell.harvestsOnly()) {
                    grow(pos.above(), strength, power);
                }
            }
        }
        for (LivingEntity target : entities) {
            if (Zap.isEnemy(target)) {
                continue;
            }
            if (target.getHealth() < target.getMaxHealth()) {
                target.heal(4 * strength + power);
                worked = true;
            }
            if (target instanceof Player) {
                add(target, new MobEffectInstance(MobEffects.REGENERATION, 200 * strength, Math.min(3, power / 4)));
            } else if (target instanceof Animal animal && animal.isBaby()) {
                animal.ageUp(60 * strength);
                worked = true;
            }
        }
        return null;
    }

    private void grow(BlockPos pos, int strength, int power) {
        for (int i = 0; i < Math.min(64, 6 * strength + 2 * power); i++) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(GROWS) || state.is(Blocks.GRASS_BLOCK) || !state.isRandomlyTicking()) {
                return;
            }
            worked = true;
            state.randomTick(level, pos, level.random);
        }
    }

    private String water(int strength, int power) {
        for (LivingEntity target : entities) {
            if (Zap.isEnemy(target)) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60 + 60 * strength, 1 + 2 * strength));
                target.setTicksFrozen(target.getTicksRequiredToFreeze() + 60 * strength);
                hurt(target, StarMath.zapDamage(power) * 0.4f * strength);
            } else {
                worked |= target.isOnFire();
                target.clearFire();
                if (target instanceof Player player) {
                    add(player, new MobEffectInstance(MobEffects.WATER_BREATHING, BLESSING_TICKS * strength));
                    add(player, new MobEffectInstance(MobEffects.MOVEMENT_SPEED, BLESSING_TICKS, strength - 1));
                }
            }
        }
        for (BlockPos pos : blocks) {
            soak(pos, strength);
        }
        if (spell.shape() == Shape.CHAIN && hitSomething && entities.isEmpty() && !goldUsed && strength == 1) {
            pour(blocks.getFirst());
        }
        return null;
    }

    private void soak(BlockPos pos, int strength) {
        BlockState state = level.getBlockState(pos);
        if (state.is(BlockTags.FIRE)) {
            place(pos, Blocks.AIR.defaultBlockState());
        } else if (state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
            place(pos, state.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        } else if (state.getFluidState().is(FluidTags.LAVA) && state.getFluidState().isSource() && !spell.harvestsOnly()) {
            place(pos, Blocks.OBSIDIAN.defaultBlockState());
        } else if (state.is(Blocks.WATER) && state.getFluidState().isSource() && strength > 1 && !spell.harvestsOnly()) {
            place(pos, Blocks.ICE.defaultBlockState());
        }
    }

    /** Füllt einen Tank oder setzt eine Wasserquelle vor den getroffenen Block. */
    private void pour(BlockPos pos) {
        IFluidHandler tank = FluidUtil.getFluidHandler(level, pos, face).orElse(null);
        if (tank != null) {
            worked |= tank.fill(new FluidStack(Fluids.WATER, 4 * FluidType.BUCKET_VOLUME), IFluidHandler.FluidAction.EXECUTE) > 0;
            return;
        }
        BlockPos front = pos.relative(face);
        BlockState state = level.getBlockState(front);
        if (!level.dimensionType().ultraWarm() && state.canBeReplaced() && !state.getFluidState().isSource()) {
            place(front, Blocks.WATER.defaultBlockState());
        }
    }

    private String space() {
        if (goldUsed || spell.shape() == Shape.RING || spell.shape() == Shape.HOURGLASS || spell.shape() == Shape.KITE) {
            store();
            return null;
        }
        if (spell.colors().contains(StarColor.WHITE) && spell.shape() == Shape.CHAIN || caster.eye || teleported) {
            return null;
        }
        return spell.shape() == Shape.TRIANGLE ? goHome() : blink();
    }

    private void store() {
        double radius = spell.harvestsOnly() ? StarMath.ownRadius(caster.power(StarColor.VIOLET), 0) : KITE_RADIUS + 1.5;
        if (!goldUsed) {
            for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(center, center).inflate(radius, 3, radius), Entity::isAlive)) {
                ItemStack rest = putAway(entity.getItem().copy());
                if (rest.getCount() == entity.getItem().getCount()) {
                    continue;
                }
                worked = true;
                if (rest.isEmpty()) {
                    entity.discard();
                } else {
                    entity.setItem(rest);
                }
            }
        }
        loot.replaceAll(this::putAway);
        loot.removeIf(ItemStack::isEmpty);
    }

    private ItemStack putAway(ItemStack stack) {
        ItemStack rest = Storage.put(caster.storage.get(), stack);
        if (!rest.isEmpty() && !caster.eye) {
            caster.player.getInventory().add(rest);
        }
        return rest;
    }

    private String blink() {
        if (!hitSomething) {
            return "no_target";
        }
        Vec3 to = blocks.isEmpty() ? center.subtract(caster.look.scale(1.2)) : Vec3.atBottomCenterOf(blocks.getFirst().relative(face));
        ServerPlayer player = caster.player;
        if (!level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(to).deflate(0.01))) {
            return "no_room";
        }
        teleport(level, to);
        return null;
    }

    private String goHome() {
        ServerLevel home = (ServerLevel) caster.loom.getLevel();
        BlockPos loom = caster.loom.getBlockPos();
        for (BlockPos pos : BlockPos.withinManhattan(loom, 3, 2, 3)) {
            Vec3 to = Vec3.atBottomCenterOf(pos);
            if (!home.getBlockState(pos.below()).getCollisionShape(home, pos.below()).isEmpty()
                    && home.noCollision(caster.player, caster.player.getDimensions(caster.player.getPose()).makeBoundingBox(to).deflate(0.01))) {
                teleport(home, to);
                return null;
            }
        }
        return "no_room";
    }

    private void teleport(ServerLevel to, Vec3 at) {
        ServerPlayer player = caster.player;
        FxPayload.send(level, FxPayload.Kind.NOVA, StarColor.VIOLET, player.position(), player.position().add(0, 0.2, 0), 12);
        player.stopRiding();
        player.teleportTo(to, at.x, at.y, at.z, player.getYRot(), player.getXRot());
        player.resetFallDistance();
        to.playSound(null, player.blockPosition(), SoundEvents.PLAYER_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.3f);
        teleported = true;
        worked = true;
    }

    private String guard(int strength, int power) {
        for (LivingEntity target : entities) {
            if (Zap.isEnemy(target)) {
                hurt(target, StarMath.zapDamage(power) * 0.5f * strength * (target.getType().is(EntityTypeTags.UNDEAD) ? 2.5f : 1));
            } else {
                add(target, new MobEffectInstance(MobEffects.ABSORPTION, BLESSING_TICKS, Math.min(9, strength + power / 3)));
                add(target, new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200 * strength, Math.min(2, strength - 1)));
                if (teleported) {
                    add(target, new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
                }
            }
        }
        if (spell.shape() == Shape.CHAIN && !goldUsed) {
            return bridge(6 * strength + power);
        }
        if (spell.shape() == Shape.KITE || spell.shape() == Shape.HOURGLASS) {
            BlockPos at = BlockPos.containing(center.add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5)));
            if (level.getBlockState(at).isAir()) {
                place(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15));
            }
        }
        return null;
    }

    /** Baut einen Weg in Blickrichtung, aus der Hand oder mit Violett aus dem Lager. */
    private String bridge(int length) {
        ServerPlayer player = caster.player;
        BlockPos start = caster.eye ? BlockPos.containing(caster.origin.add(caster.look)) : player.blockPosition().below();
        Vec3 flat = new Vec3(caster.look.x, 0, caster.look.z);
        boolean steep = Math.abs(caster.look.y) > 0.9;
        Vec3 step = (steep ? new Vec3(0, Math.signum(caster.look.y), 0) : flat).normalize();
        boolean fromStorage = spell.colors().contains(StarColor.VIOLET);
        ItemStack sample = player.getOffhandItem();
        boolean chosen = Harvest.isBuildingBlock(level, sample);
        int placed = 0;
        for (int i = 0; i <= length; i++) {
            BlockPos pos = BlockPos.containing(Vec3.atCenterOf(start).add(step.scale(i)));
            BlockState state = level.getBlockState(pos);
            if (!state.canBeReplaced()) {
                if (i > 1 && placed > 0) {
                    break;
                }
                continue;
            }
            ItemStack block = takeBlock(fromStorage, chosen ? sample : ItemStack.EMPTY);
            if (block.isEmpty()) {
                return placed == 0 ? "no_blocks" : null;
            }
            if (!place(pos, ((BlockItem) block.getItem()).getBlock().defaultBlockState())) {
                keep(block);
                return "protected";
            }
            placed++;
        }
        center = Vec3.atCenterOf(start).add(step.scale(placed));
        return null;
    }

    private ItemStack takeBlock(boolean fromStorage, ItemStack sample) {
        Predicate<ItemStack> wanted = stack -> sample.isEmpty() ? Harvest.isBuildingBlock(level, stack) : ItemStack.isSameItemSameComponents(stack, sample);
        if (fromStorage || caster.eye) {
            ItemStack stored = Storage.takeOne(caster.storage.get(), wanted);
            if (!stored.isEmpty() || caster.eye) {
                return stored;
            }
        }
        var inventory = caster.player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (wanted.test(stack)) {
                return caster.player.hasInfiniteMaterials() ? stack.copyWithCount(1) : stack.split(1);
            }
        }
        return ItemStack.EMPTY;
    }

    // ---- Kleine Helfer

    private void hurt(LivingEntity target, float amount) {
        target.invulnerableTime = 0;
        worked |= target.hurt(level.damageSources().indirectMagic(caster.player, caster.player), amount);
        if (spell.colors().contains(StarColor.VIOLET) && target.isDeadOrDying()) {
            level.getEntitiesOfClass(ItemEntity.class, target.getBoundingBox().inflate(1.5), e -> e.tickCount < 2).forEach(drop -> {
                keep(drop.getItem().copy());
                goldUsed = true;
                drop.discard();
            });
        }
    }

    private void add(LivingEntity target, MobEffectInstance effect) {
        worked |= target.addEffect(effect);
    }

    /** Setzt einen Block so, als hätte ihn der Spieler gesetzt, damit geschützte Gebiete geschützt bleiben. */
    private boolean place(BlockPos pos, BlockState state) {
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state, Block.UPDATE_ALL);
        if (EventHooks.onBlockPlace(caster.player, before, Direction.UP)) {
            before.restore(Block.UPDATE_ALL);
            return false;
        }
        worked = true;
        return true;
    }
}
