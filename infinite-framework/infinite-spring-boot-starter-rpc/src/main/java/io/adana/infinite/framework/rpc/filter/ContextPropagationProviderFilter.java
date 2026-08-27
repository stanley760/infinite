package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.context.GrayContextHolder;
import io.adana.infinite.framework.common.context.TenantContextHolder;
import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;

/**
 * @author ss
 */
@Slf4j
@Activate(group = CommonConstants.PROVIDER, order = -9000)
public class ContextPropagationProviderFilter implements Filter, BaseFilter.Listener {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String traceId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_TRACE_ID);
        if (traceId != null && !traceId.isEmpty()) {
            TraceUtils.putMdc(traceId);
        }

        // 灰度上下文恢复：从 attachments 还原到 GrayContextHolder，供业务侧与下游 Consumer 读取
        String grayVersion = invocation.getAttachment(GrayConstants.HEADER_GRAY_VERSION);
        if (grayVersion != null && !grayVersion.isEmpty()) {
            GrayContextHolder.setGrayVersion(grayVersion);
        }
        String grayTag = invocation.getAttachment(GrayConstants.ATTACHMENT_GRAY_TAG);
        if (grayTag != null && !grayTag.isEmpty()) {
            GrayContextHolder.setGrayTag(grayTag);
        }

        String userId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_ID);
        String tenantId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_TENANT_ID);
        String deptId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_DEPT_ID);
        String userType =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_TYPE);
        String dataPermissionDisable =
                invocation.getAttachment(
                        ContextPropagationConsumerFilter.ATTACHMENT_DATA_PERMISSION_DISABLE);

        RpcContextAttachment serverContext = RpcContext.getServerContext();
        if (userId != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_USER_ID, userId);
        }
        if (tenantId != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_TENANT_ID, tenantId);
            try {
                TenantContextHolder.setTenantId(Long.valueOf(tenantId));
            } catch (NumberFormatException e) {
                log.warn("[ContextPropagation] Invalid tenantId: {}", tenantId);
            }
        }
        if (deptId != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_DEPT_ID, deptId);
        }
        if (userType != null) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_USER_TYPE, userType);
        }
        if (Boolean.TRUE.toString().equals(dataPermissionDisable)) {
            serverContext.setAttachment(
                    ContextPropagationConsumerFilter.ATTACHMENT_DATA_PERMISSION_DISABLE,
                    Boolean.TRUE.toString());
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
        TraceUtils.clearMdc();
        TenantContextHolder.clear();
        GrayContextHolder.clear();
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        TraceUtils.clearMdc();
        TenantContextHolder.clear();
        GrayContextHolder.clear();
        log.warn(
                "[ContextPropagation] Provider error for {}: {}",
                invocation.getServiceName(),
                t.getMessage());
    }
}
