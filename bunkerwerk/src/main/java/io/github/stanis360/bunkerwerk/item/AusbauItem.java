package io.github.stanis360.bunkerwerk.item;

import io.github.stanis360.bunkerwerk.Stufe;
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

/** Hebt eine Maschine oder Anlage genau eine Stufe höher. */
public final class AusbauItem extends Item {
    /** Geräte mit Ausbaustufe. */
    public interface Ausbaubar {
        int stufe();

        void stufe(int n);
    }

    public final int stufe;

    public AusbauItem(int stufe, Properties p) {
        super(p);
        this.stufe = stufe;
    }

    @Override
    public InteractionResult useOn(UseOnContext c) {
        var l = c.getLevel();
        if (!(ziel(c) instanceof Ausbaubar a)) {
            return InteractionResult.PASS;
        }
        if (l.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (a.stufe() != stufe - 1) {
            c.getPlayer().displayClientMessage(Component.translatable(a.stufe() >= stufe ? "text.bunkerwerk.ausbau.hoeher" : "text.bunkerwerk.ausbau.vorher", stufe - 1)
                    .withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        a.stufe(stufe);
        c.getItemInHand().consume(1, c.getPlayer());
        l.playSound(null, c.getClickedPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1, 1);
        c.getPlayer().displayClientMessage(Component.translatable("text.bunkerwerk.ausbau.fertig", stufe, Stufe.gleichzeitig(stufe)).withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    private static Object ziel(UseOnContext c) {
        return io.github.stanis360.bunkerwerk.anlage.Anlagen.kern(c.getLevel(), c.getClickedPos());
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext c, List<Component> l, TooltipFlag f) {
        l.add(Component.translatable("text.bunkerwerk.ausbau.hilfe", stufe - 1, stufe, Stufe.gleichzeitig(stufe)).withStyle(ChatFormatting.GRAY));
    }
}
