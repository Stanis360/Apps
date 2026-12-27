package io.github.stanis360.sternweber.logic;

import java.util.List;
import java.util.Locale;

/** Die sechs Sternentiere. Jedes gehört zu einer Farbe und hat eine Aufgabe. */
public enum BeastKind {
    FOX(StarColor.RED, List.of(BeastRole.TAKE, BeastRole.GIVE), Pick.ITEMS),
    OWL(StarColor.VIOLET, List.of(BeastRole.GIVE, BeastRole.TAKE), Pick.ITEMS),
    HARE(StarColor.GREEN, List.of(BeastRole.WORK), Pick.NOTHING),
    WHALE(StarColor.BLUE, List.of(BeastRole.WORK, BeastRole.GIVE), Pick.NOTHING),
    LION(StarColor.GOLD, List.of(BeastRole.WORK), Pick.NOTHING),
    SWAN(StarColor.WHITE, List.of(BeastRole.TAKE, BeastRole.GIVE), Pick.POTIONS);

    /** Was man für das Tier auswählen kann. */
    public enum Pick { NOTHING, ITEMS, POTIONS }

    public final StarColor color;
    /** Aufgaben, die ein Platz haben kann, in der Reihenfolge beim Anklicken. */
    public final List<BeastRole> roles;
    public final Pick pick;

    BeastKind(StarColor color, List<BeastRole> roles, Pick pick) {
        this.color = color;
        this.roles = roles;
        this.pick = pick;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static BeastKind byIndex(int index) {
        return values()[Math.floorMod(index, values().length)];
    }
}
