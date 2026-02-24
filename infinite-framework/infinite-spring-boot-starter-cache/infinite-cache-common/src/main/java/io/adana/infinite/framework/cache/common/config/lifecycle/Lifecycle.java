package io.adana.infinite.framework.cache.common.config.lifecycle;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/14 13:37
 **/
public interface Lifecycle {
    void init();

    void shutdown();

    boolean isInitialized();

    boolean isShutdown();
}
