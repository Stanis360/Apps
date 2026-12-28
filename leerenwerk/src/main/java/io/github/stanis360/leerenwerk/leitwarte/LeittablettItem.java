package io.github.stanis360.leerenwerk.leitwarte;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Zeigt eine gekoppelte Leitwarte überall. Ist ihre Gegend nicht geladen, zeigt es den letzten Stand. */
public final class LeittablettItem extends Item {
    public LeittablettItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof LeitwarteBE be)) {
            return InteractionResult.PASS;
        }
        if (!ctx.getLevel().isClientSide && be.steuerung() != null) {
            stack.set(Leitwarten.ZIEL.get(), be.steuerung().ort());
            melden(ctx.getPlayer(), "gekoppelt");
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        ItemStack stack = p.getItemInHand(hand);
        if (p instanceof ServerPlayer sp) {
            oeffnen(sp, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    static void oeffnen(ServerPlayer p, ItemStack stack) {
        GlobalPos ziel = stack.get(Leitwarten.ZIEL.get());
        if (ziel == null) {
            melden(p, "leer");
            return;
        }
        ServerLevel level = p.server.getLevel(ziel.dimension());
        if (level == null || !level.isLoaded(ziel.pos())) {
            Zentrale z = Zentrale.bekannte(ziel);
            if (z == null || z.stand().zeit() < 0) {
                melden(p, "schlaeft");
            } else {
                LeitwarteMenu.oeffnen(p, ziel, z);
            }
        } else if (level.getBlockEntity(ziel.pos()) instanceof LeitwarteBE be) {
            LeitwarteBE oben = be.steuerung();
            if (oben == null) {
                melden(p, "schlaeft");
                return;
            }
            // Wächst der Bildschirm, steuert vielleicht ein anderes Stück.
            stack.set(Leitwarten.ZIEL.get(), oben.ort());
            LeitwarteMenu.oeffnen(p, oben, true);
        } else {
            melden(p, "weg");
        }
    }

    private static void melden(Player p, String was) {
        p.displayClientMessage(Component.translatable("leerenwerk.tablett." + was), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        GlobalPos ziel = stack.get(Leitwarten.ZIEL.get());
        text.add((ziel == null ? Component.translatable("leerenwerk.tablett.leer") : Component.translatable("leerenwerk.tablett.ziel", ziel.pos().getX(), ziel.pos().getY(), ziel.pos().getZ()))
                .withStyle(ChatFormatting.AQUA));
        text.add(Component.translatable("leerenwerk.tablett.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
