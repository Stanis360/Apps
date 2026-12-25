package io.github.stanis360.traumaquarium.mixin;

import io.github.stanis360.traumaquarium.Hooks;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Reicht die Klassen der anderen Mods an {@link Hooks} weiter, bevor sie geladen werden. */
public final class MachinePlugin implements IMixinConfigPlugin {
    @Override
    public void preApply(String targetName, ClassNode target, String mixinName, IMixinInfo info) {
        Hooks.applyAll(targetName, target);
    }

    @Override
    public void postApply(String targetName, ClassNode target, String mixinName, IMixinInfo info) {}

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetName, String mixinName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {}

    @Override
    public List<String> getMixins() {
        return null;
    }
}
