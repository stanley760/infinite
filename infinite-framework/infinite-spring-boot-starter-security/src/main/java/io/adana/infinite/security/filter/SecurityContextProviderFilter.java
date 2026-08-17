package io.adana.infinite.security.filter;

import io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter;
import io.adana.infinite.security.LoginUser;
import java.util.HashMap;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.common.constants.CommonConstants;
import org.apache.dubbo.common.extension.Activate;
import org.apache.dubbo.rpc.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * @author stanley
 */
@Slf4j
@Activate(group = CommonConstants.PROVIDER, order = -9100)
public class SecurityContextProviderFilter implements Filter, BaseFilter.Listener {

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        String userId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_ID);
        String tenantId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_TENANT_ID);
        String deptId =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_DEPT_ID);
        String userType =
                invocation.getAttachment(ContextPropagationConsumerFilter.ATTACHMENT_USER_TYPE);

        if (userId != null) {
            LoginUser loginUser = new LoginUser();
            loginUser.setId(Long.valueOf(userId));
            loginUser.setUserType(userType != null ? Integer.valueOf(userType) : null);
            loginUser.setTenantId(tenantId != null ? Long.valueOf(tenantId) : null);

            if (deptId != null) {
                HashMap<String, String> info = new HashMap<>();
                info.put(LoginUser.INFO_KEY_DEPT_ID, deptId);
                loginUser.setInfo(info);
            }

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            loginUser, null, java.util.Collections.emptyList());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            log.debug(
                    "[SecurityContextProviderFilter][RPC 调用 {}#{}，已还原安全上下文：userId={}, tenantId={}, deptId={}, userType={}]",
                    invoker.getInterface().getName(),
                    invocation.getMethodName(),
                    userId,
                    tenantId,
                    deptId,
                    userType);
        }

        return invoker.invoke(invocation);
    }

    @Override
    public void onResponse(Result result, Invoker<?> invoker, Invocation invocation) {
        SecurityContextHolder.clearContext();
    }

    @Override
    public void onError(Throwable t, Invoker<?> invoker, Invocation invocation) {
        log.debug(
                "[SecurityContextProviderFilter][RPC 调用 {}#{} 发生异常，清理安全上下文]",
                invoker.getInterface().getName(),
                invocation.getMethodName(),
                t);
        SecurityContextHolder.clearContext();
    }
}
