package io.adana.infinite.framework.cache.core.executor;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * @author stanley
 * @description:
 * @date 2025-05-23 9:47
 * @version 1.0
 */
public class CacheExecutor {

    private static final int DEFAULT_CORE_SIZE =
            Math.min(4, Runtime.getRuntime().availableProcessors());

    private static final int HEAVY_IO_POOL_SIZE = 10;

    protected static volatile ScheduledExecutorService defaultExecutor;
    protected static volatile ScheduledExecutorService heavyIOExecutor;

    private static final AtomicInteger THREAD_COUNT = new AtomicInteger(0);

    static {
        Runtime.getRuntime()
                .addShutdownHook(new Thread(CacheExecutor::shutdownExecutors, "CacheShutdownHook"));
    }

    /** 关闭所有执行器 */
    public static void shutdownExecutors() {
        shutdownExecutor(defaultExecutor);
        shutdownExecutor(heavyIOExecutor);
    }

    private static void shutdownExecutor(ScheduledExecutorService executor) {
        if (executor != null) {
            executor.shutdownNow();
            try {
                executor.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public static ScheduledExecutorService defaultExecutor() {
        return initExecutorIfNeeded(
                () -> defaultExecutor,
                () -> {
                    ThreadFactory tf = createThreadFactory("InfCacheDefaultExecutor", false);
                    ScheduledThreadPoolExecutor executor =
                            new ScheduledThreadPoolExecutor(DEFAULT_CORE_SIZE, tf);
                    configureExecutor(executor);
                    return executor;
                },
                e -> defaultExecutor = e);
    }

    /**
     * 获取重IO执行器，用于IO密集型任务
     *
     * @return 重IO线程池执行器
     */
    public static ScheduledExecutorService heavyIOExecutor() {
        return initExecutorIfNeeded(
                () -> heavyIOExecutor,
                () -> {
                    ThreadFactory tf = createThreadFactory("InfCacheHeavyIOExecutor", true);
                    ScheduledThreadPoolExecutor executor =
                            new ScheduledThreadPoolExecutor(
                                    HEAVY_IO_POOL_SIZE, tf, new ThreadPoolExecutor.DiscardPolicy());
                    configureExecutor(executor);
                    return executor;
                },
                e -> heavyIOExecutor = e);
    }

    public static void setDefaultExecutor(ScheduledExecutorService executor) {
        CacheExecutor.defaultExecutor = executor;
    }

    public static void setHeavyIOExecutor(ScheduledExecutorService heavyIOExecutor) {
        CacheExecutor.heavyIOExecutor = heavyIOExecutor;
    }

    private static <T extends ScheduledExecutorService> T initExecutorIfNeeded(
            Supplier<T> currentGetter, Supplier<T> creator, java.util.function.Consumer<T> setter) {

        T current = currentGetter.get();
        if (current != null) {
            return current;
        }

        synchronized (CacheExecutor.class) {
            current = currentGetter.get();
            if (current == null) {
                current = creator.get();
                setter.accept(current);
            }
            return current;
        }
    }

    private static ThreadFactory createThreadFactory(String namePrefix, boolean useCounter) {
        return r -> {
            String threadName =
                    useCounter ? namePrefix + THREAD_COUNT.getAndIncrement() : namePrefix;

            Thread t = new Thread(r, threadName);
            t.setDaemon(true);

            ClassLoader classLoader = CacheExecutor.class.getClassLoader();
            if (classLoader == null) {
                classLoader = ClassLoader.getSystemClassLoader();
            }
            t.setContextClassLoader(classLoader);

            return t;
        };
    }

    private static void configureExecutor(ScheduledThreadPoolExecutor executor) {
        // 可以在这里添加通用的线程池配置
        executor.setRemoveOnCancelPolicy(true);
    }
}
