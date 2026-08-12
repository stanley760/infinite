package io.adana.infinite.dtp.stat;

/**
 * 带时间戳统计的任务包装器，由 {@link io.adana.infinite.dtp.aware.AwareManager} 包装。
 * <p>
 * 记录任务提交时间（用于排队超时检测）与执行开始时间（用于执行超时检测），
 * 在 beforeExecute / afterExecute 钩子中读取。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class StatRunnable implements Runnable {

    private final Runnable delegate;

    /** 任务提交时间（纳秒） */
    private final long submitTime;

    /** 任务开始执行时间（纳秒），在 beforeExecute 中设置 */
    private volatile long startTime;

    public StatRunnable(Runnable delegate) {
        this.delegate = delegate;
        this.submitTime = System.nanoTime();
    }

    public long getSubmitTime() {
        return submitTime;
    }

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public Runnable getDelegate() {
        return delegate;
    }

    @Override
    public void run() {
        delegate.run();
    }
}
