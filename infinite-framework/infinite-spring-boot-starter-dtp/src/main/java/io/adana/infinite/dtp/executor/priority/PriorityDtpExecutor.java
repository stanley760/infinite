package io.adana.infinite.dtp.executor.priority;

import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.task.runnable.DtpRunnable;
import java.util.Comparator;
import java.util.concurrent.*;
import lombok.extern.slf4j.Slf4j;

/**
 * PriorityDtpExecutor related, extending DtpExecutor, implements priority feature
 *
 * @author <a href = "mailto:kamtohung@gmail.com">KamTo Hung</a>
 * @since 1.1.7
 */
@Slf4j
public class PriorityDtpExecutor extends DtpExecutor {

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            int capacity) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                new PriorityBlockingQueue<>(capacity),
                Executors.defaultThreadFactory(),
                new AbortPolicy());
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            int capacity,
            ThreadFactory threadFactory) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                new PriorityBlockingQueue<>(capacity),
                threadFactory,
                new AbortPolicy());
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            int capacity,
            RejectedExecutionHandler handler) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                new PriorityBlockingQueue<>(capacity),
                Executors.defaultThreadFactory(),
                handler);
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            int capacity,
            ThreadFactory threadFactory,
            RejectedExecutionHandler handler) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                new PriorityBlockingQueue<>(capacity),
                threadFactory,
                handler);
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            PriorityBlockingQueue<Runnable> workQueue) {
        super(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                Executors.defaultThreadFactory(),
                new AbortPolicy());
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            PriorityBlockingQueue<Runnable> workQueue,
            ThreadFactory threadFactory) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                threadFactory,
                new AbortPolicy());
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            PriorityBlockingQueue<Runnable> workQueue,
            RejectedExecutionHandler handler) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                Executors.defaultThreadFactory(),
                handler);
    }

    public PriorityDtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            PriorityBlockingQueue<Runnable> workQueue,
            ThreadFactory threadFactory,
            RejectedExecutionHandler handler) {
        super(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                threadFactory,
                handler);
    }

    @Override
    protected <T> RunnableFuture<T> newTaskFor(Runnable runnable, T value) {
        return new PriorityFutureTask<>(runnable, value);
    }

    @Override
    protected <T> RunnableFuture<T> newTaskFor(Callable<T> callable) {
        return new PriorityFutureTask<>(callable);
    }

    public void execute(Runnable command, int priority) {
        super.execute(PriorityRunnable.of(command, priority));
    }

    @Override
    public Future<?> submit(Runnable task) {
        return super.submit(PriorityRunnable.of(task, Priority.LOWEST_PRECEDENCE));
    }

    public Future<?> submit(Runnable task, int priority) {
        return super.submit(PriorityRunnable.of(task, priority));
    }

    @Override
    public <T> Future<T> submit(Runnable task, T result) {
        return super.submit(PriorityRunnable.of(task, Priority.LOWEST_PRECEDENCE), result);
    }

    public <T> Future<T> submit(Runnable task, T result, int priority) {
        return super.submit(PriorityRunnable.of(task, priority), result);
    }

    @Override
    public <T> Future<T> submit(Callable<T> task) {
        return super.submit(PriorityCallable.of(task, Priority.LOWEST_PRECEDENCE));
    }

    public <T> Future<T> submit(Callable<T> task, int priority) {
        return super.submit(PriorityCallable.of(task, priority));
    }

    /**
     * Priority Comparator
     *
     * @return Comparator
     */
    public static Comparator<Runnable> getRunnableComparator() {
        return (o1, o2) -> {
            if (!(o1 instanceof DtpRunnable) || !(o2 instanceof DtpRunnable)) {
                return 0;
            }
            Runnable po1 = ((DtpRunnable) o1).getOriginRunnable();
            Runnable po2 = ((DtpRunnable) o2).getOriginRunnable();
            if (po1 instanceof Priority && po2 instanceof Priority) {
                return Integer.compare(
                        ((Priority) po1).getPriority(), ((Priority) po2).getPriority());
            }
            return 0;
        };
    }
}
