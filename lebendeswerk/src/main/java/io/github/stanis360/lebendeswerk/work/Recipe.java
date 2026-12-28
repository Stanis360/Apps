package io.github.stanis360.lebendeswerk.work;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * Was man von außen bestellen kann, zum Beispiel aus AE2. {@code promise} ist der Weg, dessen Ergebnis das Haus verspricht. Er braucht nur seine
 * Zutaten und was das Haus immer hat. {@code routes} sind alle Wege zum selben Ziel, die mindestens so viel ergeben, der beste zuerst. Ist etwa genug
 * Säure da, wird es mehr als versprochen. Ist sie alle, geht es ohne weiter.
 */
public record Recipe(Way promise, List<Way> routes) {
    public String id() {
        return promise.id();
    }

    /** Wege mit demselben Ziel haben dieselbe Gruppe. */
    static String goal(Way way) {
        return way.program().equals(Ways.ORE) ? way.id().substring(0, way.id().lastIndexOf('/')) : way.id();
    }

    /** {@code rivals} haben alle dasselbe Ziel. */
    static Recipe of(Way promise, List<Way> rivals) {
        List<Way> routes = new ArrayList<>(rivals.stream().filter(way -> way.rank() >= promise.rank()).toList());
        routes.sort((a, b) -> b.rank() - a.rank());
        return new Recipe(promise, List.copyOf(routes));
    }

    /** Das Gegenstück zu {@link #id}. */
    @Nullable
    static Recipe find(Ways all, String id) {
        Way promise = all.byId(id);
        if (promise == null || promise.makes().isEmpty()) {
            return null;
        }
        Ways.Program program = all.program(promise.organ(), promise.program());
        return of(promise, program.ways.stream().filter(way -> goal(way).equals(goal(promise))).toList());
    }

    /** Wie oft {@code route} läuft, um eine bestellte Portion zu verarbeiten. */
    int times(Way route) {
        return Math.max(1, promise.items().getFirst().count() / route.items().getFirst().count());
    }
}
