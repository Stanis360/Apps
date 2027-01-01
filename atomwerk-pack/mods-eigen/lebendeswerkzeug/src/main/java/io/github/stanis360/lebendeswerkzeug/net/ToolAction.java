package io.github.stanis360.lebendeswerkzeug.net;

import io.github.stanis360.lebendeswerkzeug.Content;
import io.github.stanis360.lebendeswerkzeug.LebendesWerkzeug;
import io.github.stanis360.lebendeswerkzeug.logic.Trait;
import io.github.stanis360.lebendeswerkzeug.offshoot.Gene;
import io.github.stanis360.lebendeswerkzeug.offshoot.Kind;
import io.github.stanis360.lebendeswerkzeug.tool.Goals;
import io.github.stanis360.lebendeswerkzeug.tool.Growth;
import io.github.stanis360.lebendeswerkzeug.tool.Life;
import io.github.stanis360.lebendeswerkzeug.tool.Pouch;
import java.util.Optional;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Ein Klick im Menü des Werkzeugs. Gemeint ist immer das Werkzeug in dieser Hand. */
public record ToolAction(boolean offhand, Op op, int value) implements CustomPacketPayload {
    public enum Op {
        /** Frisst ein Stück aus dem Inventarfach {@code value}. */
        EAT_ONE,
        EAT_STACK,
        GROW, CHOOSE, TOGGLE, PICK, SNACKS, FORGET_HOME,
        /** Aus dem Inventarfach {@code value} in den Beutel und aus dem Beutelfach zurück. */
        STORE, TAKE
    }

    public static final Type<ToolAction> TYPE = new Type<>(LebendesWerkzeug.id("action"));
    public static final StreamCodec<FriendlyByteBuf, ToolAction> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ToolAction::offhand,
            ByteBufCodecs.idMapper(i -> Op.values()[Math.clamp(i, 0, Op.values().length - 1)], Op::ordinal), ToolAction::op,
            ByteBufCodecs.VAR_INT, ToolAction::value,
            ToolAction::new);

    @Override
    public Type<ToolAction> type() {
        return TYPE;
    }

    public static void handle(ToolAction action, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
            action.run(player);
        }
    }

    public void run(ServerPlayer player) {
        ItemStack tool = player.getItemInHand(offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!Life.is(tool)) {
            return;
        }
        switch (op) {
            case EAT_ONE, EAT_STACK -> {
                if (value >= 0 && value < player.getInventory().items.size()) {
                    Growth.eat(tool, player.getInventory().items.get(value), op == Op.EAT_ONE ? 1 : 64, player);
                }
            }
            case STORE -> {
                if (value >= 0 && value < player.getInventory().items.size() && Pouch.put(tool, player.getInventory().items.get(value))) {
                    Growth.sound(player, SoundEvents.BUNDLE_INSERT, 1);
                }
            }
            case TAKE -> {
                ItemHandlerHelper.giveItemToPlayer(player, Pouch.take(tool, value));
                Growth.sound(player, SoundEvents.BUNDLE_REMOVE_ONE, 1);
            }
            case GROW -> Growth.grow(tool, player);
            case CHOOSE -> {
                if (value >= 0 && value < Trait.values().length) {
                    Growth.choose(tool, player, Trait.values()[value]);
                }
            }
            case TOGGLE -> Growth.toggle(tool, player, value);
            case PICK -> pick(tool, player);
            case SNACKS -> {
                Life.Edit life = Life.of(tool).edit();
                life.snacks = !life.snacks;
                life.save(tool);
            }
            case FORGET_HOME -> {
                Life.Edit life = Life.of(tool).edit();
                life.home = Optional.empty();
                life.save(tool);
            }
        }
    }

    private void pick(ItemStack tool, ServerPlayer player) {
        Life life = Life.of(tool);
        if (life.buds() <= 0 || value < 0 || value >= Kind.values().length) {
            return;
        }
        Life.Edit edit = life.edit();
        edit.buds--;
        edit.save(tool);
        ItemStack offshoot = Content.OFFSHOOTS.get(Kind.values()[value]).toStack();
        offshoot.set(Content.GENE.get(), Gene.of(life));
        ItemHandlerHelper.giveItemToPlayer(player, offshoot);
        Growth.sound(player, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 1.2f);
        Goals.give(player, "offshoot");
    }
}
