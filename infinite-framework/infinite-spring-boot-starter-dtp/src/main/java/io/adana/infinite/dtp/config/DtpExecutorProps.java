package io.adana.infinite.dtp.config;

import io.adana.infinite.dtp.domain.QueueTypeEnum;
import io.adana.infinite.dtp.executor.ExecutorType;
import io.adana.infinite.dtp.notifier.NotifyItem;
import lombok.Data;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 单个动态线程池的配置项，对应 {@code dtp.executors[*]} 下的一个线程池。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Data
public class DtpExecutorProps {

    /**
     * 线程池名称，唯一标识，注册到 DtpRegistry 的 key。
     */
    private String threadPoolName;

    /**
     * 线程池别名，用于报警展示。
     */
    private String threadPoolAliasName;

    /**
     * 执行器类型：common / eager / ordered / scheduled / priority。
     */
    private String executorType = ExecutorType.COMMON.getName();

    /**
     * 线程名前缀。
     */
    private String threadNamePrefix = "dtp";

    /**
     * 核心线程数。
     */
    private int corePoolSize = 1;

    /**
     * 最大线程数。
     */
    private int maximumPoolSize = Runtime.getRuntime().availableProcessors();

    /**
     * 空闲存活时间。
     */
    private long keepAliveTime = 60;

    /**
     * keepAliveTime 时间单位。
     */
    private TimeUnit unit = TimeUnit.SECONDS;

    /**
     * 队列容量（需配合可变队列才能动态调整）。
     */
    private int queueCapacity = 1024;

    /**
     * 队列类型，见 {@link QueueTypeEnum}。
     */
    private String queueType = QueueTypeEnum.VARIABLE_LINKED_BLOCKING_QUEUE.getName();

    /**
     * 公平锁（仅 SynchronousQueue / LinkedBlockingQueue 的 fair 参数）。
     */
    private boolean fair = false;

    /**
     * MemorySafeLinkedBlockingQueue 的最大空闲内存（MB）。
     */
    private int maxFreeMemory = 16;

    /**
     * 拒绝策略类型（简单名或全限定类名）。
     */
    private String rejectedHandlerType = "AbortPolicy";

    /**
     * 是否开启拒绝策略增强（拒绝计数统计）。
     */
    private boolean rejectEnhanced = true;

    /**
     * 是否允许核心线程超时回收。
     */
    private boolean allowCoreThreadTimeOut = false;

    /**
     * 是否预启动所有核心线程。
     */
    private boolean preStartAllCoreThreads = false;

    /**
     * 任务执行超时阈值（毫秒），0 表示不检测。
     */
    private long runTimeout = 0;

    /**
     * 任务排队超时阈值（毫秒），0 表示不检测。
     */
    private long queueTimeout = 0;

    /**
     * 超时后是否尝试中断线程。
     */
    private boolean tryInterrupt = false;

    /**
     * 关闭时是否等待任务完成。
     */
    private boolean waitForTasksToCompleteOnShutdown = true;

    /**
     * 关闭等待时长（秒）。
     */
    private int awaitTerminationSeconds = 3;

    /**
     * 是否启用通知。
     */
    private boolean notifyEnabled = true;

    /**
     * 关联的报警平台 id 列表。
     */
    private List<String> platformIds;

    /**
     * 报警项列表。
     */
    private List<NotifyItem> notifyItems;

    /**
     * 是否在启动时自动创建该线程池（true 时由 starter 自动注册 Bean）。
     */
    private boolean autoCreate = true;

    /**
     * 校验核心参数是否合法。
     *
     * @return true 表示参数非法
     */
    public boolean coreParamIsInValid() {
        return corePoolSize < 0 || maximumPoolSize <= 0
                || maximumPoolSize < corePoolSize || keepAliveTime < 0;
    }
}
