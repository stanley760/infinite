package io.adana.infinite.dtp.task.runnable;

import lombok.Getter;
import org.slf4j.MDC;

import static io.adana.infinite.framework.common.domain.consts.TraceConstants.TRACE_ID;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-12 16:58
 */
@Getter
public class DtpRunnable implements Runnable {

    private final Runnable originRunnable;

    private final Runnable runnable;

    private final String taskName;

    private final String traceId;

    public DtpRunnable(Runnable originRunnable, Runnable runnable, String taskName) {
        this.originRunnable = originRunnable;
        this.runnable = runnable;
        this.taskName = taskName;
        this.traceId = MDC.get(TRACE_ID);
    }

    @Override
    public void run() {
        runnable.run();
    }

}
