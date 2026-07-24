package io.adana.infinite.framework.web.config.tenant;

import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.common.system.tenant.TenantCommonApi;
import io.adana.infinite.framework.web.aspect.TenantIgnoreAspect;
import io.adana.infinite.framework.web.aspect.job.TenantJobAspect;
import io.adana.infinite.framework.web.filters.TenantContextWebFilter;
import io.adana.infinite.framework.web.rpc.TenantRequestInterceptor;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 多租户通用自动配置
 *
 * <p>注册多租户的核心组件（上下文 Filter、AOP、RPC 传递、服务）。
 *
 * <p>注意：{@code TenantSecurityWebFilter} 需引用 {@code LoginUser}（security 模块）， 放在
 * infinite-spring-boot-starter-security 模块中注册。
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "infinite.tenant", value = "enable", matchIfMissing = true)
@EnableConfigurationProperties(TenantProperties.class)
public class TenantCommonAutoConfiguration {

    // ========== Service ==========

    @Bean
    @ConditionalOnMissingBean(TenantFrameworkService.class)
    public TenantFrameworkService tenantFrameworkService(
            @Autowired TenantCommonApi tenantCommonApi) {
        return new TenantFrameworkServiceImpl(tenantCommonApi);
    }

    // ========== AOP ==========

    @Bean
    public TenantIgnoreAspect tenantIgnoreAspect() {
        return new TenantIgnoreAspect();
    }

    @Bean
    public TenantJobAspect tenantJobAspect(TenantFrameworkService tenantFrameworkService) {
        return new TenantJobAspect(tenantFrameworkService);
    }

    // ========== Web ==========

    @Bean
    public FilterRegistrationBean<TenantContextWebFilter> tenantContextWebFilter() {
        FilterRegistrationBean<TenantContextWebFilter> registration =
                new FilterRegistrationBean<>();
        registration.setFilter(new TenantContextWebFilter());
        registration.setOrder(WebFilterOrderEnum.TENANT_CONTEXT_FILTER);
        return registration;
    }

    // ========= REDIS =========
    // todo 实现该功能
    // ========== RPC ==========

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "feign.RequestInterceptor")
    @EnableFeignClients(clients = {TenantCommonApi.class})
    public static class TenantRpcConfiguration {

        @Bean
        public TenantRequestInterceptor tenantRequestInterceptor() {
            return new TenantRequestInterceptor();
        }
    }
}
