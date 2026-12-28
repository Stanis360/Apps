package io.github.stanis360.bunkerwerk.anlage;

import io.github.stanis360.bunkerwerk.Register;
import io.github.stanis360.bunkerwerk.leitung.LeitungBE;
import io.github.stanis360.bunkerwerk.leitung.LeitungBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Meldet die elf Anlagen, ihre Füllblöcke und die Leitung an. */
public final class AnlagenRegister {
    public static final Map<String, DeferredBlock<AnlagenBlock>> ANLAGEN = new LinkedHashMap<>();
    private static final Map<String, Supplier<BlockEntityType<AnlagenBE>>> TYPEN = new LinkedHashMap<>();
    public static final DeferredBlock<AnlagenteilBlock> TEIL;
    public static final DeferredBlock<LeitungBlock> LEITUNG;
    public static final Supplier<BlockEntityType<LeitungBE>> LEITUNG_BE;

    static {
        gross("tunnelbohrer", BohrerBE::new);
        gross("schrottschacht", SchrottBE::new);
        gross("tiefbrunnen", BrunnenBE::new);
        gross("schwungrad", SchwungradBE::new);
        gross("erdwaerme", ErdwaermeBE::new);
        gross("dieselblock", VerbrennerBE::new);
        gross("gasturbine", VerbrennerBE::new);
        gross("plasmakraftwerk", PlasmaBE::new);
        anlage("akku", false, AkkuBE::new, Register.geraet());
        anlage("tank", false, TankBE::new, Register.geraet());
        // Die Weltmaschine steht für immer
        anlage("weltmaschine", true, WeltmaschineBE::new, Register.geraet().strength(-1, 3_600_000).noLootTable());
        TEIL = Register.BLOECKE.registerBlock("anlagenteil", AnlagenteilBlock::new, Register.geraet().dynamicShape().noLootTable());
        Register.BLOCK.put("anlagenteil", TEIL);
        LEITUNG = Register.block("leitung", LeitungBlock::new, Register.geraet().strength(0.4f, 6).sound(SoundType.COPPER), io.github.stanis360.bunkerwerk.item.WerksBlockItem::new);
        LEITUNG_BE = Register.be("leitung", LeitungBE::new, LEITUNG);
    }

    private AnlagenRegister() {}

    private static void gross(String id, BiFunction<BlockPos, BlockState, AnlagenBE> bau) {
        anlage(id, true, bau, Register.geraet());
    }

    private static void anlage(String id, boolean gross, BiFunction<BlockPos, BlockState, AnlagenBE> bau, BlockBehaviour.Properties p) {
        DeferredBlock<AnlagenBlock> b = Register.block(id, q -> new AnlagenBlock(id, gross, bau, q), p, AnlagenItem::new);
        ANLAGEN.put(id, b);
        TYPEN.put(id, Register.be(id, bau::apply, b));
    }

    static BlockEntityType<AnlagenBE> typ(BlockState s) {
        return typ(((AnlagenBlock) s.getBlock()).id);
    }

    public static BlockEntityType<AnlagenBE> typ(String id) {
        return TYPEN.get(id).get();
    }

    /** Stößt nur das Laden der Klasse an. */
    public static void laden() {}
}
