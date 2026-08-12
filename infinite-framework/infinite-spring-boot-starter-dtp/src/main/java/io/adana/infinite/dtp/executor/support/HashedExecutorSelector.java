package io.adana.infinite.dtp.executor.support;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * 基于哈希的子执行器选择器，按 hashKey 的 hashCode 取模路由。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class HashedExecutorSelector implements ExecutorSelector {

    @Override
    public Executor select(List<Executor> executors, Object hashKey) {
        int size = executors.size();
        if (size == 0) {
            throw new IllegalStateException("no child executors available");
        }
        int index = hashKey == null ? 0 : Math.floorMod(hashKey.hashCode(), size);
        return executors.get(index);
    }
}
