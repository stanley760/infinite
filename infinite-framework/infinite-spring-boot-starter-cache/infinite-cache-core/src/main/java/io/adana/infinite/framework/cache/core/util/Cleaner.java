package io.adana.infinite.framework.cache.core.util;

import io.adana.infinite.framework.cache.core.executor.CacheExecutor;
import io.adana.infinite.framework.cache.core.support.embedded.LinkedHashMapCache;
import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;

/**
 * @author stanley
 * @description:
 * @date 2025-05-28 15:24
 * @version 1.0
 */
@SuppressWarnings("rawtypes")
public class Cleaner {

    private static final ConcurrentLinkedQueue<WeakReference<LinkedHashMapCache>>
            LINKED_HASH_MAP_CACHES = new ConcurrentLinkedQueue<>();

    static {
        CacheExecutor.defaultExecutor()
                .scheduleWithFixedDelay(Cleaner::run, 60, 60, TimeUnit.SECONDS);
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
