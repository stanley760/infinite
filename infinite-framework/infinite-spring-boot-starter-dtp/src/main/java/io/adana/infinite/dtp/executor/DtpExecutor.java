/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package io.adana.infinite.dtp.executor;

import io.adana.infinite.dtp.notifier.NotifyHelper;
import io.adana.infinite.dtp.notifier.NotifyItem;
import io.adana.infinite.dtp.stat.DtpStat;
import io.adana.infinite.dtp.stat.StatTaskWrapper;
import io.adana.infinite.dtp.support.RejectHandlerGetter;
import io.adana.infinite.dtp.support.TaskWrapper;
import io.adana.infinite.dtp.util.ExecutorUtil;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic ThreadPoolExecutor, extending ThreadPoolExecutor, implements some new features
 *
 * @author yanhom
 * @since 1.0.0
 */
@Slf4j
public class DtpExecutor extends ThreadPoolExecutor {

    /** The name of the thread pool. */
    protected String threadPoolName;

    /** Simple Business alias Name of Dynamic ThreadPool. Use for notify. */
    private String threadPoolAliasName;

    /** If enable notify. */
    private boolean notifyEnabled = true;

    /** Notify items, see {@link io.adana.infinite.dtp.notifier.NotifyItemEnum}. */
    private List<NotifyItem> notifyItems;

    /** Notify platform ids. */
    private List<String> platformIds;

    /** Task wrappers, do sth enhanced. */
    private List<TaskWrapper> taskWrappers = new ArrayList<>();

    /** 内置统计任务包装器，作为最内层包装器，覆盖排队超时/执行超时检测。 替代原 AwareManager 的 beforeExecute/afterExecute 钩子逻辑。 */
    private final StatTaskWrapper statTaskWrapper = new StatTaskWrapper(this);

    /** 运行统计计数器，记录拒绝/超时次数，供监控告警读取。 */
    private final DtpStat dtpStat = new DtpStat();

    /** Plugin names. */
    private Set<String> pluginNames = new HashSet<>();

    /** If pre start all core threads. */
    private boolean preStartAllCoreThreads;

    /** RejectHandler type. */
    private String rejectHandlerType;

    /** If enhance reject. */
    private boolean rejectEnhanced = true;

    /** for manual builder thread pools only */
    private long runTimeout = 0;

    /** for manual builder thread pools only */
    private boolean tryInterrupt = false;

    /** for manual builder thread pools only */
    private long queueTimeout = 0;

    /**
     * Whether to wait for scheduled tasks to complete on shutdown, not interrupting running tasks
     * and executing all tasks in the queue.
     */
    protected boolean waitForTasksToCompleteOnShutdown = false;

    /**
     * The maximum number of seconds that this executor is supposed to block on shutdown in order to
     * wait for remaining tasks to complete their execution before the rest of the container
     * continues to shut down.
     */
    protected int awaitTerminationSeconds = 0;

