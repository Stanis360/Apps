package io.github.stanis360.sternweber.net;

import io.github.stanis360.sternweber.Sternweber;
import io.github.stanis360.sternweber.item.OwnSpells;
import io.github.stanis360.sternweber.item.WandItem;
import io.github.stanis360.sternweber.logic.OwnSpell;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Der Spieler hat im Menü des Stabs einen eigenen Zauber geändert oder gewählt. */
public record WandPayload(int slot, OwnSpell spell) implements CustomPacketPayload {
    public static final Type<WandPayload> TYPE = new Type<>(Sternweber.id("wand"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WandPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WandPayload::slot, OwnSpells.SPELL_STREAM_CODEC, WandPayload::spell, WandPayload::new);

    @Override
    public Type<WandPayload> type() {
        return TYPE;
    }

    public static void handle(WandPayload payload, IPayloadContext context) {
        WandItem.setOwn(context.player().getMainHandItem(), payload.slot(), payload.spell());
    }
}
