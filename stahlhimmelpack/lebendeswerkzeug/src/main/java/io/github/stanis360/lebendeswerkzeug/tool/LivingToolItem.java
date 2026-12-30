package io.github.stanis360.lebendeswerkzeug.tool;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.logic.LifeMath;
import io.github.stanis360.lebendeswerkzeug.logic.Talent;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.offshoot.OffshootItem;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** Ein einziges Werkzeug für alles. Es geht nie kaputt, wird aber hungrig. */
public final class LivingToolItem extends Item {
    private static final Set<ItemAbility> ABILITIES = Set.of(ItemAbilities.PICKAXE_DIG, ItemAbilities.AXE_DIG, ItemAbilities.AXE_STRIP, ItemAbilities.AXE_SCRAPE,
            ItemAbilities.AXE_WAX_OFF, ItemAbilities.SHOVEL_DIG, ItemAbilities.HOE_DIG, ItemAbilities.HOE_TILL, ItemAbilities.SWORD_DIG, ItemAbilities.SWORD_SWEEP);
    public static final int SIGHT_COST = 20;
    private static final int BLINK_RANGE = 24;
    /** Öffnet das Menü. Nur im Spielfenster gesetzt, der Server kennt es nicht. */
    public static Consumer<InteractionHand> openMenu = hand -> {};
    /** Zeigt Erze durch Wände, ebenfalls nur im Spielfenster. */
    public static Consumer<Life> showOres = life -> {};

    public LivingToolItem(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- Graben

    private static boolean fits(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_AXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)
                || state.is(BlockTags.MINEABLE_WITH_HOE) || state.is(BlockTags.LEAVES) || state.is(BlockTags.WOOL) || state.is(Blocks.COBWEB);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (!fits(state)) {
            return 1.5f;
        }
        Life life = Life.of(stack);
        return LifeMath.speed(life.stage(), life.uses(Trait.QUICK), life.boost() > 0, life.hungry());
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        if (!fits(state)) {
            return false;
        }
        int stage = Life.of(stack).stage();
        return stage >= 4 || !state.is(stage == 1 ? BlockTags.INCORRECT_FOR_IRON_TOOL : stage == 2 ? BlockTags.INCORRECT_FOR_DIAMOND_TOOL : BlockTags.INCORRECT_FOR_NETHERITE_TOOL);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (miner instanceof ServerPlayer player && state.getDestroySpeed(level, pos) > 0.25f) {
            Growth.use(stack, player, Digging.talent(state), 1, 1);
        } else if (miner instanceof ServerPlayer player && Digging.isRipe(state)) {
            Growth.use(stack, player, Talent.HARVEST, 1, 0);
        }
        return true;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ABILITIES.contains(ability);
    }

