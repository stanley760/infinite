package io.adana.infinite.dtp.executor.support;

/**
 * 有序任务标记接口。
 * <p>
 * 实现该接口的任务会被 {@link io.adana.infinite.dtp.executor.OrderedDtpExecutor} 按
 * {@link #hashKey()} 路由到同一子执行器，保证同 key 任务按提交顺序串行执行。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface Ordered {

    /**
     * 用于路由的哈希键。
     *
     * @return 哈希键
     */
    Object hashKey();
}
