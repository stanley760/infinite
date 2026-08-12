package io.adana.infinite.dtp.aware;

import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.stat.DtpStat;
import io.adana.infinite.dtp.stat.StatRunnable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 感知管理器，在任务生命周期钩子中累计拒绝/超时统计，供监控告警读取。
 * <p>
 * 统计数据按线程池名称维度存储在 {@link DtpStat} 中，每个检测周期由
 * {@link io.adana.infinite.dtp.monitor.AlarmManager} 读取并重置窗口。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public final class AwareManager {

    /** 线程池名称 -> 统计计数器 */
    private static final Map<String, DtpStat> STAT_REGISTRY = new ConcurrentHashMap<>();

    private AwareManager() {
    }

    /**
     * 获取指定线程池的统计计数器，不存在则创建。
     *
     * @param executorName 线程池名称
     * @return 统计计数器
     */
    public static DtpStat getStat(String executorName) {
        return STAT_REGISTRY.computeIfAbsent(executorName, k -> new DtpStat());
    }

    /**
     * 任务提交前感知：包装为 {@link StatRunnable} 以携带提交时间戳。
     *
     * @param executor 线程池
     * @param command  原始任务
     * @return 包装后的任务
     */
    public static Runnable execute(DtpExecutor executor, Runnable command) {
        if (command instanceof StatRunnable) {
            return command;
        }
        return new StatRunnable(command);
    }

    /**
     * 任务开始执行前感知：检查排队超时，记录执行开始时间。
     *
     * @param executor 线程池
     * @param t        执行线程
     * @param r        任务
     */
    public static void beforeExecute(DtpExecutor executor, Thread t, Runnable r) {
        if (!(r instanceof StatRunnable)) {
            return;
        }
        StatRunnable sr = (StatRunnable) r;
        sr.setStartTime(System.nanoTime());
        long queueTimeout = executor.getQueueTimeout();
        if (queueTimeout > 0) {
            long waited = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sr.getSubmitTime());
            if (waited > queueTimeout) {
                getStat(executor.getThreadPoolName()).incQueueTimeoutCount();
            }
        }
    }

    /**
     * 任务执行完成后感知：检查执行超时。
     *
     * @param executor 线程池
     * @param r        任务
     * @param t        抛出的异常
     */
    public static void afterExecute(DtpExecutor executor, Runnable r, Throwable t) {
        if (!(r instanceof StatRunnable)) {
            return;
        }
        StatRunnable sr = (StatRunnable) r;
        long runTimeout = executor.getRunTimeout();
        if (runTimeout > 0 && sr.getStartTime() > 0) {
            long runTime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - sr.getStartTime());
            if (runTime > runTimeout) {
                getStat(executor.getThreadPoolName()).incRunTimeoutCount();
                if (executor.isTryInterrupt()) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    /**
     * 拒绝前感知：累计拒绝次数。
     *
     * @param r        任务
     * @param executor 线程池
     */
    public static void beforeReject(Runnable r, DtpExecutor executor) {
        getStat(executor.getThreadPoolName()).incRejectCount();
    }

    public static void register(Object wrapper) {
        // 占位：后续可扩展感知器注册
    }

    public static void shutdown(DtpExecutor executor) {
        // 占位：关闭感知
    }

    public static void shutdownNow(DtpExecutor executor, List<Runnable> tasks) {
        // 占位：立即关闭感知
    }

    public static void terminated(DtpExecutor executor) {
        // 占位：终止感知
    }
}
