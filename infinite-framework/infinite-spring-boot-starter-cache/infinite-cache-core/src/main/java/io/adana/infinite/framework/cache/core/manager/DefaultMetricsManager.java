package io.adana.infinite.framework.cache.core.manager;

import io.adana.infinite.framework.cache.core.executor.CacheExecutor;
import io.adana.infinite.framework.cache.core.metric.StatInfo;
import io.adana.infinite.framework.cache.core.monitor.DefaultCacheMonitor;
import io.adana.infinite.framework.cache.core.support.stat.CacheStat;
import io.adana.infinite.framework.cache.core.support.stat.StatInfoLogger;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2025/06/15 23:59
 */
@Slf4j
public class DefaultMetricsManager<K, V> {

    private enum State {
        CREATED,
        STARTED,
        STOPPED
    }

    protected final CopyOnWriteArrayList<DefaultCacheMonitor<K, V>> monitorList =
            new CopyOnWriteArrayList<>();

    private volatile ScheduledFuture<?> future;
    private volatile State state = State.CREATED;

    private final int resetTime;
    private final TimeUnit resetTimeUnit;
    private final Consumer<StatInfo> metricsCallback;
    private final ReentrantLock stateLock = new ReentrantLock();

    // 用于优雅关闭
    private final AtomicBoolean shutdownRequested = new AtomicBoolean(false);

    public DefaultMetricsManager(
            int resetTime, TimeUnit resetTimeUnit, Consumer<StatInfo> metricsCallback) {
        if (resetTime <= 0) {
            throw new IllegalArgumentException("resetTime must be positive");
        }
        if (resetTimeUnit == null) {
            throw new IllegalArgumentException("resetTimeUnit cannot be null");
        }
        if (metricsCallback == null) {
            throw new IllegalArgumentException("metricsCallback cannot be null");
        }

        this.resetTime = resetTime;
        this.resetTimeUnit = resetTimeUnit;
        this.metricsCallback = metricsCallback;
    }

    public DefaultMetricsManager(int resetTime, TimeUnit resetTimeUnit) {
        this(resetTime, resetTimeUnit, false);
    }

    public DefaultMetricsManager(int resetTime, TimeUnit resetTimeUnit, boolean verboseLog) {
        this(resetTime, resetTimeUnit, new StatInfoLogger(verboseLog));
    }

    // 提取为独立的类，提高可读性和可测试性
    private class MetricsCollectionTask implements Runnable {
        private volatile long lastCollectionTime = System.currentTimeMillis();

        @Override
        public void run() {
            if (shutdownRequested.get()) {
                return;
            }

            try {
                collectAndReportMetrics();
            } catch (Exception e) {
                log.error("Error collecting metrics", e);
                // 可以考虑添加重试机制或者错误计数
            }
        }

        private void collectAndReportMetrics() {
            List<CacheStat> stats =
                    monitorList.stream().map(this::collectMonitorStat).collect(Collectors.toList());

            long currentTime = System.currentTimeMillis();
            StatInfo statInfo = createStatInfo(lastCollectionTime, currentTime, stats);
            lastCollectionTime = currentTime;

            metricsCallback.accept(statInfo);
        }

        private CacheStat collectMonitorStat(DefaultCacheMonitor<K, V> monitor) {
            CacheStat stat = monitor.getCacheStat();
            monitor.resetStat();
            return stat;
        }

        private StatInfo createStatInfo(long startTime, long endTime, List<CacheStat> stats) {
            StatInfo statInfo = new StatInfo();
            statInfo.setStartTime(startTime);
            statInfo.setEndTime(endTime);
            statInfo.setStats(stats);
            return statInfo;
        }
    }

    public void start() {
        stateLock.lock();
        try {
            if (state == State.STARTED) {
                log.warn("MetricsManager is already started");
                return;
            }
            if (state == State.STOPPED) {
                throw new IllegalStateException("Cannot restart a stopped MetricsManager");
            }

            shutdownRequested.set(false);
            long delay = calculateFirstDelay();

            future =
                    CacheExecutor.defaultExecutor()
                            .scheduleAtFixedRate(
                                    new MetricsCollectionTask(),
                                    delay,
                                    resetTimeUnit.toMillis(resetTime),
                                    TimeUnit.MILLISECONDS);

            state = State.STARTED;
            log.info(
                    "Cache metrics collection started with period: {} {}",
                    resetTime,
                    resetTimeUnit);

        } catch (Exception e) {
            log.error("Failed to start MetricsManager", e);
            throw new RuntimeException("Failed to start MetricsManager", e);
        } finally {
            stateLock.unlock();
        }
    }

