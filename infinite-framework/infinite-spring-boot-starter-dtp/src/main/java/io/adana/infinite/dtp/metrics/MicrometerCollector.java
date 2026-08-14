package io.adana.infinite.dtp.metrics;

import io.adana.infinite.dtp.monitor.ThreadPoolStats;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import lombok.extern.slf4j.Slf4j;

/**
 * Micrometer 指标采集器。
 *
 * <p>将线程池指标注册到 {@link MeterRegistry}，标签为 {@code thread_pool_name}， 暴露到 {@code /actuator/prometheus}
 * 供 Grafana 拉取。
 *
 * <p>Gauge 类指标（活跃线程数、队列大小等）通过 AtomicLong 持有引用动态更新； Counter 类指标（拒绝次数、超时次数）使用累计值函数式 Gauge 暴露。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class MicrometerCollector implements MetricsCollector {

    private static final String METRIC_PREFIX = "dtp.";

    /** 持有 Gauge 引用的动态值，key = tpName + metric */
    private final ConcurrentMap<String, AtomicLong> gaugeValues = new ConcurrentHashMap<>();

    private final MeterRegistry meterRegistry;

    public MicrometerCollector(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    @Override
    public String type() {
        return "micrometer";
    }

    @Override
    public void collect(ThreadPoolStats stats) {
        if (meterRegistry == null || stats == null) {
            return;
        }
        String tpName = stats.getThreadPoolName();
        Tags tags = Tags.of("thread_pool_name", tpName);

        // Gauge 类指标：更新 AtomicLong 值，已注册的 Gauge 会自动读取最新值
        gauge(tpName, "active_count", stats.getActiveCount(), tags);
        gauge(tpName, "pool_size", stats.getPoolSize(), tags);
        gauge(tpName, "largest_pool_size", stats.getLargestPoolSize(), tags);
        gauge(tpName, "core_pool_size", stats.getCorePoolSize(), tags);
        gauge(tpName, "maximum_pool_size", stats.getMaximumPoolSize(), tags);
        gauge(tpName, "queue_size", stats.getQueueSize(), tags);
        gauge(tpName, "queue_capacity", stats.getQueueCapacity(), tags);
        gauge(tpName, "queue_remaining_capacity", stats.getQueueRemainingCapacity(), tags);
        gauge(tpName, "current_load", stats.getCurrentLoad(), tags);
        gauge(tpName, "queue_capacity_usage", stats.getQueueCapacityUsage(), tags);
        gauge(tpName, "completed_task_count", stats.getCompletedTaskCount(), tags);
        gauge(tpName, "task_count", stats.getTaskCount(), tags);
        gauge(tpName, "reject_count", stats.getTotalRejectCount(), tags);
        gauge(tpName, "run_timeout_count", stats.getRunTimeoutCount(), tags);
        gauge(tpName, "queue_timeout_count", stats.getQueueTimeoutCount(), tags);
    }

    /**
     * 注册或更新 Gauge 指标。
     *
     * <p>每个 tpName+metric 对应一个 AtomicLong，首次注册 Gauge 后通过更新 AtomicLong 即可动态反映最新值， 避免 Gauge 重复注册异常。
     *
     * @param tpName 线程池名称
     * @param metric 指标名
     * @param value 当前值
     * @param tags 标签
     */
    private void gauge(String tpName, String metric, long value, Iterable<Tag> tags) {
        String key = tpName + ":" + metric;
        AtomicLong holder =
                gaugeValues.computeIfAbsent(
                        key,
                        k -> {
                            AtomicLong v = new AtomicLong(value);
                            meterRegistry.gauge(METRIC_PREFIX + metric, tags, v);
                            return v;
                        });
        holder.set(value);
    }
}
