package io.github.stanis360.himmelszentrale.hub;

import io.github.stanis360.himmelszentrale.logic.State;
import io.github.stanis360.himmelszentrale.logic.Trend;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/** Was ein Leser über eine Anlage herausgefunden hat. */
public final class Report {
    private State state;
    private Component headline;
    private boolean urgent;
    private long power;
    private final List<Component> notes = new ArrayList<>();
    private final List<Gauge> gauges = new ArrayList<>();

    private Report(State state, Component headline) {
        this.state = state;
        this.headline = headline;
    }

    public static Report of(State state, Component headline) {
        return new Report(state, headline);
    }

    /** Mit einem Text der Zentrale. */
    public static Report say(State state, String key, Object... args) {
        return new Report(state, text(key, args));
    }

    /** Mit einem Text, den die andere Mod schon selbst hat. */
    public static Report theirs(State state, String key, Object... args) {
        return new Report(state, Component.translatable(key, args));
    }

    public static Component text(String key, Object... args) {
        return Component.translatable("status.himmelszentrale." + key, args);
    }

    /** Läuft nur ein paar Sekunden lang ab, also sofort melden und nicht erst abwarten. */
    public Report urgent() {
        urgent = true;
        return this;
    }

    /** Verschlechtert den Zustand, wenn der neue schlimmer ist. Der alte Satz bleibt als Hinweis stehen. */
    public Report worsen(State worse, Component why) {
        if (worse.rank() < state.rank()) {
            notes.addFirst(headline);
            state = worse;
            headline = why;
        } else {
            notes.add(why);
        }
        return this;
    }

    public Report note(String key, Object... args) {
        notes.add(text(key, args));
        return this;
    }

    public Report note(Component note) {
        notes.add(note);
        return this;
    }

    public Report gauge(String key, double value, double max, int color, Gauge.Unit unit) {
        gauges.add(new Gauge(key, whole(value), whole(max), color, unit, false, Trend.UNKNOWN));
        return this;
    }

    public Report percent(String key, double share, int color) {
        return gauge(key, Math.clamp(share, 0, 1) * 100, 100, color, Gauge.Unit.PERCENT);
    }

    public Report number(String key, double value, Gauge.Unit unit) {
        return gauge(key, value, 0, 0xFFFFFF, unit);
    }

    /** Ein Vorrat. Wie lange er reicht, schätzt die Zentrale aus dem Verlauf. */
    public Report supply(String key, double value, double max, int color, Gauge.Unit unit) {
        gauges.add(new Gauge(key, whole(value), whole(max), color, unit, true, Trend.UNKNOWN));
        return this;
    }

    /** Ein Vorrat, dessen Verbrauch die Anlage selbst kennt. */
    public Report supply(String key, double value, double max, int color, Gauge.Unit unit, double secondsLeft) {
        gauges.add(new Gauge(key, whole(value), whole(max), color, unit, true, (int) Math.clamp(secondsLeft, 0, Integer.MAX_VALUE)));
        return this;
    }

    public Report energy(double value, double max) {
        return max <= 0 ? this : gauge("energy", value, max, Gauge.ENERGY, Gauge.Unit.ENERGY);
    }

    /** Erzeugter Strom in FE pro Tick, zählt in die Summe. */
    public Report makes(long fePerTick) {
        power = Math.max(0, fePerTick);
        return number("output", power, Gauge.Unit.ENERGY_RATE);
    }

    private static long whole(double value) {
        return Math.max(0, Math.round(value));
    }

    public State state() {
        return state;
    }

    public Component headline() {
        return headline;
    }

    public boolean isUrgent() {
        return urgent;
    }

    public long power() {
        return power;
    }

    public List<Component> notes() {
        return notes;
    }

    public List<Gauge> gauges() {
        return gauges;
    }
}
