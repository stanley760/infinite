package io.adana.infinite.framework.cache.common.config.lifecycle;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/14 13:38
 **/
public interface LifecycleHandler {
    void onInit();

    void onShutdown();
}
