package io.github.stanis360.stahlhimmel.data;

import io.github.stanis360.stahlhimmel.Kind;
import io.github.stanis360.stahlhimmel.ModContent;
import java.util.List;
import net.minecraft.world.item.Item;

/** Was der Ausbau auf die nächste Stufe kostet. */
public record Upgrade(Item item, int count) {
    public static final int PARTS = 3;

    public static List<Upgrade> to(Kind kind, int tier) {
        if (tier > kind.maxTier) {
            return List.of();
        }
        int times = kind.form == Kind.Form.SMALL ? 1 : 2;
        return List.of(new Upgrade(ModContent.casing(tier).get(), times), new Upgrade(ModContent.motor(tier).get(), 2 * times), new Upgrade(ModContent.circuit(tier).get(), 2 * times));
    }
}
