package io.adana.infinite.dtp.monitor;

import lombok.Builder;
import lombok.Data;

/**
 * 线程池运行指标快照，由 {@link DtpMonitor} 周期性采集，
 * 供 {@link AlarmManager} 检查阈值，后续指标采集器读取对接 Grafana。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
@Builder
public class ThreadPoolStats {

    /** 线程池名称 */
    private String threadPoolName;

    /** 线程池别名 */
    private String threadPoolAliasName;

    /** 核心线程数 */
    private int corePoolSize;

    /** 最大线程数 */
    private int maximumPoolSize;

    /** 当前线程数 */
    private int poolSize;

    /** 历史峰值线程数 */
    private int largestPoolSize;

    /** 活跃线程数 */
    private int activeCount;

    /** 队列当前大小 */
    private int queueSize;

    /** 队列容量 */
    private int queueCapacity;

    /** 队列剩余容量 */
    private int queueRemainingCapacity;

    /** 已完成任务数 */
    private long completedTaskCount;

    /** 任务总数 */
    private long taskCount;

    /** 当前周期拒绝次数 */
    private long rejectCount;

    /** 累计拒绝次数 */
    private long totalRejectCount;

    /** 当前周期执行超时次数 */
    private long runTimeoutCount;

    /** 当前周期排队超时次数 */
    private long queueTimeoutCount;

    /** 活跃度（activeCount / maximumPoolSize * 100） */
    private int currentLoad;

    /** 队列使用率（queueSize / queueCapacity * 100） */
    private int queueCapacityUsage;
}
