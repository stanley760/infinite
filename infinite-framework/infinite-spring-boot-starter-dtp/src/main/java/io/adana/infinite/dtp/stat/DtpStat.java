package io.adana.infinite.dtp.stat;

import java.util.concurrent.atomic.LongAdder;

/**
 * 单个线程池的运行统计计数器。
 * <p>
 * 由 {@link StatTaskWrapper}（排队/执行超时）与 {@link io.adana.infinite.dtp.support.RejectHandlerProxy}
 * （拒绝次数）在任务生命周期内累加，持有于 {@link io.adana.infinite.dtp.executor.DtpExecutor}，
 * 经 {@link io.adana.infinite.dtp.support.ExecutorWrapper#getDtpStat()} 暴露，
 * 供 {@link io.adana.infinite.dtp.monitor.AlarmManager} 周期性读取并重置。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class DtpStat {

    /** 当前周期内拒绝次数 */
    private final LongAdder rejectCount = new LongAdder();

    /** 当前周期内执行超时次数 */
    private final LongAdder runTimeoutCount = new LongAdder();

    /** 当前周期内排队超时次数 */
    private final LongAdder queueTimeoutCount = new LongAdder();

    /** 累计拒绝次数（不重置，用于指标采集） */
    private final LongAdder totalRejectCount = new LongAdder();

    public void incRejectCount() {
        rejectCount.increment();
        totalRejectCount.increment();
    }

    public void incRunTimeoutCount() {
        runTimeoutCount.increment();
    }

    public void incQueueTimeoutCount() {
        queueTimeoutCount.increment();
    }

    public long getRejectCount() {
        return rejectCount.sum();
    }

    public long getRunTimeoutCount() {
        return runTimeoutCount.sum();
    }

    public long getQueueTimeoutCount() {
        return queueTimeoutCount.sum();
    }

    public long getTotalRejectCount() {
        return totalRejectCount.sum();
    }

    /**
     * 周期性重置窗口计数器（累计计数不重置），由 AlarmManager 在每轮检查后调用。
     */
    public void resetWindow() {
        rejectCount.reset();
        runTimeoutCount.reset();
        queueTimeoutCount.reset();
    }
}
