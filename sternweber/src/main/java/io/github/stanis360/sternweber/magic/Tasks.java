package io.github.stanis360.sternweber.magic;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.IntConsumer;

/** Kleine Aufgaben, die über mehrere Server-Ticks laufen, etwa ein Meteorschauer oder eine wachsende Insel. */
public final class Tasks {
    private static final List<Task> RUNNING = new ArrayList<>();
    private static final List<Task> ADDED = new ArrayList<>();

    private static final class Task {
        private final int ticks;
        private final IntConsumer action;
        private int age;

        Task(int ticks, IntConsumer action) {
            this.ticks = ticks;
            this.action = action;
        }
    }

    private Tasks() {}

    /** Ruft die Aktion in den nächsten Ticks auf, mit 0 bis ticks - 1. */
    public static void run(int ticks, IntConsumer action) {
        ADDED.add(new Task(ticks, action));
    }

    public static void later(int delay, Runnable action) {
        run(delay + 1, tick -> {
            if (tick == delay) {
                action.run();
            }
        });
    }

    public static void tick() {
        RUNNING.addAll(ADDED);
        ADDED.clear();
        for (Iterator<Task> it = RUNNING.iterator(); it.hasNext(); ) {
            Task task = it.next();
            task.action.accept(task.age++);
            if (task.age >= task.ticks) {
                it.remove();
            }
        }
    }

    public static void clear() {
        RUNNING.clear();
        ADDED.clear();
    }
}
