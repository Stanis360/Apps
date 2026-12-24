package io.github.stanis360.luftschloss.item;

import io.github.stanis360.luftschloss.Luftschloss;
import io.github.stanis360.luftschloss.plan.Plan;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Alle Klicks fängt der Client ab, weil nur er weiß, wo die Vorschau steht. */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties properties) {
        super(properties);
    }

    /** Die Hand mit dem Bauplan, Haupthand zuerst. */
    @Nullable
    public static InteractionHand hand(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).getItem() instanceof BlueprintItem) {
                return hand;
            }
        }
        return null;
    }

    public static Component describe(Plan plan) {
        return Component.translatable("luftschloss.describe", Component.translatable(plan.kind().key()), Component.translatable(plan.style().key()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Plan plan = stack.get(Luftschloss.PLAN.get());
        lines.add((plan == null ? Component.translatable("item.luftschloss.blueprint.empty") : describe(plan)).copy().withStyle(ChatFormatting.AQUA));
        GlobalPos link = stack.get(Luftschloss.LINK.get());
        if (link != null) {
            lines.add(Component.translatable("item.luftschloss.blueprint.link", link.pos().toShortString()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("item.luftschloss.blueprint.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
