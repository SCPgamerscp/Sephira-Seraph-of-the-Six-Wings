package com.sephira.boss.combat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Re-entrancy-safe delayed action queue for entity tick scheduling.
 *
 * Collects due tasks in a first pass before executing any callbacks in a second pass,
 * so callbacks may safely call {@link #schedule(int, Runnable)} or {@link #clear()}
 * without ever throwing {@link java.util.ConcurrentModificationException}.
 */
public final class DelayedActionQueue {
    private static final class Entry {
        int ticksRemaining;
        final Runnable task;

        Entry(int ticksRemaining, Runnable task) {
            this.ticksRemaining = ticksRemaining;
            this.task = task;
        }
    }

    private final List<Entry> pending = new ArrayList<>();

    public void schedule(int delayTicks, Runnable task) {
        if (task == null) return;
        this.pending.add(new Entry(Math.max(1, delayTicks), task));
    }

    public void clear() {
        this.pending.clear();
    }

    public int size() {
        return this.pending.size();
    }

    public boolean isEmpty() {
        return this.pending.isEmpty();
    }

    /**
     * Advances all scheduled tasks by 1 tick and runs every task whose countdown hits 0.
     *
     * @param shouldContinue checked before each due task executes (e.g., {@code this::isAlive})
     */
    public void tick(BooleanSupplier shouldContinue) {
        if (this.pending.isEmpty()) return;

        List<Runnable> dueTasks = null;
        Iterator<Entry> it = this.pending.iterator();
        while (it.hasNext()) {
            Entry entry = it.next();
            entry.ticksRemaining--;
            if (entry.ticksRemaining <= 0) {
                it.remove();
                if (dueTasks == null) {
                    dueTasks = new ArrayList<>();
                }
                dueTasks.add(entry.task);
            }
        }

        if (dueTasks != null) {
            for (Runnable task : dueTasks) {
                if (!shouldContinue.getAsBoolean()) break;
                task.run();
            }
        }
    }
}
