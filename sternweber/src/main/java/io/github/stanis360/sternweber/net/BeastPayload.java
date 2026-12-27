package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.ModContent;
import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.beast.Beast;
import io.github.stanis360.sternweber.beast.Beasts;
import io.github.stanis360.sternweber.block.LoomBlockEntity;
import io.github.stanis360.sternweber.item.WandData;
import io.github.stanis360.sternweber.item.WandItem;
import io.github.stanis360.sternweber.logic.BeastKind;
import io.github.stanis360.sternweber.magic.Progress;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Der Spieler hat im Menü des Stabs etwas mit seinen Sternentieren gemacht.
 *
 * @param beast Nummer des Tiers, bei CALL die Art
 * @param slot  Platz des Wunsches, bei WISH mit -1 ein neuer
 */
public record BeastPayload(Action action, int beast, int slot, int count, boolean hold, ItemStack stack) implements CustomPacketPayload {
    public enum Action { LIST, CALL, FEED, REST, RELEASE, GUIDE, WISH }

    public static final Type<BeastPayload> TYPE = new Type<>(Sternweber.id("beast"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BeastPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Action.values()[Math.floorMod(i, Action.values().length)], Action::ordinal), BeastPayload::action,
            ByteBufCodecs.VAR_INT, BeastPayload::beast,
            ByteBufCodecs.VAR_INT, BeastPayload::slot,
            ByteBufCodecs.VAR_INT, BeastPayload::count,
            ByteBufCodecs.BOOL, BeastPayload::hold,
            ItemStack.OPTIONAL_STREAM_CODEC, BeastPayload::stack,
            BeastPayload::new);

    public BeastPayload(Action action, int beast) {
        this(action, beast, 0, 0, false, ItemStack.EMPTY);
    }

    @Override
    public Type<BeastPayload> type() {
        return TYPE;
    }

    public static void handle(BeastPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack wand = player.getMainHandItem();
        WandData data = wand.getItem() instanceof WandItem ? wand.get(ModContent.WAND_DATA.get()) : null;
        LoomBlockEntity loom = data == null ? null : WandItem.loom(player, data);
        if (loom == null) {
            return;
        }
        Beasts beasts = loom.beasts();
        Beast beast = beasts.get(payload.beast);
        if (payload.action == Action.CALL) {
            beasts.call(BeastKind.byIndex(payload.beast), player);
        } else if (beast != null) {
            switch (payload.action) {
                case FEED -> {
                    if (beasts.feed(beast)) {
                        Progress.award(player, "beast_fed");
                    }
                }
                case REST -> beasts.rest(beast);
                case RELEASE -> beasts.release(beast, player);
                case GUIDE -> wand.set(ModContent.WAND_DATA.get(), data.withGuide(beast.id()));
                case WISH -> beasts.wish(beast, payload.slot, payload.stack, payload.count, payload.hold);
                default -> { }
            }
        }
        BeastsPayload.send(player, loom);
    }
}
