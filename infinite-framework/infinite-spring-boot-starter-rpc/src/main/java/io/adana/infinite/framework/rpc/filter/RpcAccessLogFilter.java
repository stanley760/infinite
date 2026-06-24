package io.adana.infinite.framework.rpc.filter;

import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * RPC 访问日志 Filter
 *
 * <p>记录每次 Dubbo 调用的接口、方法、耗时、结果状态。 通过 {@code infinite.rpc.access-log.enabled=true}（默认开启）控制。
 *
 * <p>日志格式：{@code [RpcAccess] service.method | side=xxx | elapsed=xxms | success=true}
 *
 * @author stanley
 */
@Slf4j
@Activate(
        group = {CommonConstants.PROVIDER, CommonConstants.CONSUMER},
        order = -8000,
        value = "infinite.access.log.enabled")
public class RpcAccessLogFilter implements Filter, BaseFilter.Listener {

    /** 耗时阈值（ms），超过此值记录 WARN 级别 */
    private static final long SLOW_THRESHOLD_MS = 3000;

    private static final String START_TIME_KEY = "_rpcStartTime";

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        // 记录开始时间
        invocation.put(START_TIME_KEY, System.currentTimeMillis());
        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        long elapsed = computeElapsed(invocation);
        String serviceMethod = buildServiceMethod(invocation);
        String side = invoker.getUrl().getParameter(CommonConstants.SIDE_KEY, "unknown");
        boolean hasException = result.hasException();

        if (elapsed > SLOW_THRESHOLD_MS) {
            log.warn(
                    "[RpcAccess] {} | side={} | elapsed={}ms | slow=true | success={}",
                    serviceMethod,
                    side,
                    elapsed,
                    !hasException);
        } else {
            log.info(
                    "[RpcAccess] {} | side={} | elapsed={}ms | success={}",
                    serviceMethod,
                    side,
                    elapsed,
                    !hasException);
        }
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        long elapsed = computeElapsed(invocation);
        String serviceMethod = buildServiceMethod(invocation);
        String side = invoker.getUrl().getParameter(CommonConstants.SIDE_KEY, "unknown");

        log.error(
                "[RpcAccess] {} | side={} | elapsed={}ms | error={}",
                serviceMethod,
                side,
                elapsed,
                t.getMessage());
    }

    private long computeElapsed(Invocation invocation) {
        Object startTime = invocation.get(START_TIME_KEY);
        if (startTime instanceof Long) {
            return System.currentTimeMillis() - (Long) startTime;
        }
        return -1;
    }

    private String buildServiceMethod(Invocation invocation) {
        return invocation.getServiceName() + "." + invocation.getMethodName();
    }
}