    public DtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            BlockingQueue<Runnable> workQueue) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                Executors.defaultThreadFactory(),
                new AbortPolicy());
    }

    public DtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            BlockingQueue<Runnable> workQueue,
            ThreadFactory threadFactory) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                threadFactory,
                new AbortPolicy());
    }

    public DtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            BlockingQueue<Runnable> workQueue,
            RejectedExecutionHandler handler) {
        this(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                Executors.defaultThreadFactory(),
                handler);
    }

    public DtpExecutor(
            int corePoolSize,
            int maximumPoolSize,
            long keepAliveTime,
            TimeUnit unit,
            BlockingQueue<Runnable> workQueue,
            ThreadFactory threadFactory,
            RejectedExecutionHandler handler) {
        super(
                corePoolSize,
                maximumPoolSize,
                keepAliveTime,
                unit,
                workQueue,
                threadFactory,
                handler);
    }

    public ThreadPoolExecutor getOriginal() {
        return this;
    }

    /**
     * 使用内置统计包装器 + 用户配置的 TaskWrapper 列表增强任务。
     *
     * <p>StatTaskWrapper 最先应用（最内层），精确测量执行时间； 用户 TaskWrapper 在其外层包裹，形成洋葱模型。
     *
     * @param command 原始任务
     * @return 增强后的任务
     */
    public Runnable getEnhancedTask(Runnable command) {
        // 内置统计包装器，最内层
        command = statTaskWrapper.wrap(command);
        // 用户自定义包装器，外层
        return getEnhancedTask(command, this.taskWrappers);
    }

    /**
     * 使用指定的 TaskWrapper 列表增强任务。
     *
     * @param command 原始任务
     * @param taskWrappers 任务包装器列表
     * @return 增强后的任务
     */
    public static Runnable getEnhancedTask(Runnable command, List<TaskWrapper> taskWrappers) {
        if (taskWrappers == null || taskWrappers.isEmpty()) {
            return command;
        }
        Runnable enhanced = command;
        for (TaskWrapper taskWrapper : taskWrappers) {
            enhanced = taskWrapper.wrap(enhanced);
        }
        return enhanced;
    }

    /**
     * 获取当前队列容量（已用 + 剩余）。
     *
     * @return 队列容量
     */
    public int getQueueCapacity() {
        BlockingQueue<Runnable> queue = getQueue();
        int capacity = queue.size() + queue.remainingCapacity();
        return capacity < 0 ? Integer.MAX_VALUE : capacity;
    }

    /**
     * 队列容量刷新时的回调，子类可重写（如 OrderedDtpExecutor 需同步刷新子执行器队列）。
     *
     * @param capacity 新容量
     */
    public void onRefreshQueueCapacity(int capacity) {
        // 默认空实现，由子类按需重写
    }

    @Override
    public void execute(Runnable command) {
        // 统计包装（排队/执行超时检测）+ 用户 TaskWrapper 增强在 getEnhancedTask 内完成
        command = getEnhancedTask(command);
        super.execute(command);
    }

    @Override
    protected void beforeExecute(Thread t, Runnable r) {
        super.beforeExecute(t, r);
    }

    @Override
    protected void afterExecute(Runnable r, Throwable t) {
        super.afterExecute(r, t);
        ExecutorUtil.tryExecAfterExecute(r, t);
    }

    @Override
    public void shutdown() {
        super.shutdown();
    }

    @Override
    public List<Runnable> shutdownNow() {
        return super.shutdownNow();
    }

    @Override
    protected void terminated() {
        super.terminated();
    }

    public void initialize() {
        NotifyHelper.initNotify(this);
        if (preStartAllCoreThreads) {
            prestartAllCoreThreads();
        }
        // reset reject handler in initialize phase according to rejectEnhanced
        setRejectHandler(RejectHandlerGetter.buildRejectedHandler(getRejectHandlerType()));
    }

    public void setRejectHandler(RejectedExecutionHandler handler) {
        this.rejectHandlerType = handler.getClass().getSimpleName();
        if (!isRejectEnhanced()) {
            setRejectedExecutionHandler(handler);
            return;
        }
        setRejectedExecutionHandler(RejectHandlerGetter.getProxy(handler, dtpStat));
    }

    public String getThreadPoolName() {
        return threadPoolName;
    }

    public void setThreadPoolName(String threadPoolName) {
        this.threadPoolName = threadPoolName;
    }

    public String getThreadPoolAliasName() {
        return threadPoolAliasName;
    }

    public void setThreadPoolAliasName(String threadPoolAliasName) {
        this.threadPoolAliasName = threadPoolAliasName;
    }

    public boolean isNotifyEnabled() {
        return notifyEnabled;
    }

    public void setNotifyEnabled(boolean notifyEnabled) {
        this.notifyEnabled = notifyEnabled;
    }

    public List<NotifyItem> getNotifyItems() {
        return notifyItems;
    }

    public void setNotifyItems(List<NotifyItem> notifyItems) {
        this.notifyItems = notifyItems;
    }

    public List<String> getPlatformIds() {
        return platformIds;
    }

    public void setPlatformIds(List<String> platformIds) {
        this.platformIds = platformIds;
    }

    public List<TaskWrapper> getTaskWrappers() {
        return taskWrappers;
    }

    public void setTaskWrappers(List<TaskWrapper> taskWrappers) {
        this.taskWrappers = taskWrappers;
    }

    public Set<String> getPluginNames() {
        return pluginNames;
    }

    public void setPluginNames(Set<String> pluginNames) {
        this.pluginNames = pluginNames;
    }

    public boolean isPreStartAllCoreThreads() {
        return preStartAllCoreThreads;
    }

    public void setPreStartAllCoreThreads(boolean preStartAllCoreThreads) {
        this.preStartAllCoreThreads = preStartAllCoreThreads;
    }

    public boolean isRejectEnhanced() {
        return rejectEnhanced;
    }

    public void setRejectEnhanced(boolean rejectEnhanced) {
        this.rejectEnhanced = rejectEnhanced;
    }

    public String getRejectHandlerType() {
        return rejectHandlerType;
    }

    public void setRejectHandlerType(String rejectHandlerType) {
        this.rejectHandlerType = rejectHandlerType;
    }

    public long getRunTimeout() {
        return runTimeout;
    }

    public void setRunTimeout(long runTimeout) {
        this.runTimeout = runTimeout;
    }

    public boolean isTryInterrupt() {
        return tryInterrupt;
    }

    public void setTryInterrupt(boolean tryInterrupt) {
        this.tryInterrupt = tryInterrupt;
    }

    public long getQueueTimeout() {
        return queueTimeout;
    }

    public void setQueueTimeout(long queueTimeout) {
        this.queueTimeout = queueTimeout;
    }

    public boolean isWaitForTasksToCompleteOnShutdown() {
        return waitForTasksToCompleteOnShutdown;
    }

    public void setWaitForTasksToCompleteOnShutdown(boolean waitForTasksToCompleteOnShutdown) {
        this.waitForTasksToCompleteOnShutdown = waitForTasksToCompleteOnShutdown;
    }

    public int getAwaitTerminationSeconds() {
        return awaitTerminationSeconds;
    }

    public void setAwaitTerminationSeconds(int awaitTerminationSeconds) {
        this.awaitTerminationSeconds = awaitTerminationSeconds;
    }

    /**
     * 获取运行统计计数器，供 DtpMonitor / AlarmManager 读取。
     *
     * @return 统计计数器
     */
    public DtpStat getDtpStat() {
        return dtpStat;
    }

    /**
     * In order for the field can be assigned by reflection.
     *
     * @param allowCoreThreadTimeOut allowCoreThreadTimeOut
     */
    public void setAllowCoreThreadTimeOut(boolean allowCoreThreadTimeOut) {
        allowCoreThreadTimeOut(allowCoreThreadTimeOut);
    }
}
