package io.github.stanis360.lebendeswerk.item;

import io.github.stanis360.lebendeswerk.Content;
import io.github.stanis360.lebendeswerk.logic.Organ;
import io.github.stanis360.lebendeswerk.logic.WorkMath;
import io.github.stanis360.lebendeswerk.work.Ways;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

public final class OrganItem extends Item {
    public final Organ organ;

    public OrganItem(Organ organ, Properties properties) {
        super(properties.stacksTo(16));
        this.organ = organ;
    }

    @Nullable
    public static Organ organ(ItemStack stack) {
        return stack.getItem() instanceof OrganItem item ? item.organ : null;
    }

    public static int level(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(Content.LEVEL.get(), 1), 1, WorkMath.MAX_LEVEL);
    }

    public static boolean enabled(ItemStack stack, Ways.Program program) {
        return program.auto != stack.getOrDefault(Content.TOGGLED.get(), List.<String>of()).contains(program.id);
    }

    public static void toggle(ItemStack stack, String program) {
        List<String> list = new ArrayList<>(stack.getOrDefault(Content.TOGGLED.get(), List.of()));
        if (!list.remove(program)) {
            list.add(program);
        }
        if (list.isEmpty()) {
            stack.remove(Content.TOGGLED.get());
        } else {
            stack.set(Content.TOGGLED.get(), List.copyOf(list));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        int level = level(stack);
        MutableComponent name = Component.translatable(getDescriptionId());
        return level == 1 ? name : Component.translatable("item.lebendeswerk.with_level", name, level);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("organ.lebendeswerk." + organ.id() + ".does").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("organ.lebendeswerk." + organ.id() + ".near").withStyle(ChatFormatting.GOLD));
    }
}
