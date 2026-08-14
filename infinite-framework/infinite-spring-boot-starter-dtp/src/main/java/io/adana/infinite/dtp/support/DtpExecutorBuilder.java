package io.adana.infinite.dtp.support;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.domain.QueueTypeEnum;
import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.executor.NamedThreadFactory;
import io.adana.infinite.dtp.executor.OrderedDtpExecutor;
import io.adana.infinite.dtp.executor.ScheduledDtpExecutor;
import io.adana.infinite.dtp.executor.eager.EagerDtpExecutor;
import io.adana.infinite.dtp.executor.priority.PriorityDtpExecutor;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;

/**
 * 动态线程池构建器，根据 {@link DtpExecutorProps} 创建 {@link DtpExecutor} 实例。
 *
 * <p>消费 {@code executorType} / {@code queueType} / {@code rejectedHandlerType} 等配置项，
 * 按类型实例化执行器、构建队列、应用 DtpExecutor 独有参数并完成初始化。 由 {@link
 * io.adana.infinite.dtp.config.DtpAutoConfiguration} 在 autoCreate=true 时调用。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-13
 */
@Slf4j
public final class DtpExecutorBuilder {

    private DtpExecutorBuilder() {}

    /**
     * 根据配置构建并初始化一个 DtpExecutor。
     *
     * @param props 线程池配置
     * @return 已初始化的 DtpExecutor（尚未注册到 DtpRegistry）
     */
    public static DtpExecutor build(DtpExecutorProps props) {
        if (props == null || props.coreParamIsInValid()) {
            throw new IllegalArgumentException("Invalid DtpExecutorProps: " + props);
        }

        BlockingQueue<Runnable> workQueue = buildQueue(props);
        ThreadFactory threadFactory = new NamedThreadFactory(props.getThreadNamePrefix());
        RejectedExecutionHandler handler =
                RejectHandlerGetter.buildRejectedHandler(props.getRejectedHandlerType());

        DtpExecutor executor = createExecutor(props, workQueue, threadFactory, handler);
        applyProps(executor, props);
        executor.initialize();
        return executor;
    }

    /**
     * 按 executorType 实例化执行器。
     *
     * <p>PriorityDtpExecutor 必须使用 PriorityBlockingQueue，其余类型由 {@link #buildQueue} 按 queueType 构建。
     */
    private static DtpExecutor createExecutor(
            DtpExecutorProps props,
            BlockingQueue<Runnable> workQueue,
            ThreadFactory threadFactory,
            RejectedExecutionHandler handler) {
        int core = props.getCorePoolSize();
        int max = props.getMaximumPoolSize();
        long keepAlive = props.getKeepAliveTime();
        TimeUnit unit = props.getUnit();
        String type = props.getExecutorType();
        if (type == null) {
            type = "common";
        }
        return switch (type) {
            case "eager" ->
                    new EagerDtpExecutor(
                            core, max, keepAlive, unit, workQueue, threadFactory, handler);
            case "scheduled" ->
                    new ScheduledDtpExecutor(
                            core, max, keepAlive, unit, workQueue, threadFactory, handler);
            case "ordered" ->
                    new OrderedDtpExecutor(
                            core, max, keepAlive, unit, workQueue, threadFactory, handler);
            case "priority" ->
                    new PriorityDtpExecutor(
                            core,
                            max,
                            keepAlive,
                            unit,
                            (PriorityBlockingQueue<Runnable>) workQueue,
                            threadFactory,
                            handler);
            default ->
                    new DtpExecutor(core, max, keepAlive, unit, workQueue, threadFactory, handler);
        };
    }

    /**
     * 构建工作队列。
     *
     * <p>priority 类型固定使用 PriorityBlockingQueue（无法动态调容量）； 其余类型由 {@link QueueTypeEnum#buildLbq} 按
     * queueType 反射构建， queueType 默认 VariableLinkedBlockingQueue（可变容量，支持动态刷新）。
     */
    private static BlockingQueue<Runnable> buildQueue(DtpExecutorProps props) {
        if ("priority".equals(props.getExecutorType())) {
            return new PriorityBlockingQueue<>(props.getQueueCapacity());
        }
        return QueueTypeEnum.buildLbq(
                props.getQueueType(),
                props.getQueueCapacity(),
                props.isFair(),
                props.getMaxFreeMemory());
    }

    /**
     * 应用 DtpExecutor 独有参数。
     *
     * <p>注意：rejectHandlerType / rejectEnhanced 必须在 {@link DtpExecutor#initialize()} 之前设置， 因为
     * initialize 会调用 setRejectHandler(buildRejectedHandler(getRejectHandlerType()))， 而
     * setRejectHandler 依赖 isRejectEnhanced() 决定是否包装为 RejectHandlerProxy。
     */
    private static void applyProps(DtpExecutor executor, DtpExecutorProps props) {
        executor.setThreadPoolName(props.getThreadPoolName());
        executor.setThreadPoolAliasName(props.getThreadPoolAliasName());
        executor.setRejectHandlerType(props.getRejectedHandlerType());
        executor.setRejectEnhanced(props.isRejectEnhanced());
        executor.setAllowCoreThreadTimeOut(props.isAllowCoreThreadTimeOut());
        executor.setPreStartAllCoreThreads(props.isPreStartAllCoreThreads());
        executor.setRunTimeout(props.getRunTimeout());
        executor.setQueueTimeout(props.getQueueTimeout());
        executor.setTryInterrupt(props.isTryInterrupt());
        executor.setWaitForTasksToCompleteOnShutdown(props.isWaitForTasksToCompleteOnShutdown());
        executor.setAwaitTerminationSeconds(props.getAwaitTerminationSeconds());
        executor.setNotifyEnabled(props.isNotifyEnabled());
        executor.setNotifyItems(props.getNotifyItems());
        executor.setPlatformIds(props.getPlatformIds());
    }
}
