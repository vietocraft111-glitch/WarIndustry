package dev.warindustry.core.lifecycle;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceLifecycleTest {

    private final AtomicInteger closed = new AtomicInteger();

    @Test
    void stopClosesResourceExactlyOnce() {
        ServiceLifecycle<AutoCloseable> lifecycle = new ServiceLifecycle<>();
        lifecycle.start(() -> closed::incrementAndGet, Runnable::run);
        assertEquals(ServiceState.READY, lifecycle.state());

        lifecycle.stop();
        lifecycle.stop();

        assertEquals(1, closed.get());
        assertEquals(ServiceState.STOPPED, lifecycle.state());
        assertTrue(lifecycle.service().isEmpty());
    }

    @Test
    void resourceCreatedAfterStopIsClosedImmediately() {
        ServiceLifecycle<AutoCloseable> lifecycle = new ServiceLifecycle<>();
        List<Runnable> delayed = new ArrayList<>();
        lifecycle.start(() -> closed::incrementAndGet, delayed::add);

        lifecycle.stop();
        delayed.get(0).run();

        assertEquals(1, closed.get());
        assertEquals(ServiceState.STOPPED, lifecycle.state());
    }

    @Test
    void startupFailureIsRemembered() {
        ServiceLifecycle<AutoCloseable> lifecycle = new ServiceLifecycle<>();
        lifecycle.start(() -> {
            throw new IllegalStateException("нет соединения");
        }, Runnable::run);

        assertEquals(ServiceState.FAILED, lifecycle.state());
        assertEquals("нет соединения", lifecycle.failure().orElseThrow().getMessage());
    }
}
