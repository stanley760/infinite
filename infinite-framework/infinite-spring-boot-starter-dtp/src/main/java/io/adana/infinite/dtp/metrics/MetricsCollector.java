package io.adana.infinite.dtp.metrics;

import io.adana.infinite.dtp.monitor.ThreadPoolStats;

/**
 * 指标采集器接口，不同后端（Micrometer / Logging）各自实现。
 * <p>
 * 由 {@link io.adana.infinite.dtp.monitor.DtpMonitor} 在每个采集周期调用，
 * 将 {@link ThreadPoolStats} 推送到对应后端（如 Prometheus / 日志文件）。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface MetricsCollector {

    /**
     * 采集器类型标识，对应 {@code dtp.collector-types} 配置项。
     *
     * @return 类型标识
     */
    String type();

    /**
     * 采集单个线程池的指标。
     *
     * @param stats 指标快照
     */
    void collect(ThreadPoolStats stats);
}
