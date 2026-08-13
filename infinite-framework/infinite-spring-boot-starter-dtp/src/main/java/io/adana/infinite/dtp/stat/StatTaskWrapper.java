package io.adana.infinite.dtp.stat;

import io.adana.infinite.dtp.executor.DtpExecutor;
import io.adana.infinite.dtp.support.TaskWrapper;

import java.util.concurrent.TimeUnit;

/**
 * 内置统计任务包装器，通过装饰器模式在 {@link TaskWrapper#wrap(Runnable)} 内部
 * 用 try-finally 覆盖任务的完整生命周期，实现排队超时检测、执行超时检测、统计计数。
 * <p>
 * 作为最内层包装器（最先应用），精确测量任务从提交到执行完毕的时间。
 * 外层用户包装器（如 MdcTaskWrapper）在其外层包裹，形成洋葱模型。
 * </p>
 * <p>
 * 替代原 AwareManager 的 beforeExecute/afterExecute 钩子逻辑，消除冗余中间层。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class StatTaskWrapper implements TaskWrapper {

    private final DtpExecutor executor;

    public StatTaskWrapper(DtpExecutor executor) {
        this.executor = executor;
    }

    @Override
    public String name() {
        return "stat";
    }

    @Override
    public Runnable wrap(Runnable runnable) {
        // 提交时间在 wrap() 调用时捕获（即 execute() 时刻）
        long submitTime = System.nanoTime();
        DtpStat stat = executor.getDtpStat();
        long queueTimeout = executor.getQueueTimeout();
        long runTimeout = executor.getRunTimeout();
        boolean tryInterrupt = executor.isTryInterrupt();

        return () -> {
            // 执行开始时间在 run() 调用时捕获（即线程真正开始执行此任务）
            long startTime = System.nanoTime();

            // 排队超时检测：从提交到开始执行的等待时长
            if (queueTimeout > 0) {
                long waited = TimeUnit.NANOSECONDS.toMillis(startTime - submitTime);
                if (waited > queueTimeout) {
                    stat.incQueueTimeoutCount();
                }
            }

            try {
                runnable.run();
            } finally {
                // 执行超时检测：任务实际执行时长
                if (runTimeout > 0) {
                    long runTime = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
                    if (runTime > runTimeout) {
                        stat.incRunTimeoutCount();
                        if (tryInterrupt) {
                            Thread.currentThread().interrupt();
                        }
                    }
                }
            }
        };
    }
}
