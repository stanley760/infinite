package io.adana.infinite.framework.common.config;

import io.adana.infinite.framework.common.domain.enums.WebFilterOrderEnum;
import io.adana.infinite.framework.common.log.TraceContextFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * Trace 上下文自动配置。
 *
 * <p>参照 yudao {@code YudaoTracerAutoConfiguration} 的 {@code TraceFilter} 注册模式， 但去掉
 * {@code @BizTrace} 注解 + AOP 切面这一高侵入部分，仅保留无侵入的 HTTP 入口 traceId 透传。
 *
 * <p>把已有的 {@link TraceContextFilter}（此前为孤儿类，未注册为 Bean） 通过 {@link FilterRegistrationBean} 装配到 Spring
 * 容器，order 取 {@link WebFilterOrderEnum#TRACE_FILTER}（{@code Integer.MIN_VALUE + 1}）， 保证在
 * RequestBodyCacheFilter / TenantContextFilter / ApiAccessLogFilter / SecurityFilter 之前执行， 让 MDC
 * 在所有后续 过滤器、拦截器、Controller、logback 输出中可用。
 *
 * <p>跨服务 Dubbo 透传由 {@code ContextPropagationConsumerFilter} / {@code
 * ContextPropagationProviderFilter} 通过 Dubbo SPI（attachment {@code x-trace-id}）独立完成，与本配置无关。
 *
 * <p>仅 servlet web 应用生效：reactive 网关使用 {@code ReactiveTraceContextFilter}， 不加载本类。
 *
 * @author stanley
 */
@AutoConfiguration
@ConditionalOnClass(name = "jakarta.servlet.Filter")
@ConditionalOnProperty(
        prefix = "infinite.trace",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true)
public class InfiniteTraceAutoConfiguration {

    /**
     * 注册 {@link TraceContextFilter}。
     *
     * <p>使用 {@link FilterRegistrationBean} 而非 {@code @Component}，是为了显式指定 order， 保证 traceId 在 MDC
     * 中的写入早于所有依赖它的过滤器/日志输出。
     */
    @Bean
    public FilterRegistrationBean<TraceContextFilter> traceContextFilterRegistration() {
        FilterRegistrationBean<TraceContextFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new TraceContextFilter());
        registration.setName("traceContextFilter");
        registration.setOrder(WebFilterOrderEnum.TRACE_FILTER);
        registration.addUrlPatterns("/*");
        return registration;
    }
}
