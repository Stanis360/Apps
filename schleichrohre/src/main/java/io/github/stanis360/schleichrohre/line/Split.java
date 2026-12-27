package io.github.stanis360.schleichrohre.line;

/** Verteilt eine Menge auf Ziele. {@code Sink} sagt, wie viel ein Ziel wirklich genommen hat. */
public final class Split {
    @FunctionalInterface
    public interface Sink {
        int put(int target, int amount);
    }

    private Split() {}

    /** Reihum und möglichst gleich viel für jedes Ziel, beginnend bei {@code first}. Gibt zurück, was übrig bleibt. */
    public static int evenly(int amount, int targets, int first, Sink sink) {
        if (targets <= 0) {
            return amount;
        }
        boolean[] full = new boolean[targets];
        int open = targets;
        while (amount > 0 && open > 0) {
            int share = Math.max(1, (amount + open - 1) / open);
            for (int i = 0; i < targets && amount > 0; i++) {
                int target = Math.floorMod(first + i, targets);
                if (full[target]) {
                    continue;
                }
                int want = Math.min(share, amount);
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

    /** Der Reihe nach: erst wenn ein Ziel voll ist, kommt das nächste dran. */
    public static int inOrder(int amount, int targets, Sink sink) {
        for (int i = 0; i < targets && amount > 0; i++) {
            amount -= sink.put(i, amount);
        }
        return amount;
    }
}
