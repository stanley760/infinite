package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.utils.TraceUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * Provider 端上下文接收 Filter
 *
 * <p>在 Dubbo Provider 接收到调用后，从 Invocation 的 Attachment 中提取上下文信息， 还原到当前线程的 ThreadLocal/MDC
 * 中，使业务代码可以通过 {@code SecurityFrameworkUtil.getLoginUser()}、{@code TraceUtils.getTraceId()} 正常获取。
 *
 * <p>调用结束后自动清理 ThreadLocal，防止线程池复用导致的上下文泄漏。
 *
 * @author stanley
 */
@Slf4j
@Activate(group = CommonConstants.PROVIDER, order = -9000)
public class ContextPropagationProviderFilter implements Filter, BaseFilter.Listener {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        // 1. 接收 traceId
        String traceId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_TRACE_ID);
        if (traceId != null && !traceId.isEmpty()) {
            TraceUtils.putMdc(traceId);
        }

        // 2. 接收用户上下文，设置到 RpcContext.ServerContext 供业务代码读取
        String userId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_ID);
        String tenantId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_TENANT_ID);
        String deptId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_DEPT_ID);
        String userType =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_TYPE);

        RpcContextAttachment serverContext = RpcContext.getServerContext();
        if (userId != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_USER_ID, userId);
        }
        if (tenantId != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_TENANT_ID, tenantId);
        }
        if (deptId != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_DEPT_ID, deptId);
        }
        if (userType != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_USER_TYPE, userType);
        }

        if (log.isDebugEnabled()) {
            log.debug(
                    "[ContextPropagation] Provider < {}: traceId={}, userId={}, tenantId={}",
                    invocation.getServiceName(),
                    traceId,
                    userId,
                    tenantId);
        }

        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        // 调用成功，清理 MDC
        TraceUtils.clearMdc();
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        // 调用异常，清理 MDC
        TraceUtils.clearMdc();
        log.warn(
                "[ContextPropagation] Provider error for {}: {}",
                invocation.getServiceName(),
                t.getMessage());
    }
}
