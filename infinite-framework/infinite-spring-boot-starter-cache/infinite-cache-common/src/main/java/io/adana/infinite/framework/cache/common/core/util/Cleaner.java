package io.adana.infinite.framework.cache.common.core.util;

import io.adana.infinite.framework.cache.common.core.support.embedded.LinkedHashMapCache;
import io.adana.infinite.framework.cache.common.core.executor.CacheExecutor;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-28 15:24
 * @version: 1.0
 */
@SuppressWarnings("rawtypes")
public class Cleaner {

    private static final ConcurrentLinkedQueue<WeakReference<LinkedHashMapCache>> LINKED_HASH_MAP_CACHES = new ConcurrentLinkedQueue<>();

    static {
        try (ScheduledExecutorService executorService = CacheExecutor.defaultExecutor()) {
            executorService.scheduleWithFixedDelay(Cleaner::run, 60, 60, TimeUnit.SECONDS);
        }
    }

    public static void add(LinkedHashMapCache cache) {
        LINKED_HASH_MAP_CACHES.add(new WeakReference<>(cache));
    }

    private static void run() {
        Iterator<WeakReference<LinkedHashMapCache>> it = LINKED_HASH_MAP_CACHES.iterator();
        while (it.hasNext()) {
            WeakReference<LinkedHashMapCache> ref = it.next();
            LinkedHashMapCache c = ref.get();
            if (c == null) {
                it.remove();
            } else {
                c.cleanExpiredEntry();
            }
        }
    }
}
