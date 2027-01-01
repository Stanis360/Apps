package io.github.stanis360.bunkerwerk.anlage;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.IPatternDetailsDecoder;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import io.github.stanis360.bunkerwerk.Register;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Ein Muster ohne Zutaten: die Weltmaschine macht den Gegenstand nur aus Strom. Als Vorlage dient eine Weltmaschine mit einer Notiz, was sie bauen soll. */
public record WeltMuster(AEItemKey getDefinition, AEItemKey was) implements IPatternDetails {
    private static final String NOTIZ = "bunkerwerk_muster";

    static WeltMuster von(ItemStack vorlage, Level l) {
        CompoundTag t = new CompoundTag();
        t.put(NOTIZ, vorlage.copyWithCount(1).save(l.registryAccess()));
        ItemStack s = new ItemStack(Register.BLOCK.get("weltmaschine").get());
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return new WeltMuster(AEItemKey.of(s), AEItemKey.of(vorlage));
    }

    @Override
    public IInput[] getInputs() {
        return new IInput[0];
    }

    @Override
    public List<GenericStack> getOutputs() {
        return List.of(new GenericStack(was, 1));
    }

    /** Damit laufende Bestellungen einen Neustart überleben. */
    static void anmelden() {
        PatternDetailsHelper.registerDecoder(new IPatternDetailsDecoder() {
            @Override
            public boolean isEncodedPattern(ItemStack s) {
                CustomData d = s.get(DataComponents.CUSTOM_DATA);
                return d != null && s.is(Register.BLOCK.get("weltmaschine").get().asItem()) && d.contains(NOTIZ);
            }

            @Nullable
            @Override
            public IPatternDetails decodePattern(AEItemKey k, Level l) {
                ItemStack s = k.toStack();
                if (!isEncodedPattern(s)) {
                    return null;
                }
                ItemStack was = ItemStack.parseOptional(l.registryAccess(), s.get(DataComponents.CUSTOM_DATA).copyTag().getCompound(NOTIZ));
                return was.isEmpty() ? null : new WeltMuster(k, AEItemKey.of(was));
            }
        });
    }
}
