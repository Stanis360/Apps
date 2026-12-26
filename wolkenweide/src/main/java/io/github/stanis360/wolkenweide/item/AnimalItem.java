package io.github.stanis360.wolkenweide.item;

import io.github.stanis360.wolkenweide.ModContent;
import io.github.stanis360.wolkenweide.animal.Product;
import io.github.stanis360.wolkenweide.animal.Species;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Ein Tier in einem Wölkchen. Auf den Seilanker geklickt zieht es nach oben. */
public final class AnimalItem extends Item {
    public AnimalItem(Properties properties) {
        super(properties);
    }

    public static Species species(ItemStack stack) {
        Species species = Species.byId(stack.getOrDefault(ModContent.ANIMAL, ""));
        return species == null ? Species.CHICKEN : species;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.wolkenweide.cloud_animal.of", Component.translatable(species(stack).key()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Species species = species(stack);
        lines.add(Component.translatable("item.wolkenweide.cloud_animal.gives", yields(species)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.wolkenweide.cloud_animal.hint" + (species.wild() ? "" : ".special")).withStyle(ChatFormatting.GRAY));
    }

    /** Aufzählung der Erträge, zum Beispiel "Ei, Feder". */
    public static Component yields(Species species) {
        MutableComponent all = Component.empty();
        for (Product product : species.products) {
            if (!all.getSiblings().isEmpty()) {
                all.append(", ");
            }
            all.append(name(species, product));
        }
        return all;
    }

    public static Component name(Species species, Product product) {
        return switch (product.liquid()) {
            case MILK, LAVA -> product.liquid().fluid().getFluidType().getDescription();
            default -> product.items().size() == 1 ? new ItemStack(product.items().getFirst().get()).getHoverName()
                    : Component.translatable("product.wolkenweide." + species.id);
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Species species = species(context.getItemInHand());
        Player player = context.getPlayer();
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        if (!species.wild()) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.wolkenweide.only_cloud"), true);
            }
            return InteractionResult.CONSUME;
        }
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        if (species.body.spawn(level, at, MobSpawnType.BUCKET) != null) {
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.CONSUME;
    }
}
