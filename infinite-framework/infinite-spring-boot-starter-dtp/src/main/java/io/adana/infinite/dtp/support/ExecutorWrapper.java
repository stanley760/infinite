package io.adana.infinite.dtp.support;

import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.notifier.NotifyItem;
import io.adana.infinite.dtp.stat.DtpStat;
import lombok.Data;

import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 线程池包装器，统一封装 DtpExecutor 与普通 ThreadPoolExecutor 的元数据，
 * 供 DtpRegistry 持有、刷新器更新参数、监控器读取指标。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
public class ExecutorWrapper {

    /**
     * 线程池名称（注册表 key）。
     */
    private String threadPoolName;

    /**
     * 线程池别名（报警展示用）。
     */
    private String threadPoolAliasName;

    /**
     * 被纳管的线程池实例。DtpExecutor 与普通 ThreadPoolExecutor 都可放入。
     */
    private ThreadPoolExecutor executor;

    /**
     * 报警项列表。
     */
    private List<NotifyItem> notifyItems;

    /**
     * 关联的报警平台 id 列表。
     */
    private List<String> platformIds;

    /**
     * 是否启用通知。
     */
    private boolean notifyEnabled = true;

    /**
     * 是否开启拒绝策略增强。
     */
    private boolean rejectEnhanced = true;

    /**
     * 关闭时是否等待任务完成。
     */
    private boolean waitForTasksToCompleteOnShutdown = false;

    /**
     * 关闭等待时长（秒）。
     */
    private int awaitTerminationSeconds = 0;

    /**
     * 运行统计计数器。
     * <p>
     * DtpExecutor 共用其内置的 {@link DtpStat}（由 StatTaskWrapper / RejectHandlerProxy 累加）；
     * 三方普通 ThreadPoolExecutor 则持有独立实例，供监控告警读取（默认为零）。
     * 替代原 AwareManager 的静态 STAT_REGISTRY。
     * </p>
     */
    private DtpStat dtpStat;

    /**
     * 是否为首次注册（用于是否需要触发参数变更通知）。
     */
    private boolean firstRegister = true;

    public ExecutorWrapper(DtpExecutor executor) {
        this.executor = executor;
        this.threadPoolName = executor.getThreadPoolName();
        this.threadPoolAliasName = executor.getThreadPoolAliasName();
        this.notifyItems = executor.getNotifyItems();
        this.notifyEnabled = executor.isNotifyEnabled();
        this.platformIds = executor.getPlatformIds();
        this.rejectEnhanced = executor.isRejectEnhanced();
        this.waitForTasksToCompleteOnShutdown = executor.isWaitForTasksToCompleteOnShutdown();
        this.awaitTerminationSeconds = executor.getAwaitTerminationSeconds();
        this.dtpStat = executor.getDtpStat();
    }

    public ExecutorWrapper(String threadPoolName, ThreadPoolExecutor executor) {
        this.threadPoolName = threadPoolName;
        this.executor = executor;
        this.dtpStat = executor instanceof DtpExecutor
                ? ((DtpExecutor) executor).getDtpStat()
                : new DtpStat();
    }

    /**
     * 是否为 DtpExecutor（决定能否刷新全部动态参数）。
     *
     * @return true 表示底层是 DtpExecutor
     */
    public boolean isDtpExecutor() {
        return this.executor instanceof DtpExecutor;
    }
}
