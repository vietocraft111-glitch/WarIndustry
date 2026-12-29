package dev.warindustry.core.concurrent;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Ограниченный пул для работы с базой данных вне главного потока. */
public final class DatabaseExecutor implements Executor {

    private final ThreadPoolExecutor pool;

    public DatabaseExecutor(int threads, int queueCapacity) {
        AtomicInteger counter = new AtomicInteger();
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "WarIndustry-DB-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        this.pool = new ThreadPoolExecutor(
                threads, threads, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(queueCapacity), factory);
    }

    @Override
    public void execute(Runnable command) {
        pool.execute(command);
    }

    /** Ставит задачу в очередь. Отклонённая задача завершается ошибкой, а не теряется молча. */
    public <T> CompletableFuture<T> submit(Callable<T> work) {
        Task<T> task = new Task<>(work);
        try {
            pool.execute(task);
        } catch (RejectedExecutionException e) {
            task.future.completeExceptionally(e);
        }
        return task.future;
    }

    public int queuedTasks() {
        return pool.getQueue().size();
    }

    /**
     * Перестаёт принимать задачи и ждёт завершения уже поставленных.
     *
     * @return {@code true}, если все задачи выполнены; иначе невыполненные отменены
     */
    public boolean shutdown(Duration timeout) {
        pool.shutdown();
        try {
            if (pool.awaitTermination(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                return true;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        List<Runnable> dropped = pool.shutdownNow();
        for (Runnable runnable : dropped) {
            if (runnable instanceof Task<?> task) {
                task.future.completeExceptionally(new CancellationException("Плагин выключается"));
            }
        }
        return false;
    }

    private static final class Task<T> implements Runnable {

        private final Callable<T> work;
        private final CompletableFuture<T> future = new CompletableFuture<>();

        private Task(Callable<T> work) {
            this.work = work;
        }

        @Override
        public void run() {
            try {
                future.complete(work.call());
            } catch (Throwable e) {
                future.completeExceptionally(e);
            }
        }
    }
}
