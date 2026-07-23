package io.adana.infinite.security.tenant;

import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.framework.web.config.tenant.TenantProperties;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * 多租户 Security 自动配置
 *
 * <p>注册 {@link TenantSecurityWebFilter}，实现登录用户越权校验和租户合法性校验。
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnProperty(prefix = "infinite.tenant", value = "enable", matchIfMissing = true)
public class TenantSecurityAutoConfiguration {

    @Bean
    public FilterRegistrationBean<TenantSecurityWebFilter> tenantSecurityWebFilter(
            TenantProperties tenantProperties,
            TenantFrameworkService tenantFrameworkService,
            ApplicationContext ctx) {
        Set<String> ignoreUrls = getTenantIgnoreUrls(ctx);
        FilterRegistrationBean<TenantSecurityWebFilter> registration =
                new FilterRegistrationBean<>();
        registration.setFilter(
                new TenantSecurityWebFilter(tenantProperties, ignoreUrls, tenantFrameworkService));
        registration.setOrder(WebFilterOrderEnum.TENANT_SECURITY_FILTER);
        return registration;
    }

    /** 获取带有 {@link TenantIgnore} 注解的 Controller 接口的 URL 集合 */
    private Set<String> getTenantIgnoreUrls(ApplicationContext ctx) {
        Set<String> ignoreUrls = new HashSet<>();
        try {
            RequestMappingHandlerMapping mapping = ctx.getBean(RequestMappingHandlerMapping.class);
            Map<RequestMappingInfo, HandlerMethod> handlerMethods = mapping.getHandlerMethods();
            for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMethods.entrySet()) {
                HandlerMethod handlerMethod = entry.getValue();
                if (!handlerMethod.hasMethodAnnotation(TenantIgnore.class)
                        && !handlerMethod.getBeanType().isAnnotationPresent(TenantIgnore.class)) {
                    continue;
                }
                if (entry.getKey().getPathPatternsCondition() != null) {
                    entry.getKey()
                            .getPathPatternsCondition()
                            .getPatterns()
                            .forEach(p -> ignoreUrls.add(p.getPatternString()));
                }
            }
        } catch (Exception ignored) {
            // ApplicationContext 可能尚未就绪
        }
        return ignoreUrls;
    }
}
