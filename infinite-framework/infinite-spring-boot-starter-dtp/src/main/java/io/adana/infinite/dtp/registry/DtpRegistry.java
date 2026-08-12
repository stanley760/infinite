package io.adana.infinite.dtp.registry;

import io.adana.infinite.dtp.config.DtpExecutorProps;
import io.adana.infinite.dtp.config.DtpProperties;
import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.queque.MemorySafeLinkedBlockingQueue;
import io.adana.infinite.dtp.queque.ResizableLinkedBlockingQueue;
import io.adana.infinite.dtp.support.ExecutorWrapper;
import io.adana.infinite.dtp.support.RejectHandlerGetter;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 动态线程池注册中心。
 * <p>
 * 持有所有被纳管的线程池（自建 DtpExecutor + 用户 @Bean ThreadPoolExecutor + 三方中间件线程池），
 * 提供注册、查询、参数刷新能力。刷新逻辑是「动态修改实时生效」的核心。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
@Slf4j
public class DtpRegistry {

    /**
     * 线程池注册表：threadPoolName -> ExecutorWrapper
     */
    private static final Map<String, ExecutorWrapper> EXECUTOR_REGISTRY = new ConcurrentHashMap<>();

    private static DtpProperties dtpProperties;

    public DtpRegistry(DtpProperties dtpProperties) {
        DtpRegistry.dtpProperties = dtpProperties;
    }

    /**
     * 获取所有线程池名称。
     *
     * @return 不可变名称集合
     */
    public static Set<String> getAllExecutorNames() {
        return Collections.unmodifiableSet(EXECUTOR_REGISTRY.keySet());
    }

    /**
     * 获取所有线程池包装器。
     *
     * @return 注册表 Map
     */
    public static Map<String, ExecutorWrapper> getAllExecutors() {
        return EXECUTOR_REGISTRY;
    }

    /**
     * 注册线程池。
     *
     * @param wrapper 线程池包装器
     * @param source  注册来源（用于日志）
     */
    public static void registerExecutor(ExecutorWrapper wrapper, String source) {
        log.info("DtpRegistry register executor: [{}], source: {}", wrapper.getThreadPoolName(), source);
        EXECUTOR_REGISTRY.putIfAbsent(wrapper.getThreadPoolName(), wrapper);
    }

    /**
     * 按名称获取包装器，不存在则抛异常。
     *
     * @param name 线程池名称
     * @return 包装器
     */
    public static ExecutorWrapper getExecutorWrapper(String name) {
        ExecutorWrapper wrapper = EXECUTOR_REGISTRY.get(name);
        if (wrapper == null) {
            throw new IllegalArgumentException("Cannot find specified executor, name: " + name);
        }
        return wrapper;
    }

    /**
     * 按名称获取 DtpExecutor。
     *
     * @param name 线程池名称
     * @return DtpExecutor
     */
    public static DtpExecutor getDtpExecutor(String name) {
        ExecutorWrapper wrapper = getExecutorWrapper(name);
        if (!wrapper.isDtpExecutor()) {
            throw new IllegalArgumentException("The specified executor is not a DtpExecutor, name: " + name);
        }
        return (DtpExecutor) wrapper.getExecutor();
    }

    /**
     * 按名称获取底层 ThreadPoolExecutor。
     *
     * @param name 线程池名称
     * @return ThreadPoolExecutor
     */
    public static ThreadPoolExecutor getExecutor(String name) {
        return getExecutorWrapper(name).getExecutor();
    }

    /**
     * 刷新所有线程池（配置中心变更时调用）。
     *
     * @param properties 最新配置
     */
    public static void refresh(DtpProperties properties) {
        if (properties == null || properties.getExecutors() == null
                || properties.getExecutors().isEmpty()) {
            return;
        }
        properties.getExecutors().forEach(DtpRegistry::refresh);
    }

    /**
     * 刷新单个线程池。
     *
     * @param props 线程池配置
     */
    public static void refresh(DtpExecutorProps props) {
        if (props == null || props.getThreadPoolName() == null
                || props.getThreadPoolName().isEmpty()) {
            return;
        }
        ExecutorWrapper wrapper = EXECUTOR_REGISTRY.get(props.getThreadPoolName());
        if (wrapper == null) {
            log.warn("DtpRegistry refresh, executor not found: {}", props.getThreadPoolName());
            return;
        }
        refresh(wrapper, props);
    }

    /**
     * 执行刷新：比对新旧参数，调用 ThreadPoolExecutor 原生 setter 实时生效。
     */
    private static void refresh(ExecutorWrapper wrapper, DtpExecutorProps props) {
        if (props.coreParamIsInValid()) {
            log.error("DtpRegistry refresh, invalid parameters: {}", props);
            return;
        }
        ThreadPoolExecutor executor = wrapper.getExecutor();
        doRefreshPoolSize(executor, props);
        if (!Objects.equals(executor.getKeepAliveTime(props.getUnit()), props.getKeepAliveTime())) {
            executor.setKeepAliveTime(props.getKeepAliveTime(), props.getUnit());
        }
        if (!Objects.equals(executor.allowsCoreThreadTimeOut(), props.isAllowCoreThreadTimeOut())) {
            executor.allowCoreThreadTimeOut(props.isAllowCoreThreadTimeOut());
        }
        updateQueueProps(executor, props);
        if (wrapper.isDtpExecutor()) {
            doRefreshDtp(wrapper, props);
        }
        log.info("DtpRegistry refresh, tpName: [{}], core: {}, max: {}, queue: {}, keepAlive: {}s, reject: {}",
                props.getThreadPoolName(), props.getCorePoolSize(), props.getMaximumPoolSize(),
                props.getQueueCapacity(), props.getKeepAliveTime(), props.getRejectedHandlerType());
    }

