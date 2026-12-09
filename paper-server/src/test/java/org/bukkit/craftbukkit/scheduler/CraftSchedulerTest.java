package org.bukkit.craftbukkit.scheduler;

import java.lang.reflect.Field;
import org.bukkit.plugin.Plugin;
import org.bukkit.support.environment.Normal;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Normal
public class CraftSchedulerTest {

    private static Plugin mockPlugin() {
        final Plugin plugin = mock(Plugin.class);
        when(plugin.isEnabled()).thenReturn(true);
        return plugin;
    }

    private static CraftTask head(final CraftScheduler scheduler) throws ReflectiveOperationException {
        final Field field = CraftScheduler.class.getDeclaredField("head");
        field.setAccessible(true);
        return (CraftTask) field.get(scheduler);
    }

    @Test
    public void testHeadDoesNotRetainProcessedTask() throws ReflectiveOperationException {
        // The async scheduler instance shares the queue logic but does not start any thread pools.
        final CraftScheduler scheduler = new CraftScheduler(true);
        final CraftTask task = (CraftTask) scheduler.runTask(mockPlugin(), () -> {
        });

        scheduler.parsePending();

        final CraftTask head = head(scheduler);
        assertEquals(-1, head.getTaskId(), "head should be a fresh sentinel");
        assertNull(head.rTask, "head should not retain the processed runnable");
        assertSame(task, scheduler.pending.peek(), "the processed task should still be queued for execution");
    }

    @Test
    public void testTasksAddedAfterDrainAreStillProcessed() throws ReflectiveOperationException {
        final CraftScheduler scheduler = new CraftScheduler(true);
        scheduler.runTask(mockPlugin(), () -> {
        });
        scheduler.parsePending();

        final CraftTask second = (CraftTask) scheduler.runTask(mockPlugin(), () -> {
        });
        scheduler.parsePending();

        assertEquals(2, scheduler.pending.size(), "both tasks should be pending");
        assertTrue(scheduler.pending.contains(second), "task added after a drain must remain reachable from the queue head");
    }
}
