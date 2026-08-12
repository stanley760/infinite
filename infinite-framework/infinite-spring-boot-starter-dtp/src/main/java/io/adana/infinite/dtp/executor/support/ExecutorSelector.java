package io.adana.infinite.dtp.executor.support;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * 子执行器选择器，用于 {@link io.adana.infinite.dtp.executor.OrderedDtpExecutor}
 * 按 hashKey 选择对应的子执行器。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface ExecutorSelector {

    /**
     * 根据哈希键从子执行器列表中选择一个。
     *
     * @param executors 子执行器列表
     * @param hashKey   哈希键
     * @return 选中的子执行器
     */
    Executor select(List<Executor> executors, Object hashKey);
}
