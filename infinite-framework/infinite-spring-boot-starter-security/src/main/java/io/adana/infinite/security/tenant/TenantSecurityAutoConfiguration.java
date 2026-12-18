package io.adana.infinite.security.tenant;

import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.common.domain.po.TenantProperties;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.framework.web.service.tenant.TenantFrameworkService;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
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
@Slf4j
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
            // 必须按 bean 名取：Boot 4 同管理端口下 controllerEndpointHandlerMapping 也继承
            // RequestMappingHandlerMapping 且无条件注册，按类型 getBean 会抛
            // NoUniqueBeanDefinitionException（实测），被下面的 catch 吞掉后整个 @TenantIgnore
            // 机制（含 JWKS 端点放行）静默失效。InfiniteWebSecurityConfigurerAdapter 收集
            // @PermitAll 时同样按名取，两处保持一致。
            RequestMappingHandlerMapping mapping =
                    ctx.getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);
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
        } catch (Exception e) {
            // 扫描失败 = 忽略清单为空 = 所有 @TenantIgnore 接口都会被租户过滤器拦截，
            // 必须留痕；静默吞掉会让这类故障无从排障（JWKS 端点曾因此持续返回包装错误 JSON）
            log.warn("[TenantSecurity] 扫描 @TenantIgnore 接口失败，租户忽略清单为空: {}", e.toString());
        }
        return ignoreUrls;
    }
}
