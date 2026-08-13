package io.adana.infinite.dtp.support;

import io.adana.infinite.dtp.stat.DtpStat;

import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 拒绝策略代理，在委托原始拒绝策略前累计拒绝次数。
 * <p>
 * 由 {@link RejectHandlerGetter#getProxy(RejectedExecutionHandler, DtpStat)} 包装，
 * 替代原 AwareManager.beforeReject 的拒绝计数逻辑。
 * </p>
 *
 * @author stanley
 * @version 1.0
 * @date 2026-08-12
 */
public class RejectHandlerProxy implements RejectedExecutionHandler {

    private final RejectedExecutionHandler delegate;

    private final DtpStat dtpStat;

    public RejectHandlerProxy(RejectedExecutionHandler delegate, DtpStat dtpStat) {
        this.delegate = delegate;
        this.dtpStat = dtpStat;
    }

    @Override
    public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
        // 先累计拒绝次数，再委托原始拒绝策略执行
        dtpStat.incRejectCount();
        delegate.rejectedExecution(r, executor);
    }

    public RejectedExecutionHandler getDelegate() {
        return delegate;
    }
}