    // ---------------------------------------------------------------- Kämpfen

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, LifeMath.damage(Life.of(stack).stage()) - 1, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        ItemStack stack = source.getWeaponItem();
        return stack != null && Life.is(stack) ? Fighting.bonus(stack, damage) : 0;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Fighting.strike(stack, target, attacker);
    }

    // ---------------------------------------------------------------- Rechtsklick

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        // Vor dem Block an der Reihe, sonst öffnet sich beim Verbinden die Kiste.
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown() || !Life.of(stack).uses(Trait.HOME)) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return context.getLevel().getBlockEntity(context.getClickedPos()) != null ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (Drops.handler(level, context.getClickedPos()) == null || context.getLevel().getBlockEntity(context.getClickedPos()) == null) {
            return InteractionResult.PASS;
        }
        Life.Edit life = Life.of(stack).edit();
        life.home = Optional.of(GlobalPos.of(level.dimension(), context.getClickedPos()));
        life.save(stack);
        Growth.say(player, Component.translatable("message.lebendeswerkzeug.home", level.getBlockState(context.getClickedPos()).getBlock().getName()).withStyle(ChatFormatting.GREEN));
        Growth.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f);
        Drops.puff(level, context.getClickedPos());
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (Digging.isRipe(state)) {
            return player instanceof ServerPlayer server && !Harvest.harvest(server, stack, pos) ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        for (ItemAbility ability : List.of(ItemAbilities.AXE_STRIP, ItemAbilities.AXE_SCRAPE, ItemAbilities.AXE_WAX_OFF, ItemAbilities.HOE_TILL)) {
            BlockState changed = state.getToolModifiedState(context, ability, false);
            if (changed != null) {
                var sound = ability == ItemAbilities.AXE_STRIP ? SoundEvents.AXE_STRIP : ability == ItemAbilities.HOE_TILL ? SoundEvents.HOE_TILL : SoundEvents.AXE_SCRAPE;
                level.playSound(player, pos, sound, SoundSource.BLOCKS, 1, 1);
                if (!level.isClientSide) {
                    level.setBlock(pos, changed, Block.UPDATE_ALL_IMMEDIATE);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        BlockPos beside = pos.relative(context.getClickedFace());
        if (Life.of(stack).uses(Trait.SPARK) && level.getBlockState(beside).isAir() && level.mayInteract(player, beside)
                && player.mayUseItemAt(beside, context.getClickedFace(), stack)) {
            level.setBlockAndUpdate(beside, Content.SPARK.get().defaultBlockState());
            level.playSound(player, beside, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.8f, 1.6f);
            if (player instanceof ServerPlayer server) {
                Growth.use(stack, server, null, 0, 2);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Life life = Life.of(stack);
        Trait active = player.isShiftKeyDown() ? null : active(life);
        if (active == null) {
            if (level.isClientSide) {
                openMenu.accept(hand);
            }
            return InteractionResultHolder.success(stack);
        }
        int cost = active == Trait.SIGHT ? SIGHT_COST : active == Trait.BLINK ? 10 : 5;
        if (life.food() < cost) {
            if (level.isClientSide) {
                Growth.say(player, Component.translatable("message.lebendeswerkzeug.too_hungry").withStyle(ChatFormatting.RED));
            }
            return InteractionResultHolder.fail(stack);
        }
        switch (active) {
            case SIGHT -> {
                if (level.isClientSide) {
                    showOres.accept(life);
                }
                player.getCooldowns().addCooldown(this, 40);
            }
            case LEAP -> {
                // Bewegung rechnet das Spielfenster selbst, der Server zieht nach.
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 1.7, Math.max(0.3, look.y * 1.3 + 0.35), look.z * 1.7);
                player.resetFallDistance();
                level.playSound(player, player.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.6f, 1.2f);
                player.getCooldowns().addCooldown(this, 15);
            }
            default -> {
                if (player instanceof ServerPlayer server) {
                    Vec3 to = blinkTarget(server);
                    if (to != null) {
                        go(server, to);
                    }
                }
                player.getCooldowns().addCooldown(this, 10);
            }
        }
        if (player instanceof ServerPlayer server) {
            Growth.use(stack, server, null, 0, cost);
        }
        return InteractionResultHolder.success(stack);
    }

    @org.jetbrains.annotations.Nullable
    private static Trait active(Life life) {
        for (Trait trait : List.of(Trait.BLINK, Trait.LEAP, Trait.SIGHT)) {
            if (life.uses(trait)) {
                return trait;
            }
        }
        return null;
    }

    /** Wohin ein Blinzeln führt, oder {@code null}, wenn nirgends Platz ist. */
    @org.jetbrains.annotations.Nullable
    public static Vec3 blinkTarget(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(look.scale(BLINK_RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double far = BLINK_RANGE;
        if (hit.getType() == HitResult.Type.BLOCK) {
            far = hit.getLocation().distanceTo(eye);
            // Ein Blick auf eine Oberseite landet dort, ein Blick an eine Kante obendrauf.
            Vec3 on = hit.getDirection() == net.minecraft.core.Direction.UP ? hit.getLocation().add(0, 0.01, 0) : hit.getBlockPos().above().getBottomCenter();
            if (hit.getDirection() != net.minecraft.core.Direction.DOWN && free(player, on)) {
                return on;
            }
        }
        // Sonst so weit nach vorn, wie Platz ist.
        for (double d = far; d > 1; d -= 0.5) {
            Vec3 to = eye.add(look.scale(d)).subtract(0, player.getEyeHeight(), 0);
            if (free(player, to)) {
                return to;
            }
        }
        return null;
    }

    private static boolean free(ServerPlayer player, Vec3 to) {
        AABB box = player.getDimensions(player.getPose()).makeBoundingBox(to);
        return player.level().noCollision(player, box) && player.level().getWorldBorder().isWithinBounds(box);
    }

    private static void go(ServerPlayer player, Vec3 to) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY(0.5), player.getZ(), 30, 0.3, 0.6, 0.3, 0.05);
        player.teleportTo(to.x, to.y, to.z);
        player.resetFallDistance();
        level.playSound(null, player.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.7f, 1.3f);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 30, 0.3, 0.6, 0.3, 0.05);
    }

    // ---------------------------------------------------------------- Füttern im Inventar

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || other.isEmpty()) {
            return false;
        }
        if (Food.of(other) != null) {
            if (player instanceof ServerPlayer server) {
                if (Pouch.put(stack, other)) {
                    Growth.sound(server, SoundEvents.BUNDLE_INSERT, 1);
                } else {
                    Growth.eat(stack, other, 1, server);
                }
            }
            return true;
        }
        if (other.getItem() instanceof OffshootItem) {
            // Ein Ableger darf wieder anwachsen, zum Beispiel um ihn gegen eine andere Sorte zu tauschen.
            if (!player.level().isClientSide) {
                Life.Edit life = Life.of(stack).edit();
                life.buds++;
                life.save(stack);
                other.shrink(1);
            }
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- Leben

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (!(holder instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        Life life = Life.of(stack);
        if (!life.owner().equals(Optional.of(player.getUUID()))) {
            Life.Edit edit = life.edit();
            edit.owner = Optional.of(player.getUUID());
            edit.save(stack);
        }
        if (life.uses(Trait.EVERGREEN)) {
            if (life.food() < life.maxFood()) {
                Life.Edit edit = Life.of(stack).edit();
                edit.food = life.maxFood();
                edit.save(stack);
            }
            if (player.tickCount % 80 == 0 && player.getFoodData().needsFood()) {
                player.getFoodData().eat(1, 1);
            }
        } else if (!Pouch.eat(stack, player) && life.snacks() && life.food() < life.maxFood() / 4) {
            Growth.snack(stack, player);
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.level() instanceof ServerLevel level) {
            entity.setUnlimitedLifetime();
            if (entity.getY() < level.getMinBuildHeight() - 4) {
                // Es kommt aus der Leere zurück, zu seinem Menschen oder zum Weltanfang.
                ServerPlayer owner = Life.of(stack).owner().map(level.getServer().getPlayerList()::getPlayer).orElse(null);
                Vec3 to = owner != null && owner.level() == level ? owner.position().add(0, 0.5, 0) : level.getSharedSpawnPos().getBottomCenter().add(0, 1, 0);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.teleportTo(to.x, to.y, to.z);
                level.playSound(null, entity.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.6f);
            }
        }
        return false;
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ---------------------------------------------------------------- Anzeige

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 10 + 4 * Life.of(stack).stage();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        return slotChanged || !after.is(this);
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack before, ItemStack after) {
        return !after.is(this);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        Life life = Life.of(stack);
        return life.food() < life.maxFood() && !life.uses(Trait.EVERGREEN);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        Life life = Life.of(stack);
        return Math.clamp(Math.round(13f * life.food() / life.maxFood()), life.food() > 0 ? 1 : 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        Life life = Life.of(stack);
        return Mth.hsvToRgb(0.02f + 0.08f * Math.min(1f, 2f * life.food() / life.maxFood()), 0.75f, 1);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Life life = Life.of(stack);
        lines.add(Component.translatable("tooltip.lebendeswerkzeug.stage", life.stage(), Component.translatable("gui.lebendeswerkzeug.stage." + life.stage())).withStyle(ChatFormatting.GRAY));
        for (Talent talent : Talent.values()) {
            if (life.level(talent) > 0) {
                lines.add(Component.literal(" ").append(Component.translatable("gui.lebendeswerkzeug.talent." + talent.id() + "." + life.level(talent)))
                        .withStyle(life.isOff(talent.ordinal()) ? ChatFormatting.DARK_GRAY : ChatFormatting.GOLD));
            }
        }
        for (Trait trait : Trait.values()) {
            if (life.has(trait)) {
                lines.add(Component.literal(" ").append(Component.translatable("gui.lebendeswerkzeug.trait." + trait.id()))
                        .withStyle(life.isOff(trait.bit()) ? ChatFormatting.DARK_GRAY : ChatFormatting.AQUA));
            }
        }
        if (life.openChoice() > 0) {
            lines.add(Component.translatable("tooltip.lebendeswerkzeug.choose").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (life.readyToGrow()) {
            lines.add(Component.translatable("tooltip.lebendeswerkzeug.grow").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.translatable("tooltip.lebendeswerkzeug.menu").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("tooltip.lebendeswerkzeug.feed").withStyle(ChatFormatting.DARK_GRAY));
    }
}
