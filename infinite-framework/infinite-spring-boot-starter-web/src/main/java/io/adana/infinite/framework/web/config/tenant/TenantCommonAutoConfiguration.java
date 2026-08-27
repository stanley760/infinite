package io.adana.infinite.framework.web.config.tenant;

import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.common.domain.po.TenantProperties;
import io.adana.infinite.framework.common.job.TenantJobFrameworkAdapter;
import io.adana.infinite.framework.common.system.tenant.TenantCommonApi;
import io.adana.infinite.framework.web.aspect.TenantIgnoreAspect;
import io.adana.infinite.framework.web.aspect.job.TenantJobAspect;
import io.adana.infinite.framework.web.filters.TenantContextWebFilter;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkServiceImpl;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "infinite.tenant", value = "enable", matchIfMissing = true)
@EnableConfigurationProperties(TenantProperties.class)
public class TenantCommonAutoConfiguration {

    @DubboReference(version = RpcConstant.SYSTEM_VERSION, group = RpcConstant.SYSTEM_GROUP)
    private TenantCommonApi tenantCommonApi;

    @Bean
    @ConditionalOnMissingBean(TenantFrameworkService.class)
    public TenantFrameworkService tenantFrameworkService() {
        return new TenantFrameworkServiceImpl(tenantCommonApi);
    }

    @Bean
    public TenantIgnoreAspect tenantIgnoreAspect() {
        return new TenantIgnoreAspect();
    }

    @Bean
    public TenantJobAspect tenantJobAspect(
            TenantFrameworkService tenantFrameworkService,
            ObjectProvider<TenantJobFrameworkAdapter> frameworkAdapters) {
        return new TenantJobAspect(tenantFrameworkService, frameworkAdapters);
    }

    @Bean
    public FilterRegistrationBean<TenantContextWebFilter> tenantContextWebFilter() {
        FilterRegistrationBean<TenantContextWebFilter> registration =
                new FilterRegistrationBean<>();
        registration.setFilter(new TenantContextWebFilter());
        registration.setOrder(WebFilterOrderEnum.TENANT_CONTEXT_FILTER);
        return registration;
    }
}
