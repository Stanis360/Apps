package io.github.stanis360.atomwerk.machine;

import net.minecraft.util.StringRepresentable;

public enum Kind implements StringRepresentable {
    HANDSPALTER, SPALTER, FAENGER, FUEGEKAMMER, LUFTSAMMLER, SOLEPUMPE, KERNSCHMIEDE, LEITSTAND, URKNALL;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public boolean collector() {
        return this == LUFTSAMMLER || this == SOLEPUMPE;
    }
}
