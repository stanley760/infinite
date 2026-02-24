package io.adana.infinite.framework.cache.common.core.manager;

import java.util.function.Supplier;

/**
 * @author stanley
 * @description:
 * @datetime 2025-06-19 9:22
 * @version: 1.0
 */
public class CacheContextManager {

    private static final ThreadLocal<Integer> CACHE_THREAD_LOCAL = ThreadLocal.withInitial(() -> 0);


    public static <T> T enableCache(Supplier<T> callback) {
        Integer count = CACHE_THREAD_LOCAL.get();
        try {
            CACHE_THREAD_LOCAL.set(count + 1);
            return callback.get();
        } finally {
            CACHE_THREAD_LOCAL.set(count - 1);
        }
    }

    public static void enable() {
        Integer var = CACHE_THREAD_LOCAL.get();
        CACHE_THREAD_LOCAL.set(var + 1);
    }

    public static void disable() {
        Integer var = CACHE_THREAD_LOCAL.get();
        CACHE_THREAD_LOCAL.set(var - 1);
    }

    public static boolean isEnabled() {
        return CACHE_THREAD_LOCAL.get() > 0;
    }
}
