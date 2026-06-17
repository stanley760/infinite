package io.adana.infinite.security.config.security;

import io.adana.infinite.framework.common.context.ContextHolder;
import io.adana.infinite.framework.common.context.ContextInfo;
import io.adana.infinite.security.LoginUser;
import io.adana.infinite.security.util.SecurityFrameworkUtil;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/**
 * Security 与 RPC 上下文自动桥接配置
 * <p>
 * 当 {@code infinite-spring-boot-starter-rpc} 和 {@code infinite-spring-boot-starter-security}
 * 同时在 classpath 时，自动注册基于 {@link SecurityFrameworkUtil} 的 {@link ContextHolder} Bean，
 * 使 Dubbo Consumer 端无需任何手动配置即可自动传播用户上下文（userId、tenantId、deptId、userType）。
 * </p>
 * <p>
 * 如业务方需要自定义上下文提取逻辑，只需定义自己的 {@link ContextHolder} Bean，
 * 本配置通过 {@code @ConditionalOnMissingBean} 自动让路。
 * </p>
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnClass(name = "io.adana.infinite.framework.rpc.filter.ContextPropagationConsumerFilter")
public class SecurityRpcContextAutoConfiguration {

    /**
     * 自动注册基于 Security 上下文的 ContextHolder
     * <p>
     * 从 {@link SecurityFrameworkUtil#getLoginUser()} 提取当前线程的登录用户信息，
     * 转换为 {@link ContextInfo} 供 RPC Filter 传播。
     * </p>
     *
     * @return ContextHolder Bean
     */
    @Bean
    @ConditionalOnMissingBean(ContextHolder.class)
    public ContextHolder contextHolder() {
        return () -> {
            LoginUser user = SecurityFrameworkUtil.getLoginUser();
            if (user == null) {
                return null;
            }
            return new ContextInfo(
                    user.getId() != null ? String.valueOf(user.getId()) : null,
                    user.getTenantId() != null ? String.valueOf(user.getTenantId()) : null,
                    SecurityFrameworkUtil.getLoginUserDeptId() != null
                            ? String.valueOf(SecurityFrameworkUtil.getLoginUserDeptId()) : null,
                    user.getUserType() != null ? String.valueOf(user.getUserType()) : null
            );
        };
    }
}
