package io.adana.infinite.dtp.monitor;

import io.adana.infinite.dtp.config.DtpProperties;
import io.adana.infinite.dtp.metrics.MetricsCollector;
import io.adana.infinite.dtp.registry.DtpRegistry;
import io.adana.infinite.dtp.stat.DtpStat;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import java.util.Collection;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import lombok.extern.slf4j.Slf4j;

/**
 * 线程池监控器，定时采集所有注册线程池的指标快照，触发告警检查并推送指标到采集后端。
 *
 * <p>由 {@link io.adana.infinite.dtp.config.DtpAutoConfiguration} 装配， 容器启动后开始调度，周期为 {@code
 * infinite.dtp.monitor-interval}（默认 5 秒）。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class DtpMonitor {

    private final DtpProperties dtpProperties;

    private final AlarmManager alarmManager;

    /** 指标采集器（组合模式，可能为空表示不采集指标） */
    private final MetricsCollector metricsCollector;

    private ScheduledExecutorService scheduler;

    /** 采集次数计数 */
    private final AtomicLong collectCount = new AtomicLong(0);

    public DtpMonitor(
            DtpProperties dtpProperties,
            AlarmManager alarmManager,
            MetricsCollector metricsCollector) {
        this.dtpProperties = dtpProperties;
        this.alarmManager = alarmManager;
        this.metricsCollector = metricsCollector;
    }

    /** 启动监控调度。 */
    public void start() {
        if (!dtpProperties.isEnabledCollect()) {
            log.info("DtpMonitor collect disabled, skip start");
            return;
        }
        int interval =
                dtpProperties.getMonitorInterval() <= 0 ? 5 : dtpProperties.getMonitorInterval();
        scheduler = Executors.newSingleThreadScheduledExecutor(new MonitorThreadFactory());
        scheduler.scheduleWithFixedDelay(this::run, interval, interval, TimeUnit.SECONDS);
        log.info("DtpMonitor started, monitor interval: {}s", interval);
    }

    /** 停止监控调度。 */
    public void stop() {
        if (scheduler != null) {
            scheduler.shutdownNow();
            log.info("DtpMonitor stopped");
        }
    }

    /** 执行一轮采集与告警检查。 */
    private void run() {
        try {
            Collection<ExecutorWrapper> wrappers = DtpRegistry.getAllExecutors().values();
            for (ExecutorWrapper wrapper : wrappers) {
                ThreadPoolStats stats = collect(wrapper);
                if (stats != null) {
                    alarmManager.checkAlarm(wrapper, stats);
                    if (metricsCollector != null) {
                        metricsCollector.collect(stats);
                    }
                }
                alarmManager.resetWindow(wrapper);
            }
            collectCount.incrementAndGet();
        } catch (Exception e) {
            log.error("DtpMonitor run error", e);
        }
    }

    /**
     * 采集单个线程池的指标快照。
     *
     * @param wrapper 线程池包装器
     * @return 指标快照
     */
    public ThreadPoolStats collect(ExecutorWrapper wrapper) {
        java.util.concurrent.ThreadPoolExecutor executor = wrapper.getExecutor();
        DtpStat stat = wrapper.getDtpStat();
        int activeCount = executor.getActiveCount();
        int maximumPoolSize = executor.getMaximumPoolSize();
        int queueSize = executor.getQueue().size();
        int queueCapacity =
                wrapper.isDtpExecutor()
                        ? ((io.adana.infinite.dtp.executor.DtpExecutor) executor).getQueueCapacity()
                        : (queueSize + executor.getQueue().remainingCapacity());
        int queueRemainingCapacity = executor.getQueue().remainingCapacity();
        int currentLoad = maximumPoolSize == 0 ? 0 : (int) (activeCount * 100.0 / maximumPoolSize);
        int queueUsage = queueCapacity <= 0 ? 0 : (int) (queueSize * 100.0 / queueCapacity);
        return ThreadPoolStats.builder()
                .threadPoolName(wrapper.getThreadPoolName())
                .threadPoolAliasName(wrapper.getThreadPoolAliasName())
                .corePoolSize(executor.getCorePoolSize())
                .maximumPoolSize(maximumPoolSize)
                .poolSize(executor.getPoolSize())
                .largestPoolSize(executor.getLargestPoolSize())
                .activeCount(activeCount)
                .queueSize(queueSize)
                .queueCapacity(queueCapacity)
                .queueRemainingCapacity(queueRemainingCapacity)
                .completedTaskCount(executor.getCompletedTaskCount())
                .taskCount(executor.getTaskCount())
                .rejectCount(stat.getRejectCount())
                .totalRejectCount(stat.getTotalRejectCount())
                .runTimeoutCount(stat.getRunTimeoutCount())
                .queueTimeoutCount(stat.getQueueTimeoutCount())
                .currentLoad(currentLoad)
                .queueCapacityUsage(queueUsage)
                .build();
    }

    /** 监控线程工厂。 */
    private static class MonitorThreadFactory implements ThreadFactory {
        private final AtomicInteger counter = new AtomicInteger(0);

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "dtp-monitor-" + counter.getAndIncrement());
            t.setDaemon(true);
            return t;
        }
    }
}
