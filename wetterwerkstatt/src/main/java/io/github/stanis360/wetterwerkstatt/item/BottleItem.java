package io.github.stanis360.wetterwerkstatt.item;

import io.github.stanis360.wetterwerkstatt.ModContent;
import io.github.stanis360.wetterwerkstatt.entity.BottleEntity;
import io.github.stanis360.wetterwerkstatt.logic.Weather;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Eine Flasche voll Wetter. Geworfen platzt sie und lässt es frei. */
public final class BottleItem extends Item {
    private static final int COOLDOWN = 20;
    private final Weather weather;

    public BottleItem(Weather weather, Properties properties) {
        super(properties);
        this.weather = weather;
    }

    public Weather weather() {
        return weather;
    }

    public static ItemStack stack(Weather weather, int grade) {
        ItemStack stack = ModContent.BOTTLES.get(weather).toStack();
        if (grade > 1) {
            stack.set(ModContent.GRADE.get(), grade);
        }
        return stack;
    }

    public static int grade(ItemStack stack) {
        return stack.getOrDefault(ModContent.GRADE.get(), 1);
    }

    /** Das Wetter in der Flasche, {@code null} bei allem anderen. */
    public static Weather weather(ItemStack stack) {
        return stack.getItem() instanceof BottleItem bottle ? bottle.weather : null;
    }

    public static MutableComponent title(Weather weather, int grade) {
        MutableComponent name = Component.translatable("weather.wetterwerkstatt." + weather.id());
        return grade > 1 ? name.append(" " + "I".repeat(grade)) : name;
    }

    @Override
    public Component getName(ItemStack stack) {
        MutableComponent name = Component.translatable(getDescriptionId());
        int grade = grade(stack);
        return grade > 1 ? name.append(" " + "I".repeat(grade)) : name;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("weather.wetterwerkstatt." + weather.id() + ".short").withStyle(ChatFormatting.GRAY));
        for (Weather part : weather.basics()) {
            if (part != weather) {
                lines.add(Component.translatable("weather.wetterwerkstatt." + part.id() + ".short").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        lines.add(Component.translatable("tooltip.wetterwerkstatt.throw").withStyle(ChatFormatting.BLUE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.5f,
                0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
        if (!level.isClientSide) {
            BottleEntity bottle = new BottleEntity(level, player, stack.copyWithCount(1));
            bottle.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 0.9f, 0.5f);
            level.addFreshEntity(bottle);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
