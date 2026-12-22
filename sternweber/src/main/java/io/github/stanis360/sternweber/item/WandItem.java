package io.github.stanis360.sternweber.item;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.logic.Constellation;
import io.github.stanis360.sternweber.logic.StarMath;
import io.github.stanis360.sternweber.magic.Casting;
import java.util.List;
import java.util.Objects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof LoomBlockEntity loom)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && context.getPlayer() != null) {
            stack.set(ModContent.WAND_DATA.get(), read(loom, GlobalPos.of(server.dimension(), context.getClickedPos()), 0));
            context.getPlayer().displayClientMessage(Component.translatable("message.sternweber.bound").withStyle(ChatFormatting.LIGHT_PURPLE), true);
            server.playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1, 1.2f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide) {
                cycle(player, stack, true);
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
        if (data == null || data.spells().isEmpty()) {
            fail(player, data == null ? "unbound" : "no_spell");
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
        WandData fresh = read(loom, data.loom(), data.selected());
        WandData.Spell spell = fresh.current();
        Constellation constellation = spell == null ? null : find(loom, spell);
        if (constellation == null) {
            fail(player, "no_spell");
            return;
        }
        double cost = StarMath.castCost(constellation.shape(), spell.level());
        if (loom.light() < cost && !player.hasInfiniteMaterials()) {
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
        stack.set(ModContent.WAND_DATA.get(), read(loom, data.loom(), fresh.selected()));
    }

    private static void fail(Player player, String reason) {
        player.displayClientMessage(Component.translatable("message.sternweber." + reason).withStyle(ChatFormatting.GOLD), true);
    }

    @Nullable
    private static Constellation find(LoomBlockEntity loom, WandData.Spell spell) {
        return loom.sky().constellations().stream().filter(c -> c.stars().getFirst().cell() == spell.cells().getFirst()).findAny().orElse(null);
    }

    private static WandData read(LoomBlockEntity loom, GlobalPos pos, int selected) {
        List<WandData.Spell> spells = loom.sky().constellations().stream().filter(c -> c.shape() != null)
                .map(c -> new WandData.Spell(c.shape().ordinal(), c.color().ordinal(), loom.level(c),
                        c.stars().stream().map(s -> s.cell()).toList(),
                        c.links().stream().flatMap(link -> java.util.stream.Stream.of(link[0], link[1])).toList())).toList();
        return new WandData(pos, 0, Math.floor(loom.light()), spells).select(selected);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!selected || !(level instanceof ServerLevel server) || server.getGameTime() % REFRESH_TICKS != 0) {
            return;
        }
        WandData data = stack.get(ModContent.WAND_DATA.get());
        ServerLevel home = data == null ? null : server.getServer().getLevel(data.loom().dimension());
        if (home != null && home.isLoaded(data.loom().pos()) && home.getBlockEntity(data.loom().pos()) instanceof LoomBlockEntity loom) {
            WandData fresh = read(loom, data.loom(), data.selected());
            if (!Objects.equals(fresh, data)) {
                stack.set(ModContent.WAND_DATA.get(), fresh);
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
        lines.add(Component.translatable("item.sternweber.star_wand.cycle").withStyle(ChatFormatting.DARK_GRAY));
    }
}
