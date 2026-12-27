package io.github.stanis360.schleichrohre.line;

/** Verteilt eine Menge auf Ziele. {@code Sink} sagt, wie viel ein Ziel wirklich genommen hat. */
public final class Split {
    @FunctionalInterface
    public interface Sink {
        int put(int target, int amount);
    }

    private Split() {}

    /**
     * Reihum und möglichst gleich viel für jedes Ziel, beginnend bei {@code first}. Weniger als {@code chunk} auf einmal bekommt nur das letzte,
     * damit große Mengen nicht in lauter Einzelstücke zerfallen. Gibt zurück, was übrig bleibt.
     */
    public static int evenly(int amount, int targets, int first, int chunk, Sink sink) {
        boolean[] full = new boolean[targets];
        int open = targets;
        while (amount > 0 && open > 0) {
            int ahead = open;
            for (int i = 0; i < targets && amount > 0; i++) {
                int target = Math.floorMod(first + i, targets);
                if (full[target]) {
                    continue;
                }
                int want = Math.min(Math.max(chunk, (amount + ahead - 1) / ahead), amount);
                ahead--;
                int got = sink.put(target, want);
                amount -= got;
                if (got < want) {
                    full[target] = true;
                    open--;
                }
            }
        }
        return amount;
    }

    /** Wer beim nächsten Mal anfängt, damit auf Dauer jeder gleich viel bekommt. */
    public static int next(int first, int moved, int targets, int chunk) {
        int served = (moved + chunk - 1) / chunk;
        return Math.floorMod(first + (served < targets ? served : moved % targets), targets);
    }

    /** Der Reihe nach: erst wenn ein Ziel voll ist, kommt das nächste dran. */
    public static int inOrder(int amount, int targets, Sink sink) {
        for (int i = 0; i < targets && amount > 0; i++) {
            amount -= sink.put(i, amount);
        }
        return amount;
    }
}
