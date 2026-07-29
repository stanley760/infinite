package io.adana.infinite.security.config.security;

import io.adana.infinite.framework.common.context.ContextHolder;
import io.adana.infinite.framework.common.context.ContextInfo;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@ConditionalOnClass(
        name = "io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter")
public class SecurityRpcContextAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ContextHolder.class)
    public ContextHolder contextHolder() {
        return () -> {
            LoginUser user = SecurityFrameworkUtil.getLoginUser();
            if (user == null) {
                return null;
            }
            boolean dataPermissionDisabled = SecurityFrameworkUtil.skipPermissionCheck();
            return new ContextInfo(
                    user.getId() != null ? String.valueOf(user.getId()) : null,
                    user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
                    SecurityFrameworkUtil.getLoginUserDeptId() != null
                            ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId())
                            : null,
                    user.getUserType() != null ? String.valueOf(user.getUserType()) : null,
                    dataPermissionDisabled);
        };
    }
}
