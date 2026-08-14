package io.adana.infinite.dtp.metrics;

import io.adana.infinite.dtp.monitor.ThreadPoolStats;
import lombok.extern.slf4j.Slf4j;

/**
 * 日志指标采集器，将指标快照输出到日志文件，供 ELK / Loki 等日志平台采集。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class LoggingCollector implements MetricsCollector {

    @Override
    public String type() {
        return "logging";
    }

    @Override
    public void collect(ThreadPoolStats stats) {
        if (stats == null) {
            return;
        }
        log.info(
                "DtpMetrics | tpName={} | core={} | max={} | active={} | poolSize={} | queue={}/{} | "
                        + "load={}%, queueUsage={}% | reject={} | runTimeout={} | queueTimeout={} | completed={}",
                stats.getThreadPoolName(),
                stats.getCorePoolSize(),
                stats.getMaximumPoolSize(),
                stats.getActiveCount(),
                stats.getPoolSize(),
                stats.getQueueSize(),
                stats.getQueueCapacity(),
                stats.getCurrentLoad(),
                stats.getQueueCapacityUsage(),
                stats.getTotalRejectCount(),
                stats.getRunTimeoutCount(),
                stats.getQueueTimeoutCount(),
                stats.getCompletedTaskCount());
    }
}
