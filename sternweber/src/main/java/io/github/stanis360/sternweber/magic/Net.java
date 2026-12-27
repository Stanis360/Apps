package io.github.stanis360.sternweber.magic;

import io.github.stanis360.sternweber.block.LoomBlockEntity;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Das ME-Netz, an dem ein Webstuhl hängt. Nur diese Schnittstelle kennt der Rest der Mod, darum läuft sie auch ohne AE2. */
public interface Net {
    /** Was aus einer Bestellung geworden ist. */
    enum Order { ORDERED, NO_PATTERN, NO_INGREDIENTS, NO_CPU }

    /** Der Inhalt eines ME-Netzes wie eine große Kiste. */
    interface Items extends IItemHandler {
        /** @return wie viele davon nicht hineinpassen */
        int put(ItemStack stack, boolean simulate);
    }

    /** Baut die Verbindung für einen Webstuhl, null ohne AE2. */
    final class Access {
        @Nullable
        public static Function<LoomBlockEntity, Net> loom;
        /** Findet das Netz, zu dem ein Block gehört, etwa ein Terminal oder Kabel. */
        public static BiFunction<ServerLevel, BlockPos, @Nullable Items> block = (level, pos) -> null;

        private Access() {}
    }

    void tick(ServerLevel level);

    void close();

    /** Ob ein laufendes Netz angeschlossen ist. */
    boolean linked();

    @Nullable
    Items items();

    /** @return so viel Licht hat das Netz angenommen */
    long putLight(long amount);

    long takeLight(long amount);

    long light();

    /** Lässt das Netz etwas herstellen. Läuft dafür schon ein Auftrag, passiert nichts weiter. */
    Order order(ServerLevel level, ItemStack stack, int count);
}
