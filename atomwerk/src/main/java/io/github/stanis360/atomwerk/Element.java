package io.github.stanis360.atomwerk;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

/** Die Elemente, die im Ring fließen. Reihenfolge nach Ordnungszahl, sie steht auch in den Spielständen. */
public enum Element implements StringRepresentable {
    H(1, 0xF2F6FF), LI(3, 0xC9A6FF), C(6, 0x3C4248), N(7, 0x5B7BFF), O(8, 0xFF5A52), F(9, 0xB8F06A), NA(11, 0xB57BE8), AL(13, 0xC5D4DE),
    SI(14, 0x8C9BB0), P(15, 0xFF9A3D), S(16, 0xFFE24A), CL(17, 0x58D86A), CA(20, 0xF0E6CC), FE(26, 0xE0A58A), CU(29, 0xE8763A), SN(50, 0xBFD3CF),
    OS(76, 0x7FB4D8), AU(79, 0xFFC928), PB(82, 0x6C6A8C), U(92, 0x7FD06A), YL(39, 0xD8E03A);

    public static final Codec<Element> CODEC = StringRepresentable.fromEnum(Element::values);
    public static final Element[] ALL = values();
    public static final int COUNT = ALL.length;
    public final int number;
    public final int color;
    public final String symbol;

    Element(int number, int color) {
        this.number = number;
        this.color = color;
        symbol = name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent label() {
        return Component.translatable("element.atomwerk." + getSerializedName());
    }
}
