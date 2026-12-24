package io.github.stanis360.beutegolem.item;

public final class RuneItem extends HintItem {
    public final Rune rune;

    public RuneItem(Rune rune, Properties properties) {
        super(properties);
        this.rune = rune;
    }
}
