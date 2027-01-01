package io.github.stanis360.atomwerk.machine;

import io.github.stanis360.atomwerk.Content;
import io.github.stanis360.atomwerk.Element;
import io.github.stanis360.atomwerk.recipe.Book;
import io.github.stanis360.atomwerk.recipe.CatchRecipe;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/** Der Anfang: Element einstellen, Bruchstein in die Hand, drehen. Kein Strom, kein Zufall. */
public final class HandSplitter extends BlockEntity {
    private Element element = Element.FE;
    private int progress;
    private int turns;
    /** Nur fürs Bild: wo die Kurbel gerade steht. */
    public float angle;

    public HandSplitter(BlockPos pos, BlockState state) {
        super(Content.HAND_SPLITTER.get(), pos, state);
    }

    public Element element() {
        return element;
    }

    public int progress() {
        return progress;
    }

    public int turns() {
        return turns;
    }

    @Nullable
    public CatchRecipe recipe() {
        List<CatchRecipe> all = level == null ? List.of() : Book.hand(level);
        return all.stream().filter(r -> r.element() == element).findFirst().orElse(all.isEmpty() ? null : all.getFirst());
    }

    public void choose(Element element) {
        this.element = element;
        progress = 0;
        changed();
    }

    /** Leere Hand: nächstes Element, geduckt das vorige. */
    void turn(Player player) {
        List<CatchRecipe> all = Book.hand(level);
        if (all.isEmpty()) {
            return;
        }
        int at = Math.max(0, all.indexOf(recipe()));
        choose(all.get(Math.floorMod(at + (player.isSecondaryUseActive() ? -1 : 1), all.size())).element());
        level.playSound(null, worldPosition, SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.6F, 1.4F);
        player.displayClientMessage(Component.translatable("message.atomwerk.hand_set", element.label(), recipe().result().getHoverName()), true);
    }

    public void crank(Player player, ItemStack stack) {
        CatchRecipe recipe = recipe();
        if (!(level instanceof ServerLevel server) || recipe == null) {
            return;
        }
        stack.consume(1, player);
        turns++;
        progress++;
        server.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.25F, 1.2F + progress * 0.1F);
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()), worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5,
                6, 0.15, 0.05, 0.15, 0.05);
        if (progress >= recipe.hand()) {
            progress = 0;
            ItemHandlerHelper.giveItemToPlayer(player, recipe.result().copy());
            server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.3F);
        }
        player.displayClientMessage(Component.translatable("message.atomwerk.hand", recipe.result().getHoverName(), progress == 0 ? recipe.hand() : progress, recipe.hand()), true);
        changed();
    }

    private void changed() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("element", element.getSerializedName());
        tag.putInt("progress", progress);
        tag.putInt("turns", turns);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (Element e : Element.ALL) {
            if (e.getSerializedName().equals(tag.getString("element"))) {
                element = e;
            }
        }
        progress = tag.getInt("progress");
        turns = tag.getInt("turns");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
