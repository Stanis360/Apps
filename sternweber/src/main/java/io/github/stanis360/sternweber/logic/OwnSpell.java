package io.github.stanis360.sternweber.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Ein selbst zusammengesetzter Zauber: Die Form sagt, wie er wirkt, die Farben sagen der Reihe nach, was er tut. */
public record OwnSpell(Shape shape, List<StarColor> colors) {
    public static final int MAX_STARS = 5;
    /** So viele eigene Zauber merkt sich ein Stab. */
    public static final int SLOTS = 6;
    public static final OwnSpell EMPTY = new OwnSpell(Shape.CHAIN, List.of());

    /** Gleiche Farben direkt hintereinander zählen als ein stärkerer Schritt. */
    public record Step(StarColor color, int strength) {}

    /** Fertige Zauber zum Übernehmen. */
    public enum Template {
        MELT(Shape.CHAIN, StarColor.GOLD, StarColor.GOLD, StarColor.RED, StarColor.VIOLET),
        VEIN(Shape.CROWN, StarColor.GOLD, StarColor.VIOLET),
        HARVEST(Shape.RING, StarColor.GOLD, StarColor.GREEN, StarColor.VIOLET),
        GROW(Shape.RING, StarColor.GREEN, StarColor.GREEN),
        HOME(Shape.TRIANGLE, StarColor.VIOLET, StarColor.WHITE),
        BLINK(Shape.CHAIN, StarColor.VIOLET),
        BRIDGE(Shape.CHAIN, StarColor.WHITE, StarColor.WHITE, StarColor.VIOLET),
        SHIELD(Shape.TRIANGLE, StarColor.WHITE, StarColor.GREEN, StarColor.GREEN),
        FROST(Shape.HOURGLASS, StarColor.BLUE, StarColor.BLUE, StarColor.GOLD),
        COLLECT(Shape.HOURGLASS, StarColor.VIOLET);

        public final OwnSpell spell;

        Template(Shape shape, StarColor... colors) {
            spell = new OwnSpell(shape, List.of(colors));
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public OwnSpell {
        colors = List.copyOf(colors.subList(0, Math.min(colors.size(), MAX_STARS)));
    }

    public boolean isEmpty() {
        return colors.isEmpty();
    }

    public List<Step> steps() {
        List<Step> steps = new ArrayList<>();
        for (StarColor color : colors) {
            Step last = steps.isEmpty() ? null : steps.getLast();
            if (last != null && last.color == color) {
                steps.set(steps.size() - 1, new Step(color, last.strength + 1));
            } else {
                steps.add(new Step(color, 1));
            }
        }
        return steps;
    }

    /** Höchste Stärke einer Farbe, 0 wenn sie nicht vorkommt. */
    public int strength(StarColor color) {
        return steps().stream().filter(step -> step.color == color).mapToInt(Step::strength).max().orElse(0);
    }

    public double cost() {
        double perStar = switch (shape) {
            case TRIANGLE -> 10;
            case CHAIN -> 12;
            case KITE -> 14;
            case RING -> 16;
            case CROWN -> 18;
            case HOURGLASS -> 50;
        };
        return perStar * colors.size();
    }

    /** Schlüssel des Textes, der sagt, was der Stern an dieser Stelle bewirkt. */
    public String describe(int index) {
        StarColor color = colors.get(index);
        if (index > 0 && colors.get(index - 1) == color) {
            return "again." + color.id();
        }
        List<StarColor> before = colors.subList(0, index);
        boolean loot = before.contains(StarColor.GOLD) && shape != Shape.TRIANGLE;
        if (loot && (color == StarColor.RED || color == StarColor.VIOLET || color == StarColor.GREEN && harvestsOnly())) {
            return "after_gold." + color.id();
        }
        if (color == StarColor.WHITE && shape == Shape.TRIANGLE && before.contains(StarColor.VIOLET)) {
            return "after_violet.white";
        }
        if (color == StarColor.VIOLET && shape == Shape.CHAIN && before.contains(StarColor.WHITE)) {
            return "after_white.violet";
        }
        return shape.id() + "." + color.id();
    }

    /** Flächenzauber ernten nur Pflanzen, damit sie nie die eigene Insel abbauen. */
    public boolean harvestsOnly() {
        return shape == Shape.RING || shape == Shape.HOURGLASS;
    }

    /** Ein Sternenauge kann niemanden versetzen. Zauber nur aus Violett bewirken dort nichts, außer sie sammeln ein. */
    public boolean suitsEye() {
        return harvestsOnly() || shape == Shape.KITE || colors.stream().anyMatch(color -> color != StarColor.VIOLET);
    }

    public OwnSpell withShape(Shape newShape) {
        return new OwnSpell(newShape, colors);
    }

    public OwnSpell add(StarColor color) {
        List<StarColor> list = new ArrayList<>(colors);
        list.add(color);
        return new OwnSpell(shape, list);
    }

    public OwnSpell remove(int index) {
        List<StarColor> list = new ArrayList<>(colors);
        list.remove(index);
        return new OwnSpell(shape, list);
    }
}
