package io.adana.infinite.framework.rpc.filter;

import io.adana.infinite.framework.common.context.ContextHolder;
import io.adana.infinite.framework.common.context.ContextInfo;
import io.adana.infinite.framework.common.utils.TraceUtils;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;
import org.springframework.context.ApplicationContext;

/**
 * Consumer 端上下文传播 Filter
 *
 * <p>在 Dubbo Consumer 发起调用前，将当前线程的上下文信息（traceId、userId、tenantId、deptId） 注入到 Invocation 的 Attachment
 * 中，传递给 Provider 端。
 *
 * <p>上下文来源（自动发现，零侵入）：
 *
 * <ol>
 *   <li>Spring 容器中的 {@link ContextHolder} Bean — 自动发现，无需手动注册
 *   <li>RpcContext.ClientAttachment 中已有的 Attachment
 *   <li>默认降级：仅传播 traceId
 * </ol>
 *
 * <p>当 {@code infinite-spring-boot-starter-security} 与 {@code infinite-spring-boot-starter-rpc} 同时在
 * classpath 时，框架会自动注册基于 {@code SecurityFrameworkUtil} 的默认 {@link ContextHolder} Bean，
 * 业务模块无需任何配置即可获得完整的用户上下文传播能力。
 *
 * <p>如需自定义上下文提取逻辑，定义自己的 {@link ContextHolder} Bean 即可覆盖默认实现：
 *
 * <pre>
 * &#64;Bean
 * public ContextHolder contextHolder() {
 *     return () -&gt; {
 *         // 自定义提取逻辑
 *         LoginUser user = SecurityFrameworkUtil.getLoginUser();
 *         if (user == null) return null;
 *         return new ContextInfo(
 *             String.valueOf(user.getId()),
 *             user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
 *             SecurityFrameworkUtil.getLoginUserDeptId() != null ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId()) : null,
 *             user.getUserType() != null ? String.valueOf(user.getUserType()) : null
 *         );
 *     };
 * }
 * </pre>
 *
 * @author stanley
 * @see ContextHolder
 * @see ContextInfo
 */
@Slf4j
@Activate(
        group = CommonConstants.CONSUMER,
        order = -9000,
        value = "infinite.context.propagation.enabled")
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

    /** 设置 Spring ApplicationContext（由 AutoConfiguration 调用，一次性注入） */
    public static void setApplicationContext(ApplicationContext ctx) {
        applicationContext = ctx;
        // 重置缓存，下次 invoke 时重新查找
        contextHolderResolved = false;
        cachedContextHolder = null;
    }

    /** 清理静态引用（由 AutoConfiguration 在容器关闭时调用，防止内存泄漏） */
    public static void cleanup() {
        applicationContext = null;
        cachedContextHolder = null;
        contextHolderResolved = false;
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

    /** 自动发现 ContextHolder Bean（带缓存，仅查找一次） */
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
