package io.adana.infinite.dtp.util;

/**
 * 执行器工具类（桩实现）。
 * <p>
 * 当前仅占位，后续在监控告警步骤中补全 Future 任务回调、异常处理等逻辑。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public final class ExecutorUtil {

    private ExecutorUtil() {
    }

    /**
     * 尝试在任务执行完成后处理回调（如 FutureTask 的 done 回调）。
     *
     * @param r 任务
     * @param t 抛出的异常
     */
    public static void tryExecAfterExecute(Runnable r, Throwable t) {
        // 占位：后续实现 FutureTask done 回调与异常统计
    }
}
