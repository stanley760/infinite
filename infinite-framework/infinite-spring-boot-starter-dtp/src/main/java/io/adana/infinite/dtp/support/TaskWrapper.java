package io.adana.infinite.dtp.support;

/**
 * 任务包装器，用于在任务执行前增强 Runnable（如 MDC 链路追踪、超时控制、指标统计等）。
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public interface TaskWrapper {

    /**
     * 包装器名称，用于配置中按名称引用。
     *
     * @return 名称
     */
    String name();

    /**
     * 包装原始 Runnable。
     *
     * @param runnable 原始任务
     * @return 增强后的任务
     */
    Runnable wrap(Runnable runnable);
}
