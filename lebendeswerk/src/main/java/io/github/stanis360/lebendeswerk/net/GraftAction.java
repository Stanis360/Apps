package io.github.stanis360.lebendeswerk.net;

import io.github.stanis360.lebendeswerk.Lebendeswerk;
import io.github.stanis360.lebendeswerk.item.Living;
import io.github.stanis360.lebendeswerk.item.OrganItem;
import io.github.stanis360.lebendeswerk.logic.Graft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Schaltet ein Modul um oder nimmt es heraus. */
public record GraftAction(int slot, int graft, boolean remove) implements CustomPacketPayload {
    public static final Type<GraftAction> TYPE = new Type<>(Lebendeswerk.id("graft"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GraftAction> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, GraftAction::slot, ByteBufCodecs.VAR_INT, GraftAction::graft,
            ByteBufCodecs.BOOL, GraftAction::remove, GraftAction::new);

    @Override
    public Type<GraftAction> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        apply(context.player());
    }

    public void apply(Player player) {
        if (slot < 0 || slot >= EquipmentSlot.values().length || graft < 0 || graft >= Graft.values().length) {
            return;
        }
        ItemStack stack = player.getItemBySlot(EquipmentSlot.values()[slot]);
        Graft which = Graft.values()[graft];
        if (!Living.is(stack) || Living.installed(stack, which) == 0) {
            return;
        }
        if (remove) {
            ItemHandlerHelper.giveItemToPlayer(player, Living.remove(stack, which));
        } else if (which != Graft.STORE) {
            OrganItem.toggle(stack, which.id());
        }
    }
}