    public void stop() {
        stateLock.lock();
        try {
            if (state != State.STARTED) {
                log.warn("MetricsManager is not started, current state: {}", state);
                return;
            }

            shutdownRequested.set(true);

            if (future != null) {
                boolean cancelled = future.cancel(false);
                if (cancelled) {
                    log.info("Cache metrics collection stopped");
                } else {
                    log.warn("Failed to cancel metrics collection task");
                }
                future = null;
            }

            state = State.STOPPED;

        } catch (Exception e) {
            log.error("Error stopping MetricsManager", e);
        } finally {
            stateLock.unlock();
        }
    }

    @SafeVarargs
    public final void add(DefaultCacheMonitor<K, V>... monitors) {
        if (monitors == null || monitors.length == 0) {
            return;
        }

        // 过滤null值
        List<DefaultCacheMonitor<K, V>> validMonitors =
                Arrays.stream(monitors).filter(Objects::nonNull).toList();

        if (!validMonitors.isEmpty()) {
            monitorList.addAll(validMonitors);
            log.debug(
                    "Added {} monitors, total monitors: {}",
                    validMonitors.size(),
                    monitorList.size());
        }
    }

    public void remove(DefaultCacheMonitor<K, V> monitor) {
        if (monitor != null && monitorList.remove(monitor)) {
            log.debug("Removed monitor, remaining monitors: {}", monitorList.size());
        }
    }

    public void clear() {
        int removedCount = monitorList.size();
        monitorList.clear();
        log.debug("Cleared {} monitors", removedCount);
    }

    public boolean isStarted() {
        return state == State.STARTED;
    }

    public boolean isStopped() {
        return state == State.STOPPED;
    }

    public int getMonitorCount() {
        return monitorList.size();
    }

    private long calculateFirstDelay() {
        return firstDelay(resetTime, resetTimeUnit);
    }

    // 保持原有的静态方法，但改进可读性
    protected static long firstDelay(int resetTime, TimeUnit resetTimeUnit) {
        LocalDateTime firstResetTime =
                computeFirstResetTime(LocalDateTime.now(), resetTime, resetTimeUnit);
        long currentTimeMillis = System.currentTimeMillis();
        long firstResetTimeMillis =
                firstResetTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        return Math.max(0, firstResetTimeMillis - currentTimeMillis);
    }

    protected static LocalDateTime computeFirstResetTime(
            LocalDateTime baseTime, int time, TimeUnit unit) {
        validateTimeUnit(unit);

        LocalDateTime alignedTime = baseTime;

        alignedTime =
                switch (unit) {
                    case DAYS -> alignToNextDay(alignedTime);
                    case HOURS -> alignToNextHour(alignedTime, time);
                    case MINUTES -> alignToNextMinute(alignedTime, time);
                    case SECONDS -> alignToNextSecond(alignedTime, time);
                    default -> alignedTime;
                };

        return alignedTime;
    }

    private static void validateTimeUnit(TimeUnit unit) {
        if (unit != TimeUnit.SECONDS
                && unit != TimeUnit.MINUTES
                && unit != TimeUnit.HOURS
                && unit != TimeUnit.DAYS) {
            throw new IllegalArgumentException("Unsupported time unit: " + unit);
        }
    }

    private static LocalDateTime alignToNextDay(LocalDateTime time) {
        return time.plusDays(1).withHour(0).withMinute(0).withSecond(0).withNano(0);
    }

    private static LocalDateTime alignToNextHour(LocalDateTime time, int hourInterval) {
        LocalDateTime aligned;
        if (24 % hourInterval == 0) {
            aligned = time.plusHours(hourInterval - time.getHour() % hourInterval);
        } else {
            aligned = time.plusHours(1);
        }
        return aligned.withMinute(0).withSecond(0).withNano(0);
    }

    private static LocalDateTime alignToNextMinute(LocalDateTime time, int minuteInterval) {
        LocalDateTime aligned;
        if (60 % minuteInterval == 0) {
            aligned = time.plusMinutes(minuteInterval - time.getMinute() % minuteInterval);
        } else {
            aligned = time.plusMinutes(1);
        }
        return aligned.withSecond(0).withNano(0);
    }

    private static LocalDateTime alignToNextSecond(LocalDateTime time, int secondInterval) {
        LocalDateTime aligned;
        if (60 % secondInterval == 0) {
            aligned = time.plusSeconds(secondInterval - time.getSecond() % secondInterval);
        } else {
            aligned = time.plusSeconds(1);
        }
        return aligned.withNano(0);
    }
}
