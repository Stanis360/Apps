package io.github.stanis360.ameisenstaat.item;

import io.github.stanis360.ameisenstaat.ModContent;
import io.github.stanis360.ameisenstaat.logic.AntMath;
import io.github.stanis360.ameisenstaat.logic.Queen;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

public final class QueenItem extends Item {
    public QueenItem(Properties properties) {
        super(properties);
    }

    public static Queen of(ItemStack stack) {
        return stack.getOrDefault(ModContent.QUEEN_DATA.get(), Queen.DEFAULT);
    }

    public static ItemStack stack(Queen queen) {
        ItemStack stack = ModContent.QUEEN.toStack();
        stack.set(ModContent.QUEEN_DATA.get(), queen);
        return stack;
    }

    public static Component speciesName(Queen queen) {
        Component first = Component.translatable("species.ameisenstaat." + queen.species().getSerializedName());
        return queen.species() == queen.second() ? first : Component.translatable("species.ameisenstaat.mixed", first,
                Component.translatable("species.ameisenstaat." + queen.second().getSerializedName()));
    }

    @Override
    public Component getName(ItemStack stack) {
        return of(stack).empress() ? Component.translatable("item.ameisenstaat.queen.empress") : super.getName(stack);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return of(stack).empress() || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Queen queen = of(stack);
        lines.add(speciesName(queen).copy().withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("species.ameisenstaat." + queen.species().getSerializedName() + ".gift").withStyle(ChatFormatting.YELLOW));
        if (queen.second() != queen.species()) {
            lines.add(Component.translatable("species.ameisenstaat." + queen.second().getSerializedName() + ".gift2").withStyle(ChatFormatting.YELLOW));
        }
        for (int i = 0; i < Queen.GENES.length; i++) {
            int gene = queen.gene(i);
            lines.add(Component.translatable("gene.ameisenstaat." + Queen.GENES[i], gene, AntMath.MAX_GENE)
                    .withStyle(gene >= AntMath.MAX_GENE ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("item.ameisenstaat.queen.generation", queen.generation()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
