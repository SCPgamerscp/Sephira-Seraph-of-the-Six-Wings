package com.sephira.boss.combat;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression tests for {@link DelayedActionQueue}, specifically covering the Phase 3
 * Grand Judgment nested scheduling pattern that previously caused ConcurrentModificationException.
 */
class DelayedActionQueueTest {

    @Test
    void testNestedGrandJudgmentSchedulingDoesNotThrowCME() {
        DelayedActionQueue queue = new DelayedActionQueue();
        List<String> events = new ArrayList<>();

        // Exact Phase 3 castGrandJudgment schedule layout:
        // Wave 1 (Divine Lightning) at tick 8
        queue.schedule(8, () -> events.add("lightning"));
        // Wave 2 (Longinus) at tick 26 -> schedules nested wave at +6 (tick 32)
        queue.schedule(26, () -> {
            events.add("longinus_cast");
            queue.schedule(6, () -> events.add("longinus_erupt"));
        });
        // Wave 3 (Triple Angel Beam) at tick 50 -> schedules 3 nested beams at +6, +17, +28
        queue.schedule(50, () -> {
            events.add("beam_cast");
            queue.schedule(6, () -> events.add("beam_1"));
            queue.schedule(17, () -> events.add("beam_2"));
            queue.schedule(28, () -> events.add("beam_3"));
        });
        // Wave 4 (God Spark) at tick 88
        queue.schedule(88, () -> events.add("god_spark"));

        assertDoesNotThrow(() -> {
            for (int tick = 1; tick <= 100; tick++) {
                queue.tick(() -> true);
            }
        });

        assertEquals(
                List.of("lightning", "longinus_cast", "longinus_erupt", "beam_cast", "beam_1", "beam_2", "beam_3", "god_spark"),
                events
        );
        assertTrue(queue.isEmpty());
    }

    @Test
    void testClearInsideCallbackDoesNotThrowCME() {
        DelayedActionQueue queue = new DelayedActionQueue();
        List<String> executed = new ArrayList<>();

        queue.schedule(1, () -> {
            executed.add("phase_change");
            queue.clear();
        });
        queue.schedule(5, () -> executed.add("stale_future_task"));

        assertDoesNotThrow(() -> {
            for (int tick = 1; tick <= 10; tick++) {
                queue.tick(() -> true);
            }
        });

        assertEquals(List.of("phase_change"), executed);
        assertTrue(queue.isEmpty());
    }

    @Test
    void testStopsRemainingDueTasksWhenEntityDiesMidTick() {
        DelayedActionQueue queue = new DelayedActionQueue();
        AtomicBoolean alive = new AtomicBoolean(true);
        List<String> executed = new ArrayList<>();

        queue.schedule(1, () -> {
            executed.add("first");
            alive.set(false);
        });
        queue.schedule(1, () -> executed.add("second_should_skip"));

        queue.tick(alive::get);
        assertEquals(List.of("first"), executed);
    }
}
