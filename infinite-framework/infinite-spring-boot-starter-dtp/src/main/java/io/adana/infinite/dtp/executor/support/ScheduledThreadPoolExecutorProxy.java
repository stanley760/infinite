package io.adana.infinite.dtp.executor.support;

import io.adana.infinite.dtp.support.TaskWrapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * ScheduledThreadPoolExecutor 代理类。
 * <p>
 * 继承 {@link ScheduledThreadPoolExecutor}，额外持有 {@link TaskWrapper} 列表，
 * 并提供 {@code schedule(Runnable, T, long, TimeUnit)} 用于带返回值的延迟调度。
 * </p>
 * <p>
 * 替代原 dynamic-tp 中 {@code org.dromara.dynamictp.core.support.proxy.ScheduledThreadPoolExecutorProxy}
 * 的外部依赖，简化为本模块内部实现。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class ScheduledThreadPoolExecutorProxy extends ScheduledThreadPoolExecutor {

    private List<TaskWrapper> taskWrappers = new ArrayList<>();

    public ScheduledThreadPoolExecutorProxy(int corePoolSize) {
        super(corePoolSize);
    }

    public ScheduledThreadPoolExecutorProxy(int corePoolSize, ThreadFactory threadFactory) {
        super(corePoolSize, threadFactory);
    }

    public ScheduledThreadPoolExecutorProxy(int corePoolSize, RejectedExecutionHandler handler) {
        super(corePoolSize, handler);
    }

    public ScheduledThreadPoolExecutorProxy(int corePoolSize, ThreadFactory threadFactory, RejectedExecutionHandler handler) {
        super(corePoolSize, threadFactory, handler);
    }

    public void setTaskWrappers(List<TaskWrapper> taskWrappers) {
        this.taskWrappers = taskWrappers;
    }

    public List<TaskWrapper> getTaskWrappers() {
        return taskWrappers;
    }

    /**
     * 带返回值的延迟调度：将 Runnable 包装为 FutureTask 后调度，返回该 FutureTask。
     *
     * @param task   任务
     * @param result 返回值
     * @param delay  延迟
     * @param unit   时间单位
     * @param <T>    返回值类型
     * @return Future
     */
    public <T> java.util.concurrent.Future<T> schedule(Runnable task, T result, long delay, TimeUnit unit) {
        FutureTask<T> futureTask = new FutureTask<>(task, result);
        schedule((Runnable) futureTask, delay, unit);
        return futureTask;
    }
}
