package dev.warindustry.core.lifecycle;

import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Асинхронный запуск и безопасная остановка одного ресурса.
 * Если остановка случилась раньше окончания запуска, созданный ресурс сразу закрывается.
 */
public final class ServiceLifecycle<T extends AutoCloseable> {

    private ServiceState state = ServiceState.NOT_STARTED;
    private T service;
    private Throwable failure;

    public CompletableFuture<ServiceState> start(Callable<T> factory, Executor executor) {
        synchronized (this) {
            if (state != ServiceState.NOT_STARTED) {
                throw new IllegalStateException("Служба уже запускалась");
            }
            state = ServiceState.STARTING;
        }
        CompletableFuture<ServiceState> result = new CompletableFuture<>();
        try {
            executor.execute(() -> {
                try {
                    result.complete(accept(factory.call()));
                } catch (Exception | LinkageError e) {
                    result.complete(fail(e));
                } catch (Throwable e) {
                    fail(e);
                    result.completeExceptionally(e);
                }
            });
        } catch (RuntimeException e) {
            result.complete(fail(e));
        }
        return result;
    }

    public synchronized ServiceState state() {
        return state;
    }

    public synchronized Optional<T> service() {
        return Optional.ofNullable(service);
    }

    public synchronized Optional<Throwable> failure() {
        return Optional.ofNullable(failure);
    }

    public void stop() {
        T current;
        synchronized (this) {
            state = ServiceState.STOPPED;
            current = service;
            service = null;
        }
        close(current);
    }

    private ServiceState accept(T created) {
        synchronized (this) {
            if (state != ServiceState.STOPPED) {
                service = created;
                state = ServiceState.READY;
                return state;
            }
        }
        close(created);
        return ServiceState.STOPPED;
    }

    private synchronized ServiceState fail(Throwable error) {
        failure = error;
        if (state != ServiceState.STOPPED) {
            state = ServiceState.FAILED;
        }
        return state;
    }

    private void close(T resource) {
        if (resource == null) {
            return;
        }
        try {
            resource.close();
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось закрыть ресурс", e);
        }
    }
}
