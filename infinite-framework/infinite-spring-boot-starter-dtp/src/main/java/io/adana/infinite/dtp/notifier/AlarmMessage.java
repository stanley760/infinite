package io.adana.infinite.dtp.notifier;

import lombok.Builder;
import lombok.Data;

/**
 * 告警消息，由 {@link io.adana.infinite.dtp.monitor.AlarmManager} 构造，
 * 交由 {@link Notifier} 渲染为各平台格式后推送。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
@Builder
public class AlarmMessage {

    /** 报警类型，见 {@link NotifyItemEnum} */
    private String notifyType;

    /** 线程池名称 */
    private String threadPoolName;

    /** 线程池别名 */
    private String threadPoolAliasName;

    /** 报警描述 */
    private String content;

    /** 核心线程数 */
    private int corePoolSize;

    /** 最大线程数 */
    private int maximumPoolSize;

    /** 当前活跃线程数 */
    private int activeCount;

    /** 队列大小 */
    private int queueSize;

    /** 队列容量 */
    private int queueCapacity;

    /** 队列使用率（百分比） */
    private int queueCapacityUsage;

    /** 活跃度（百分比） */
    private int currentLoad;

    /** 拒绝次数 */
    private long rejectCount;

    /** 执行超时次数 */
    private long runTimeoutCount;

    /** 排队超时次数 */
    private long queueTimeoutCount;

    /** 主机地址 */
    private String host;

    /** 报警时间戳（毫秒） */
    private long alarmTime;
}
