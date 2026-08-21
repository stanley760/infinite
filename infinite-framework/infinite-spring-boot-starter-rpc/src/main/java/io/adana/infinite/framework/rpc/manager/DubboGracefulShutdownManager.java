package io.adana.infinite.framework.rpc.manager;

import jakarta.annotation.PreDestroy;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;

/**
 * Dubbo 优雅停机管理器
 *
 * <p>在 Spring 容器关闭时（{@code @PreDestroy}），先下线所有 Dubbo 服务， 再等待在途请求完成，最后才允许进程退出。
 *
 * <p>停机流程：
 *
 * <ol>
 *   <li>收到关闭信号 → 下线所有 Dubbo 服务（拒绝新请求）
 *   <li>等待在途请求完成（通过 {@link CountDownLatch} 等待 inFlightCounter 归零或超时）
 *   <li>超时后强制退出
 * </ol>
 *
 * <p>lifecycle manager 缺失时（非 Web 应用或 lifecycle 关闭）跳过第 1 步，仅等待在途请求完成。
 *
 * <p>配合 K8s 的 {@code terminationGracePeriodSeconds} 和 {@code preStop} 钩子使用，可实现零丢包滚动发布。
 *
 * @author stanley
 */
@Slf4j
public class DubboGracefulShutdownManager {

    /** 在途请求计数器 */
    private final AtomicInteger inFlightCounter = new AtomicInteger(0);

    /** 等待在途请求完成的超时时间（ms） */
    private final long shutdownTimeoutMs;

    /** 计数归零通知锁（替代轮询） */
    private final Object countLock = new Object();

    /** 可为 null：非 Web 应用或 lifecycle 关闭时无 manager，停机仅等待在途请求 */
    private final DubboServiceLifecycleManager lifecycleManager;

    public DubboGracefulShutdownManager(
            DubboServiceLifecycleManager lifecycleManager, long shutdownTimeoutMs) {
        this.lifecycleManager = lifecycleManager;
        this.shutdownTimeoutMs = shutdownTimeoutMs;
    }

    /** 在途请求进入时调用 */
    public void onRequestStart() {
        inFlightCounter.incrementAndGet();
    }

    /** 在途请求完成时调用 */
    public void onRequestEnd() {
        int remaining = inFlightCounter.decrementAndGet();
        if (remaining <= 0) {
            // 通知等待线程：在途请求已全部完成
            synchronized (countLock) {
                countLock.notifyAll();
            }
        }
    }

    /** 获取当前在途请求数 */
    public int getInFlightCount() {
        return inFlightCounter.get();
    }

    /**
     * 优雅停机入口
     *
     * <p>由 Spring {@code @PreDestroy} 触发，确保在 Spring 容器关闭前执行。
     */
    @PreDestroy
    public void gracefulShutdown() {
        log.info("[GracefulShutdown] Starting graceful shutdown...");

        // 1. 下线所有 Dubbo 服务（拒绝新请求）；lifecycle manager 缺失时降级为仅等待在途请求
        if (lifecycleManager != null) {
            try {
                lifecycleManager.offlineAllServices();
                log.info("[GracefulShutdown] All Dubbo services offline.");
            } catch (Exception e) {
                log.warn("[GracefulShutdown] Failed to offline services", e);
            }
        } else {
            log.info(
                    "[GracefulShutdown] Lifecycle manager unavailable (non-web application or "
                            + "lifecycle disabled), skip offlining services");
        }

        // 2. 等待在途请求完成（使用 wait/notify 替代轮询）
        long deadline = System.currentTimeMillis() + shutdownTimeoutMs;
        int remaining = inFlightCounter.get();
        while (remaining > 0 && System.currentTimeMillis() < deadline) {
            log.info(
                    "[GracefulShutdown] Waiting for {} in-flight requests to complete...",
                    remaining);
            synchronized (countLock) {
                try {
                    long waitMs = Math.min(1000, deadline - System.currentTimeMillis());
                    if (waitMs > 0) {
                        countLock.wait(waitMs);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            remaining = inFlightCounter.get();
        }

        if (remaining > 0) {
            log.warn(
                    "[GracefulShutdown] Timeout! {} in-flight requests still pending after {}ms. Forcing shutdown.",
                    remaining,
                    shutdownTimeoutMs);
        } else {
            log.info("[GracefulShutdown] All in-flight requests completed. Safe to shutdown.");
        }
    }
}
