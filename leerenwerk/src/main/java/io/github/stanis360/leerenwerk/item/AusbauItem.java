package io.github.stanis360.leerenwerk.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Hebt eine gesetzte Maschine um eine Stufe an. */
public final class AusbauItem extends Item {
    /** Alles, was sich ausbauen lässt, auch Anlagen mit eigenem Code. */
    public interface Ausbaubar {
        int stufe();

        void ausbauen(int stufe);
    }

    private final int stufe;

    public AusbauItem(int stufe, Properties p) {
        super(p);
        this.stufe = stufe;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof Ausbaubar be)) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (be.stufe() != stufe - 1) {
            ctx.getPlayer().displayClientMessage(Component.translatable(be.stufe() >= stufe ? "leerenwerk.ausbau.schon" : "leerenwerk.ausbau.zuerst", be.stufe(), stufe - 1), true);
            return InteractionResult.FAIL;
        }
        be.ausbauen(stufe);
        stack.consume(1, ctx.getPlayer());
        ctx.getLevel().playSound(null, ctx.getClickedPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1.2f);
        ctx.getPlayer().displayClientMessage(Component.translatable("leerenwerk.ausbau.fertig", stufe), true);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> text, TooltipFlag flag) {
        text.add(Component.translatable("leerenwerk.ausbau.hinweis", stufe - 1, stufe).withStyle(ChatFormatting.GRAY));
    }
}
