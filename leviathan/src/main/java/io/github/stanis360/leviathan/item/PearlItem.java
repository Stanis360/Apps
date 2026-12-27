package io.github.stanis360.leviathan.item;

import io.github.stanis360.leviathan.ModContent;
import io.github.stanis360.leviathan.body.Species;
import io.github.stanis360.leviathan.data.Creature;
import io.github.stanis360.leviathan.logic.LevMath;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

/** Leer oder mit einem zahmen Leviathan darin. */
public final class PearlItem extends Item {
    public PearlItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static Creature creature(ItemStack stack) {
        return stack.getItem() instanceof PearlItem ? stack.get(ModContent.CREATURE.get()) : null;
    }

    public static ItemStack of(Creature creature) {
        ItemStack stack = ModContent.PEARL.toStack();
        stack.set(ModContent.CREATURE.get(), creature);
        return stack;
    }

    /** Mehrere volle Perlen passen nicht auf einen Platz. */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return creature(stack) == null ? 16 : 1;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public Component getName(ItemStack stack) {
        Creature creature = creature(stack);
        return creature == null ? super.getName(stack) : speciesName(creature.species()).copy().withStyle(s -> s.withColor(creature.species().color));
    }

    public static Component speciesName(Species species) {
        return Component.translatable("species.leviathan." + species.id());
    }

    public static void describe(Creature creature, List<Component> lines) {
        lines.add(Component.translatable("tooltip.leviathan.level", creature.level(), LevMath.MAX_LEVEL).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.leviathan.genes", creature.rich(), creature.thrift(), creature.growth()).withStyle(ChatFormatting.AQUA));
        if (creature.molts() > 0) {
            lines.add(Component.translatable("tooltip.leviathan.molts", creature.molts(), Math.round((LevMath.moltFactor(creature.molts()) - 1) * 100)).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (creature.hybrid()) {
            Component names = Species.inMask(creature.lineage()).stream().map(PearlItem::speciesName)
                    .reduce((a, b) -> Component.empty().append(a).append(", ").append(b)).orElse(Component.empty());
            lines.add(Component.translatable("tooltip.leviathan.lineage", names).withStyle(ChatFormatting.GOLD));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Creature creature = creature(stack);
        if (creature == null) {
            lines.add(Component.translatable("item.leviathan.pearl.hint").withStyle(ChatFormatting.GRAY));
        } else {
            describe(creature, lines);
            lines.add(Component.translatable("item.leviathan.pearl.full").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
