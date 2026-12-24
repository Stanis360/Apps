package io.github.stanis360.beutegolem.item;

/** Ein stärkerer Körper für den Golem. */
public final class BodyItem extends HintItem {
    public final int tier;

    public BodyItem(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }
}
