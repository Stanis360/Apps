package io.github.stanis360.leerenwerk.anlage;

import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Meldet Leerenbohrer, Kraftwerke, Speicher und die Weltmaschine an. */
public final class Anlagen {
    private Anlagen() {}

    /** Wird aus dem statischen Teil von Register aufgerufen, dort sind die DeferredRegister schon da. */
    public static void laden() {}

    public static void faehigkeiten(RegisterCapabilitiesEvent e) {}
}
