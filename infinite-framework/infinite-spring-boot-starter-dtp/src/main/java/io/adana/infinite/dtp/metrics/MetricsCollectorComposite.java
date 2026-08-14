package io.adana.infinite.dtp.metrics;

import io.adana.infinite.dtp.monitor.ThreadPoolStats;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * 组合采集器，按配置的 collector-types 聚合多个 {@link MetricsCollector} 同时执行。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class MetricsCollectorComposite implements MetricsCollector {

    private final List<MetricsCollector> collectors;

    public MetricsCollectorComposite(List<MetricsCollector> collectors) {
        this.collectors = collectors != null ? collectors : List.of();
    }

    @Override
    public String type() {
        return "composite";
    }

    @Override
    public void collect(ThreadPoolStats stats) {
        for (MetricsCollector collector : collectors) {
            try {
                collector.collect(stats);
            } catch (Exception e) {
                log.error(
                        "MetricsCollector [{}] collect failed, tpName: {}",
                        collector.type(),
                        stats.getThreadPoolName(),
                        e);
            }
        }
    }
}
