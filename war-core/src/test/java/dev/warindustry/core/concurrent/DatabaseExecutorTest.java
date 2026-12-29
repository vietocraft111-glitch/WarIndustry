package dev.warindustry.core.concurrent;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseExecutorTest {

    @Test
    void shutdownFinishesQueuedTasks() {
        DatabaseExecutor executor = new DatabaseExecutor(1, 100);
        AtomicInteger done = new AtomicInteger();
        for (int i = 0; i < 20; i++) {
            executor.submit(done::incrementAndGet);
        }

        assertTrue(executor.shutdown(Duration.ofSeconds(5)));
        assertEquals(20, done.get());
    }

    @Test
    void tasksRunOutsideCallingThread() throws Exception {
        DatabaseExecutor executor = new DatabaseExecutor(1, 100);
        String name = executor.submit(() -> Thread.currentThread().getName()).get(5, TimeUnit.SECONDS);
        executor.shutdown(Duration.ofSeconds(5));

        assertTrue(name.startsWith("WarIndustry-DB-"));
    }

    @Test
    void rejectedAndDroppedTasksFailInsteadOfHanging() throws Exception {
        DatabaseExecutor executor = new DatabaseExecutor(1, 100);
        CountDownLatch running = new CountDownLatch(1);
        executor.submit(() -> {
            running.countDown();
            Thread.sleep(10_000);
            return null;
        });
        CompletableFuture<Integer> queued = executor.submit(() -> 1);
        assertTrue(running.await(5, TimeUnit.SECONDS));

        assertFalse(executor.shutdown(Duration.ofMillis(100)));
        assertTrue(queued.isCompletedExceptionally());
        assertTrue(executor.submit(() -> 2).isCompletedExceptionally());
    }
}
