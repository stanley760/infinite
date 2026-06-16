package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.utils.TraceUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;
import org.springframework.context.ApplicationContext;

import java.util.Map;

/**
 * Consumer 端上下文传播 Filter
 * <p>
 * 在 Dubbo Consumer 发起调用前，将当前线程的上下文信息（traceId、userId、tenantId、deptId）
 * 注入到 Invocation 的 Attachment 中，传递给 Provider 端。
 * </p>
 * <p>
 * 上下文来源（自动发现，零侵入）：
 * <ol>
 *   <li>Spring 容器中的 {@link ContextHolder} Bean — 使用方只需定义一个 Bean 即可</li>
 *   <li>RpcContext.ClientAttachment 中已有的 Attachment</li>
 *   <li>默认降级：仅传播 traceId</li>
 * </ol>
 * </p>
 * <p>
 * 使用方只需在 Spring 配置中提供一个 {@link ContextHolder} Bean：
 * <pre>
 * &#64;Bean
 * public ContextHolder contextHolder() {
 *     return () -&gt; {
 *         LoginUser user = SecurityFrameworkUtil.getLoginUser();
 *         if (user == null) return null;
 *         return new ContextPropagationConsumerFilter.ContextInfo(
 *             String.valueOf(user.getId()),
 *             user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
 *             SecurityFrameworkUtil.getLoginUserDeptId() != null ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId()) : null,
 *             user.getUserType() != null ? String.valueOf(user.getUserType()) : null
 *         );
 *     };
 * }
 * </pre>
 * </p>
 *
 * @author stanley
 */
@Slf4j
@Activate(group = CommonConstants.CONSUMER, order = -9000)
public class ContextPropagationConsumerFilter implements Filter {

    /** 上下文传播 Attachment 键 */
    public static final String ATTACHMENT_TRACE_ID = "x-trace-id";
    public static final String ATTACHMENT_USER_ID = "x-user-id";
    public static final String ATTACHMENT_TENANT_ID = "x-tenant-id";
    public static final String ATTACHMENT_DEPT_ID = "x-dept-id";
    public static final String ATTACHMENT_USER_TYPE = "x-user-type";

    /** Spring ApplicationContext（由 AutoConfiguration 注入） */
    private static volatile ApplicationContext applicationContext;

    /** 缓存的 ContextHolder Bean（找到一次后缓存） */
    private static volatile ContextHolder cachedContextHolder;

    /** 标记是否已查找过 ContextHolder Bean */
    private static volatile boolean contextHolderResolved = false;

    /**
     * 设置 Spring ApplicationContext（由 AutoConfiguration 调用，一次性注入）
     */
    public static void setApplicationContext(ApplicationContext ctx) {
        applicationContext = ctx;
        // 重置缓存，下次 invoke 时重新查找
        contextHolderResolved = false;
        cachedContextHolder = null;
    }

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        // 1. 传播 traceId
        String traceId = TraceUtils.getTraceId();
        if (traceId != null && !traceId.isEmpty()) {
            invocation.setAttachment(ATTACHMENT_TRACE_ID, traceId);
        }

        // 2. 通过 ContextHolder Bean 传播用户上下文（自动发现，零侵入）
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
            }
        }

        // 3. 传播 RpcContext.ClientAttachment 中已有的 Attachment
        Map<String, Object> clientAttachments = RpcContext.getClientAttachment().getObjectAttachments();
        if (clientAttachments != null && !clientAttachments.isEmpty()) {
            for (Map.Entry<String, Object> entry : clientAttachments.entrySet()) {
                invocation.setAttachmentIfAbsent(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }

        if (log.isDebugEnabled()) {
            log.debug("[ContextPropagation] Consumer > {}: traceId={}", invocation.getServiceName(), traceId);
        }

        return invoker.invoke(invocation);
    }

    /**
     * 自动发现 ContextHolder Bean（带缓存，仅查找一次）
     */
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
                log.info("[ContextPropagation] ContextHolder Bean discovered: {}", holder.getClass().getName());
            }
        } catch (Exception e) {
            log.debug("[ContextPropagation] No ContextHolder Bean found in Spring context");
        }

        contextHolderResolved = true;
        return cachedContextHolder;
    }

    // ========== 内部类 ==========

    /**
     * 上下文信息 DTO
     */
    public static class ContextInfo {
        private final String userId;
        private final String tenantId;
        private final String deptId;
        private final String userType;

        public ContextInfo(String userId, String tenantId, String deptId, String userType) {
            this.userId = userId;
            this.tenantId = tenantId;
            this.deptId = deptId;
            this.userType = userType;
        }

        public String getUserId() { return userId; }
        public String getTenantId() { return tenantId; }
        public String getDeptId() { return deptId; }
        public String getUserType() { return userType; }
    }

    /**
     * 上下文持有者接口
     * <p>
     * 使用方只需在 Spring 配置中提供一个此接口的 Bean，
     * Filter 会自动发现并使用，无需手动注册。
     * </p>
     */
    @FunctionalInterface
    public interface ContextHolder {
        /**
         * 提取当前线程的上下文信息
         *
         * @return 上下文信息，如果无用户上下文则返回 null
         */
        ContextInfo extract();
    }
}
