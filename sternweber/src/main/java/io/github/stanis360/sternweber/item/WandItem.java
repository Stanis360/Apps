package io.github.stanis360.sternweber.item;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.block.EyeBlockEntity;
import io.github.stanis360.sternweber.block.GateBlockEntity;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.client.WandScreens;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.OwnSpell;
import io.github.stanis360.sternweber.logic.StarColor;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.magic.Casting;
import io.github.stanis360.sternweber.magic.OwnCasting;
import io.github.stanis360.sternweber.magic.Progress;
import io.github.stanis360.sternweber.magic.Storage;
import io.github.stanis360.sternweber.net.BeastsPayload;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Der Sternenstab wirkt die eigenen Sternbilder überall, bezahlt wird mit dem Licht im Webstuhl. */
public final class WandItem extends Item {
    private static final int REFRESH_TICKS = 20;

    public WandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        WandData guiding = stack.get(ModContent.WAND_DATA.get());
        if (guiding != null && guiding.guide() >= 0) {
            if (context.getPlayer() == null || context.getPlayer().isSecondaryUseActive()) {
                return InteractionResult.PASS;
            }
            if (context.getPlayer() instanceof ServerPlayer player) {
                showPlace(player, stack, guiding, context);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockEntity(context.getClickedPos()) instanceof GateBlockEntity gate) {
            if (level instanceof ServerLevel server && context.getPlayer() != null) {
                linkGate(server, context.getPlayer(), stack, gate);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.getBlockEntity(context.getClickedPos()) instanceof EyeBlockEntity eye) {
            if (!level.isClientSide && context.getPlayer() != null) {
                teach(context.getPlayer(), stack, eye);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof LoomBlockEntity loom)) {
            return context.getPlayer() != null && context.getPlayer().isSecondaryUseActive() ? chooseStorage(stack, context) : InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && context.getPlayer() != null) {
            stack.set(ModContent.WAND_DATA.get(), read(loom, GlobalPos.of(server.dimension(), context.getClickedPos()), stack.get(ModContent.WAND_DATA.get())));
            context.getPlayer().displayClientMessage(Component.translatable("message.sternweber.bound").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            server.playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1, 1.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Erst das eine Tor anklicken, dann das andere. Zweimal dasselbe trennt die Verbindung. */
    private static void linkGate(ServerLevel level, Player player, ItemStack stack, GateBlockEntity gate) {
        GlobalPos here = GlobalPos.of(level.dimension(), gate.getBlockPos());
        GlobalPos first = stack.get(ModContent.FIRST_GATE.get());
        String result;
        if (here.equals(first)) {
            gate.unlink(level);
            stack.remove(ModContent.FIRST_GATE.get());
            result = "gate.cut";
        } else if (GateBlockEntity.at(level.getServer(), first) instanceof GateBlockEntity other) {
            other.linkWith(level, gate);
            stack.remove(ModContent.FIRST_GATE.get());
            result = "gate.linked";
        } else {
            stack.set(ModContent.FIRST_GATE.get(), here);
            result = "gate.first";
        }
        player.displayClientMessage(Component.translatable("message.sternweber." + result).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        level.playSound(null, gate.getBlockPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1, 1.1f);
    }

    /** Schleichen und Rechtsklick auf eine Kiste: Dort lagern violette Sterne ein. */
    private static InteractionResult chooseStorage(ItemStack stack, UseOnContext context) {
        WandData data = stack.get(ModContent.WAND_DATA.get());
        Level level = context.getLevel();
        if (level.isClientSide) {
            // Ob es wirklich eine Kiste ist, entscheidet der Server. Ohne Blockdaten öffnet sich wie gewohnt das Menü.
            return level.getBlockEntity(context.getClickedPos()) != null ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (data == null || Storage.at((ServerLevel) level, context.getClickedPos()) == null) {
            return InteractionResult.PASS;
        }
        stack.set(ModContent.WAND_DATA.get(), data.withOwn(data.own().withStorage(GlobalPos.of(level.dimension(), context.getClickedPos()))));
        context.getPlayer().displayClientMessage(Component.translatable("message.sternweber.storage",
                level.getBlockState(context.getClickedPos()).getBlock().getName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        level.playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1, 1.5f);
        if (context.getPlayer() instanceof ServerPlayer player) {
            Progress.award(player, "storage");
        }
        return InteractionResult.CONSUME;
    }

    /** Zeigt dem gewählten Sternentier einen Platz. */
    private static void showPlace(ServerPlayer player, ItemStack stack, WandData data, UseOnContext context) {
        LoomBlockEntity loom = loom(player, data);
        String result = loom == null ? "loom_gone"
                : loom.beasts().show(player.serverLevel(), data.guide(), context.getClickedPos(), context.getClickedFace());
        if (result == null) {
            stopGuiding(player, stack, data);
            return;
        }
        if (loom != null) {
            BeastsPayload.send(player, loom);
        }
        player.displayClientMessage(Component.translatable("message.sternweber." + (loom == null ? result : "beast." + result)).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        player.serverLevel().playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1, 1.5f);
    }

    private static void stopGuiding(Player player, ItemStack stack, WandData data) {
        stack.set(ModContent.WAND_DATA.get(), data.withGuide(-1));
        player.displayClientMessage(Component.translatable("message.sternweber.beast.done").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** Der Webstuhl des Stabs. Lädt ihn kurz, falls er weit weg steht. */
    @Nullable
    public static LoomBlockEntity loom(ServerPlayer player, WandData data) {
        ServerLevel home = player.server.getLevel(data.loom().dimension());
        return home != null && home.getBlockEntity(data.loom().pos()) instanceof LoomBlockEntity found ? found : null;
    }

    private static void teach(Player player, ItemStack stack, EyeBlockEntity eye) {
        WandData data = stack.get(ModContent.WAND_DATA.get());
        OwnSpell spell = data == null ? null : data.currentOwn();
        if (spell == null) {
            fail(player, data == null ? "unbound" : "choose_own");
            return;
        }
        if (!spell.suitsEye()) {
            fail(player, "not_for_eye");
            return;
        }
        eye.setOwner(player);
        eye.teach(spell, data.loom(), data.own().storage());
        if (player instanceof ServerPlayer teacher) {
            Progress.eye(teacher, spell);
        }
        player.displayClientMessage(eye.describe(), true);
        player.level().playSound(null, eye.getBlockPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1, 0.9f);
    }

    /** Legt einen eigenen Zauber auf einen Platz und wählt ihn aus. */
    public static void setOwn(ItemStack stack, int slot, OwnSpell spell) {
        WandData data = stack.getItem() instanceof WandItem ? stack.get(ModContent.WAND_DATA.get()) : null;
        if (data != null && slot >= 0 && slot < OwnSpell.SLOTS) {
            stack.set(ModContent.WAND_DATA.get(), data.withOwn(data.own().with(slot, spell)).selectSlot(slot));
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!stack.has(ModContent.WAND_DATA.get())) {
                if (!level.isClientSide) {
                    fail(player, "unbound");
                }
            } else if (level.isClientSide && hand == InteractionHand.MAIN_HAND) {
                WandScreens.open();
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        WandData data = stack.get(ModContent.WAND_DATA.get());
        if (data != null && data.guide() >= 0) {
            if (!level.isClientSide) {
                stopGuiding(player, stack, data);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (level instanceof ServerLevel server) {
            cast(server, player, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void cycle(Player player, ItemStack stack, boolean forward) {
        WandData data = stack.get(ModContent.WAND_DATA.get());
        if (data == null || data.size() == 0) {
            fail(player, data == null ? "unbound" : "no_spell");
            return;
        }
        if (data.guide() >= 0) {
            stopGuiding(player, stack, data);
            return;
        }
        stack.set(ModContent.WAND_DATA.get(), data.select(data.selected() + (forward ? 1 : -1)));
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    private static void cast(ServerLevel level, Player player, ItemStack stack) {
        WandData data = stack.get(ModContent.WAND_DATA.get());
        if (data == null) {
            fail(player, "unbound");
            return;
        }
        // Lädt den Webstuhl kurz, falls er weit weg steht.
        ServerLevel home = level.getServer().getLevel(data.loom().dimension());
        LoomBlockEntity loom = home != null && home.getBlockEntity(data.loom().pos()) instanceof LoomBlockEntity found ? found : null;
        if (loom == null) {
            fail(player, "loom_gone");
            return;
        }
        WandData fresh = read(loom, data.loom(), data);
        if (fresh.currentOwn() != null) {
            castOwn(level, player, stack, loom, fresh);
            return;
        }
        WandData.Spell spell = fresh.current();
        Constellation constellation = spell == null ? null : find(loom, spell);
        if (constellation == null) {
            fail(player, "no_spell");
            return;
        }
        double cost = StarMath.castCost(constellation.shape(), spell.level());
        if (!loom.hasLight(cost) && !player.hasInfiniteMaterials()) {
            fail(player, "no_light");
            return;
        }
        String problem = Casting.cast(level, player, constellation, spell.level());
        if (problem != null) {
            fail(player, problem);
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            loom.spendLight(cost);
        }
        player.getCooldowns().addCooldown(stack.getItem(), Casting.cooldown(constellation.shape()));
        stack.set(ModContent.WAND_DATA.get(), read(loom, data.loom(), fresh));
    }

    private static void castOwn(ServerLevel level, Player player, ItemStack stack, LoomBlockEntity loom, WandData data) {
        OwnSpell spell = data.currentOwn();
        if (!(player instanceof ServerPlayer caster) || spell == null) {
            return;
        }
        if (!loom.hasLight(spell.cost()) && !player.hasInfiniteMaterials()) {
            fail(player, "no_light");
            return;
        }
        String problem = OwnCasting.cast(new OwnCasting.Caster(level, caster, false, player.getEyePosition(), player.getLookAngle(), loom,
                () -> data.own().storage().isPresent() ? Storage.at(level.getServer(), data.own().storage().get()) : loom.netItems()), spell);
        if (problem != null) {
            fail(player, problem);
            return;
        }
        if (!player.hasInfiniteMaterials()) {
            loom.spendLight(spell.cost());
        }
        Progress.spell(caster, spell);
        player.getCooldowns().addCooldown(stack.getItem(), OwnCasting.cooldown(spell.shape()));
        stack.set(ModContent.WAND_DATA.get(), read(loom, data.loom(), data));
    }

    private static void fail(Player player, String reason) {
        player.displayClientMessage(Component.translatable("message.sternweber." + reason).withStyle(ChatFormatting.GOLD), true);
    }

    @Nullable
    private static Constellation find(LoomBlockEntity loom, WandData.Spell spell) {
        return loom.sky().constellations().stream().filter(c -> c.stars().getFirst().cell() == spell.cells().getFirst()).findAny().orElse(null);
    }

    private static WandData read(LoomBlockEntity loom, GlobalPos pos, @Nullable WandData old) {
        List<WandData.Spell> spells = loom.sky().constellations().stream().filter(c -> c.shape() != null)
                .map(c -> new WandData.Spell(c.shape().ordinal(), c.color().ordinal(), loom.level(c),
                        c.stars().stream().map(s -> s.cell()).toList(),
                        c.links().stream().flatMap(link -> java.util.stream.Stream.of(link[0], link[1])).toList())).toList();
        StarColor focus = loom.sky().focus();
        WandData fresh = new WandData(pos, 0, Math.floor(loom.allLight()), spells,
                (old == null ? OwnSpells.NONE : old.own()).withSky(loom.ownLevel(), focus == null ? -1 : focus.ordinal()), old == null ? -1 : old.guide());
        if (old == null) {
            return fresh;
        }
        // Neue Sternbilder verschieben die Reihenfolge, ein gewählter eigener Zauber soll gewählt bleiben.
        return old.currentSlot() >= 0 ? fresh.selectSlot(old.currentSlot()) : fresh.select(old.selected());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!selected || !(level instanceof ServerLevel server) || server.getGameTime() % REFRESH_TICKS != 0) {
            return;
        }
        WandData data = stack.get(ModContent.WAND_DATA.get());
        ServerLevel home = data == null ? null : server.getServer().getLevel(data.loom().dimension());
        if (home != null && home.isLoaded(data.loom().pos()) && home.getBlockEntity(data.loom().pos()) instanceof LoomBlockEntity loom) {
            WandData fresh = read(loom, data.loom(), data);
            if (!Objects.equals(fresh, data)) {
                stack.set(ModContent.WAND_DATA.get(), fresh);
            }
            if (data.guide() >= 0 && entity instanceof ServerPlayer player) {
                BeastsPayload.send(player, loom);
            }
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(stack.has(ModContent.WAND_DATA.get()) ? "item.sternweber.star_wand.use" : "item.sternweber.star_wand.bind")
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.sternweber.star_wand.menu").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.sternweber.star_wand.storage").withStyle(ChatFormatting.DARK_GRAY));
        lines.add(Component.translatable("item.sternweber.star_wand.cycle").withStyle(ChatFormatting.DARK_GRAY));
    }
}