    /**
     * 处理 JDK-7153400：corePoolSize 不能大于 maximumPoolSize，先调小者再调大者，避免抛异常。
     */
    private static void doRefreshPoolSize(ThreadPoolExecutor executor, DtpExecutorProps props) {
        if (props.getMaximumPoolSize() < executor.getMaximumPoolSize()) {
            // 先调小 core，再调小 max
            if (executor.getCorePoolSize() != props.getCorePoolSize()) {
                executor.setCorePoolSize(props.getCorePoolSize());
            }
            if (executor.getMaximumPoolSize() != props.getMaximumPoolSize()) {
                executor.setMaximumPoolSize(props.getMaximumPoolSize());
            }
            return;
        }
        // 先调大 max，再调大 core
        if (executor.getMaximumPoolSize() != props.getMaximumPoolSize()) {
            executor.setMaximumPoolSize(props.getMaximumPoolSize());
        }
        if (executor.getCorePoolSize() != props.getCorePoolSize()) {
            executor.setCorePoolSize(props.getCorePoolSize());
        }
    }

    /**
     * 刷新队列容量：仅可变队列（ResizableLinkedBlockingQueue / MemorySafeLinkedBlockingQueue）支持。
     */
    private static void updateQueueProps(ThreadPoolExecutor executor, DtpExecutorProps props) {
        if (executor.getQueue() instanceof ResizableLinkedBlockingQueue) {
            ResizableLinkedBlockingQueue<Runnable> queue = (ResizableLinkedBlockingQueue<Runnable>) executor.getQueue();
            int capacity = queue.size() + queue.remainingCapacity();
            if (capacity != props.getQueueCapacity()) {
                queue.setCapacity(props.getQueueCapacity());
                if (executor instanceof DtpExecutor) {
                    ((DtpExecutor) executor).onRefreshQueueCapacity(props.getQueueCapacity());
                }
            }
        } else if (executor.getQueue() instanceof MemorySafeLinkedBlockingQueue) {
            MemorySafeLinkedBlockingQueue<Runnable> queue = (MemorySafeLinkedBlockingQueue<Runnable>) executor.getQueue();
            queue.setMaxFreeMemory(props.getMaxFreeMemory() * 1024 * 1024);
        } else {
            log.warn("DtpRegistry refresh, queue capacity cannot be reset, poolName: {}, queueType: {}",
                    props.getThreadPoolName(), executor.getQueue().getClass().getSimpleName());
        }
    }

    /**
     * 刷新 DtpExecutor 独有参数（别名、拒绝策略、超时、通知项等）。
     */
    private static void doRefreshDtp(ExecutorWrapper wrapper, DtpExecutorProps props) {
        DtpExecutor executor = (DtpExecutor) wrapper.getExecutor();
        if (props.getThreadPoolAliasName() != null && !props.getThreadPoolAliasName().isEmpty()) {
            executor.setThreadPoolAliasName(props.getThreadPoolAliasName());
            wrapper.setThreadPoolAliasName(props.getThreadPoolAliasName());
        }
        executor.setPreStartAllCoreThreads(props.isPreStartAllCoreThreads());
        executor.setRejectEnhanced(props.isRejectEnhanced());
        if (!Objects.equals(executor.getRejectHandlerType(), props.getRejectedHandlerType())) {
            executor.setRejectHandler(RejectHandlerGetter.buildRejectedHandler(props.getRejectedHandlerType()));
        }
        executor.setRunTimeout(props.getRunTimeout());
        executor.setQueueTimeout(props.getQueueTimeout());
        executor.setTryInterrupt(props.isTryInterrupt());
        executor.setWaitForTasksToCompleteOnShutdown(props.isWaitForTasksToCompleteOnShutdown());
        executor.setAwaitTerminationSeconds(props.getAwaitTerminationSeconds());
        wrapper.setRejectEnhanced(props.isRejectEnhanced());
        wrapper.setWaitForTasksToCompleteOnShutdown(props.isWaitForTasksToCompleteOnShutdown());
        wrapper.setAwaitTerminationSeconds(props.getAwaitTerminationSeconds());
        if (props.getNotifyItems() != null) {
            executor.setNotifyItems(props.getNotifyItems());
            wrapper.setNotifyItems(props.getNotifyItems());
        }
        if (props.getPlatformIds() != null) {
            executor.setPlatformIds(props.getPlatformIds());
            wrapper.setPlatformIds(props.getPlatformIds());
        }
        executor.setNotifyEnabled(props.isNotifyEnabled());
        wrapper.setNotifyEnabled(props.isNotifyEnabled());
    }
}
