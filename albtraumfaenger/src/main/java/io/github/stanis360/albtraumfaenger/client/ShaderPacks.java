package io.github.stanis360.albtraumfaenger.client;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/** Fragt Iris, ob ein Shaderpaket läuft. Iris muss dafür nicht installiert sein. */
final class ShaderPacks {
    @Nullable
    private static final MethodHandle IN_USE = find("isShaderPackInUse");
    @Nullable
    private static final MethodHandle SHADOW = find("isRenderingShadowPass");

    private ShaderPacks() {}

    /** Shaderpakete zeichnen Blöcke nur mit eigenen Programmen und verschlucken fremde. */
    static boolean active() {
        return ask(IN_USE);
    }

    static boolean drawingShadows() {
        return ask(SHADOW);
    }

    private static boolean ask(@Nullable MethodHandle question) {
        try {
            return question != null && (boolean) question.invoke();
        } catch (Throwable e) {
            return false;
        }
    }

    @Nullable
    private static MethodHandle find(String method) {
        if (!ModList.get().isLoaded("iris")) {
            return null;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(api, method, MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (ReflectiveOperationException | LinkageError e) {
            LogUtils.getLogger().warn("Albtraumfänger: Iris antwortet nicht, mit Shadern kann der Traumhimmel falsch aussehen", e);
            return null;
        }
    }
}
