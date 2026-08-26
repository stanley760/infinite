package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.context.ContextHolder;
import io.adana.infinite.framework.common.context.ContextInfo;
import io.adana.infinite.framework.common.context.GrayContextHolder;
import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import io.adana.infinite.framework.common.utils.TraceUtils;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;
import org.springframework.context.ApplicationContext;

@Slf4j
@Activate(
        group = CommonConstants.CONSUMER,
        order = -9000,
        value = "infinite.context.propagation.enabled")
public class ContextPropagationConsumerFilter implements Filter {

    public static final String ATTACHMENT_TRACE_ID = "x-trace-id";
    public static final String ATTACHMENT_USER_ID = "x-user-id";
    public static final String ATTACHMENT_TENANT_ID = "x-tenant-id";
    public static final String ATTACHMENT_DEPT_ID = "x-dept-id";
    public static final String ATTACHMENT_USER_TYPE = "x-user-type";
    public static final String ATTACHMENT_DATA_PERMISSION_DISABLE = "x-data-permission-disable";

    private static volatile ApplicationContext applicationContext;
    private static volatile ContextHolder cachedContextHolder;
    private static volatile boolean contextHolderResolved = false;

    public static void setApplicationContext(ApplicationContext ctx) {
        applicationContext = ctx;
        contextHolderResolved = false;
        cachedContextHolder = null;
    }

    public static void cleanup() {
        applicationContext = null;
        cachedContextHolder = null;
        contextHolderResolved = false;
    }

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String traceId = TraceUtils.getTraceId();
        if (traceId != null && !traceId.isEmpty()) {
            invocation.setAttachment(ATTACHMENT_TRACE_ID, traceId);
        }

        // 灰度上下文透传：全链路灰度（网关决策 -> Web -> Dubbo -> ...）
        String grayVersion = GrayContextHolder.getGrayVersion();
        if (grayVersion != null && !grayVersion.isEmpty()) {
            invocation.setAttachment(GrayConstants.HEADER_GRAY_VERSION, grayVersion);
        }
        String grayTag = GrayContextHolder.getGrayTag();
        if (grayTag != null && !grayTag.isEmpty()) {
            invocation.setAttachment(GrayConstants.ATTACHMENT_GRAY_TAG, grayTag);
        }

        ContextHolder holder = resolveContextHolder();
        if (holder != null) {
            ContextInfo contextInfo = holder.extract();
            if (contextInfo != null) {
                if (contextInfo.getUserId() != null) {
                    invocation.setAttachment(ATTACHMENT_USER_ID, contextInfo.getUserId());
                }
                if (contextInfo.getTenantId() != null) {
                    invocation.setAttachment(ATTACHMENT_TENANT_ID, contextInfo.getTenantId());
                }
                if (contextInfo.getDeptId() != null) {
                    invocation.setAttachment(ATTACHMENT_DEPT_ID, contextInfo.getDeptId());
                }
                if (contextInfo.getUserType() != null) {
                    invocation.setAttachment(ATTACHMENT_USER_TYPE, contextInfo.getUserType());
                }
                if (contextInfo.isDataPermissionDisabled()) {
                    invocation.setAttachment(
                            ATTACHMENT_DATA_PERMISSION_DISABLE, Boolean.TRUE.toString());
                }
            }
        }

        Map<String, Object> clientAttachments =
                RpcContext.getClientAttachment().getObjectAttachments();
        if (clientAttachments != null && !clientAttachments.isEmpty()) {
            for (Map.Entry<String, Object> entry : clientAttachments.entrySet()) {
                invocation.setAttachmentIfAbsent(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }

        if (log.isDebugEnabled()) {
            log.debug(
                    "[ContextPropagation] Consumer > {}: traceId={}",
                    invocation.getServiceName(),
                    traceId);
        }

        return invoker.invoke(invocation);
    }

    private ContextHolder resolveContextHolder() {
        if (contextHolderResolved) {
            return cachedContextHolder;
        }

        ApplicationContext ctx = applicationContext;
        if (ctx == null) {
            contextHolderResolved = true;
            return null;
        }

        try {
            ContextHolder holder = ctx.getBeanProvider(ContextHolder.class).getIfAvailable();
            if (holder != null) {
                cachedContextHolder = holder;
                log.info(
                        "[ContextPropagation] ContextHolder Bean discovered: {}",
                        holder.getClass().getName());
            }
        } catch (Exception e) {
            log.debug("[ContextPropagation] No ContextHolder Bean found in Spring context");
        }

        contextHolderResolved = true;
        return cachedContextHolder;
    }
}
