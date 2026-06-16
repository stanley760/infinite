package io.adana.infinite.framework.rpc.manager;

import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.PreDestroy;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dubbo 优雅停机管理器
 * <p>
 * 在 Spring 容器关闭时（{@code @PreDestroy}），先下线所有 Dubbo 服务，
 * 再等待在途请求完成，最后才允许进程退出。
 * </p>
 * <p>
 * 停机流程：
 * <ol>
 *   <li>收到关闭信号 → 下线所有 Dubbo 服务（拒绝新请求）</li>
 *   <li>等待在途请求完成（轮询 inFlightCounter 直至为 0 或超时）</li>
 *   <li>超时后强制退出</li>
 * </ol>
 * </p>
 * <p>
 * 配合 K8s 的 {@code terminationGracePeriodSeconds} 和
 * {@code preStop} 钩子使用，可实现零丢包滚动发布。
 * </p>
 *
 * @author stanley
 */
@Slf4j
public class DubboGracefulShutdownManager {

    /** 在途请求计数器 */
    private final AtomicInteger inFlightCounter = new AtomicInteger(0);

    /** 等待在途请求完成的超时时间（ms） */
    private final long shutdownTimeoutMs;

    /** 轮询间隔（ms） */
    private static final long POLL_INTERVAL_MS = 200;

    private final DubboServiceLifecycleManager lifecycleManager;

    public DubboGracefulShutdownManager(DubboServiceLifecycleManager lifecycleManager,
                                         long shutdownTimeoutMs) {
        this.lifecycleManager = lifecycleManager;
        this.shutdownTimeoutMs = shutdownTimeoutMs;
    }

    /**
     * 在途请求进入时调用
     */
    public void onRequestStart() {
        inFlightCounter.incrementAndGet();
    }

    /**
     * 在途请求完成时调用
     */
    public void onRequestEnd() {
        inFlightCounter.decrementAndGet();
    }

    /**
     * 获取当前在途请求数
     */
    public int getInFlightCount() {
        return inFlightCounter.get();
    }

    /**
     * 优雅停机入口
     * <p>
     * 由 Spring {@code @PreDestroy} 触发，确保在 Spring 容器关闭前执行。
     * </p>
     */
    @PreDestroy
    public void gracefulShutdown() {
        log.info("[GracefulShutdown] Starting graceful shutdown...");

        // 1. 下线所有 Dubbo 服务（拒绝新请求）
        try {
            lifecycleManager.offlineAllServices();
            log.info("[GracefulShutdown] All Dubbo services offline.");
        } catch (Exception e) {
            log.warn("[GracefulShutdown] Failed to offline services", e);
        }

        // 2. 等待在途请求完成
        long deadline = System.currentTimeMillis() + shutdownTimeoutMs;
        int remaining = inFlightCounter.get();
        while (remaining > 0 && System.currentTimeMillis() < deadline) {
            log.info("[GracefulShutdown] Waiting for {} in-flight requests to complete...", remaining);
            try {
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            remaining = inFlightCounter.get();
        }

        if (remaining > 0) {
            log.warn("[GracefulShutdown] Timeout! {} in-flight requests still pending after {}ms. Forcing shutdown.",
                    remaining, shutdownTimeoutMs);
        } else {
            log.info("[GracefulShutdown] All in-flight requests completed. Safe to shutdown.");
        }
    }
}
