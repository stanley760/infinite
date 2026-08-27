package io.adana.infinite.gateway.filter.loadbalancer;

import static org.springframework.cloud.gateway.support.ServerWebExchangeUtils.*;

import io.adana.infinite.framework.common.domain.consts.GrayConstants;
import io.adana.infinite.gateway.gray.GrayRouteResolver;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.*;
import org.springframework.cloud.gateway.config.GatewayLoadBalancerProperties;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.ReactiveLoadBalancerClientFilter;
import org.springframework.cloud.gateway.support.DelegatingServiceInstance;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 灰度负载均衡全局过滤器。
 *
 * <p>拦截 URI scheme 为 {@code grayLb://} 的路由请求，使用 {@link GrayLoadBalancer} 替代默认的 RoundRobin 负载均衡策略：先经
 * {@link GrayRouteResolver} 计算灰度决策（显式 header[version] / force 白名单 / 权重随机），再按决策版本筛选实例并支持 STRICT
 * 严格回退。命中决策时，将目标版本写入下游请求头 {@code x-gray-version}、回显到响应头，并按 serviceId/version/source 维度累加指标 {@code
 * gateway.gray.requests}。未命中决策时（无规则/未启用），剥除客户端自带的 {@code x-gray-version} 请求头，防止部署 下游接力（web starter
 * + infiniteGray LB）后客户端伪造该头绕过网关自选灰度版本；tag 头为既有开发者隔离机制，不做处理。
 *
 * <p>由于 {@link ReactiveLoadBalancerClientFilter#choose} 是 private 方法，无法重写， 因此复制其核心逻辑并替换 choose 实现。
 *
 * <p>使用方式：路由 URI 使用 {@code grayLb://服务名} 代替 {@code lb://服务名}：
 *
 * <pre>
 *   uri: grayLb://infinite-system   # 走灰度负载均衡
 *   uri: lb://infinite-system        # 走默认负载均衡
 * </pre>
 *
 * @author stanley
 */
@Component
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings({"JavadocReference", "unchecked", "ConstantConditions"})
public class GrayReactiveLoadBalancerClientFilter implements GlobalFilter, Ordered {

    /** 灰度路由的 URI scheme 标识 */
    private static final String GRAY_SCHEME = "grayLb";

    private final LoadBalancerClientFactory clientFactory;
    private final GatewayLoadBalancerProperties properties;

    /** 灰度路由决策器：计算本次请求的目标版本与回退策略 */
    private final GrayRouteResolver grayRouteResolver;

    /** 指标注册器（ObjectProvider 兼容无监控环境，取不到时静默跳过指标上报） */
    private final ObjectProvider<MeterRegistry> meterRegistryProvider;

    /** 优先级高于默认的 ReactiveLoadBalancerClientFilter， 确保灰度路由先于默认负载均衡器处理。 */
    @Override
    public int getOrder() {
        return ReactiveLoadBalancerClientFilter.LOAD_BALANCER_CLIENT_FILTER_ORDER - 50;
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        URI url = exchange.getAttribute(GATEWAY_REQUEST_URL_ATTR);
        String schemePrefix = exchange.getAttribute(GATEWAY_SCHEME_PREFIX_ATTR);

        // 非 grayLb 请求，交给默认过滤器处理
        if (!isGrayRequest(url, schemePrefix)) {
            return chain.filter(exchange);
        }

        // 记录原始请求 URL
        addOriginalRequestUrl(exchange, url);

        // 准备负载均衡请求
        String serviceId = url.getHost();
        DefaultRequest<RequestDataContext> lbRequest = buildLbRequest(exchange, serviceId);

        // 计算灰度决策（在 filter() 计算一次，经参数透传给 choose/handleResponse，避免重复计算）
        GrayRouteResolver.Decision decision =
                grayRouteResolver
                        .resolve(serviceId, lbRequest.getContext().getClientRequest().getHeaders())
                        .orElse(null);

        // 无灰度决策（未启用/无规则）时剥除客户端自带的 x-gray-version，防止下游接力模式下伪造该头自选灰度版本；
        // 有决策时 handleResponse 会 set 覆盖，无需处理；tag 头不动（既有开发者隔离机制）
        ServerWebExchange sanitizedExchange =
                (decision == null
                                && exchange.getRequest()
                                        .getHeaders()
                                        .containsHeader(GrayConstants.HEADER_GRAY_VERSION))
                        ? exchange.mutate()
                                .request(
                                        builder ->
                                                builder.headers(
                                                        h ->
                                                                h.remove(
                                                                        GrayConstants
                                                                                .HEADER_GRAY_VERSION)))
                                .build()
                        : exchange;

        Set<LoadBalancerLifecycle> lifecycleProcessors = getLifecycleProcessors(serviceId);

        // 选择服务实例并处理结果
        return choose(lbRequest, serviceId, decision, lifecycleProcessors)
                .flatMap(
                        response ->
                                handleResponse(
                                        sanitizedExchange,
                                        chain,
                                        response,
                                        lbRequest,
                                        serviceId,
                                        url,
                                        schemePrefix,
                                        lifecycleProcessors,
                                        decision));
    }

    // ==================== 核心逻辑 ====================

    /** 使用灰度负载均衡器选择服务实例（decision 由 filter() 计算后传入，可能为 null 表示不筛选版本）。 */
    @SuppressWarnings("rawtypes")
    private Mono<Response<ServiceInstance>> choose(
            DefaultRequest<RequestDataContext> lbRequest,
            String serviceId,
            GrayRouteResolver.Decision decision,
            Set<LoadBalancerLifecycle> lifecycleProcessors) {
        GrayLoadBalancer loadBalancer =
                new GrayLoadBalancer(
                        clientFactory.getLazyProvider(serviceId, ServiceInstanceListSupplier.class),
                        serviceId,
                        decision);
        lifecycleProcessors.forEach(lifecycle -> lifecycle.onStart(lbRequest));
        return loadBalancer.choose(lbRequest);
    }

    /** 处理负载均衡选择结果：成功则透传灰度决策（下游请求头 / 响应回显 / 指标）、构建新 URL 继续过滤链，失败则抛出 404。 */
    @SuppressWarnings("rawtypes")
    private Mono<Void> handleResponse(
            ServerWebExchange exchange,
            GatewayFilterChain chain,
            Response<ServiceInstance> response,
            DefaultRequest<RequestDataContext> lbRequest,
            String serviceId,
            URI originalUrl,
            String schemePrefix,
            Set<LoadBalancerLifecycle> lifecycleProcessors,
            GrayRouteResolver.Decision decision) {
        if (!response.hasServer()) {
            lifecycleProcessors.forEach(
                    lifecycle ->
                            lifecycle.onComplete(
                                    new CompletionContext<>(
                                            CompletionContext.Status.DISCARD,
                                            lbRequest,
                                            response)));
            throw NotFoundException.create(
                    properties.isUse404(), "Unable to find instance for " + originalUrl.getHost());
        }

        ServiceInstance instance = response.getServer();

        if (decision != null) {
            String version = decision.version();
            // 1. 决策版本写入下游请求头，供全链路灰度（阶段二）与日志排查使用
            exchange =
                    exchange.mutate()
                            .request(
                                    builder ->
                                            builder.headers(
                                                    h ->
                                                            h.set(
                                                                    GrayConstants
                                                                            .HEADER_GRAY_VERSION,
                                                                    version)))
                            .build();
            // 2. 响应头回显，联调/验收时直接可见命中版本
            exchange.getResponse().getHeaders().set(GrayConstants.HEADER_GRAY_VERSION, version);
            // 3. 指标：按服务/版本/决策来源计数（无 MeterRegistry 环境下静默跳过）
            MeterRegistry meterRegistry = meterRegistryProvider.getIfAvailable();
            if (meterRegistry != null) {
                meterRegistry
                        .counter(
                                "gateway.gray.requests",
                                "serviceId",
                                serviceId,
                                "version",
                                version,
                                "source",
                                decision.source())
                        .increment();
            }
        }

        // 注意：exchange 被 mutate 重建后，需在新 exchange 上重建请求 URL 并重设属性；
        // 另以 final 变量承接，供后续 lambda 捕获
        ServerWebExchange routedExchange = exchange;
        URI requestUrl = buildRequestUrl(routedExchange, instance, originalUrl, schemePrefix);

        // 更新 exchange 属性（mutate 后的 exchange 与原 exchange 共享属性 Map）
        routedExchange.getAttributes().put(GATEWAY_REQUEST_URL_ATTR, requestUrl);
        routedExchange.getAttributes().put(GATEWAY_LOADBALANCER_RESPONSE_ATTR, response);
        lifecycleProcessors.forEach(lifecycle -> lifecycle.onStartRequest(lbRequest, response));

        if (log.isTraceEnabled()) {
            log.trace(
                    "[灰度路由] {} → {}:{}",
                    originalUrl.getHost(),
                    instance.getHost(),
                    instance.getPort());
        }

        // 继续过滤链 + 生命周期回调
        return chain.filter(routedExchange)
                .doOnSuccess(
                        v ->
                                notifyComplete(
                                        lifecycleProcessors,
                                        lbRequest,
                                        routedExchange,
                                        response,
                                        null))
                .doOnError(
                        t ->
                                notifyComplete(
                                        lifecycleProcessors,
                                        lbRequest,
                                        routedExchange,
                                        response,
                                        t));
    }

    // ==================== 辅助方法 ====================

    /** 判断是否为灰度路由请求（URI scheme 为 grayLb）。 */
    private boolean isGrayRequest(URI url, String schemePrefix) {
        if (url == null) {
            return false;
        }
        return GRAY_SCHEME.equals(url.getScheme()) || GRAY_SCHEME.equals(schemePrefix);
    }

    /** 构建负载均衡请求对象。 */
    private DefaultRequest<RequestDataContext> buildLbRequest(
            ServerWebExchange exchange, String serviceId) {
        return new DefaultRequest<>(
                new RequestDataContext(new RequestData(exchange.getRequest()), getHint(serviceId)));
    }

    /** 获取支持的生命周期处理器。 */
    @SuppressWarnings("rawtypes")
    private Set<LoadBalancerLifecycle> getLifecycleProcessors(String serviceId) {
        return LoadBalancerLifecycleValidator.getSupportedLifecycleProcessors(
                clientFactory.getInstances(serviceId, LoadBalancerLifecycle.class),
                RequestDataContext.class,
                ResponseData.class,
                ServiceInstance.class);
    }

    /** 根据选中的服务实例重建请求 URL。 */
    private URI buildRequestUrl(
            ServerWebExchange exchange,
            ServiceInstance instance,
            URI originalUrl,
            String schemePrefix) {
        String scheme =
                (schemePrefix != null)
                        ? originalUrl.getScheme()
                        : (instance.isSecure() ? "https" : "http");
        DelegatingServiceInstance serviceInstance = new DelegatingServiceInstance(instance, scheme);
        return LoadBalancerUriTools.reconstructURI(serviceInstance, exchange.getRequest().getURI());
    }

    /** 获取 LoadBalancer hint 配置。 */
    private String getHint(String serviceId) {
        LoadBalancerProperties lbProperties = clientFactory.getProperties(serviceId);
        Map<String, String> hints = lbProperties.getHint();
        String hint = hints.get(serviceId);
        return hint != null ? hint : hints.getOrDefault("default", "default");
    }

    /** 通知生命周期处理器完成。 */
    @SuppressWarnings("rawtypes")
    private void notifyComplete(
            Set<LoadBalancerLifecycle> lifecycleProcessors,
            DefaultRequest<RequestDataContext> lbRequest,
            ServerWebExchange exchange,
            Response<ServiceInstance> response,
            Throwable throwable) {
        CompletionContext<ResponseData, ServiceInstance, RequestDataContext> context;
        if (throwable != null) {
            context =
                    new CompletionContext<>(
                            CompletionContext.Status.FAILED,
                            throwable,
                            lbRequest,
                            exchange.getAttribute(GATEWAY_LOADBALANCER_RESPONSE_ATTR));
        } else {
            context =
                    new CompletionContext<>(
                            CompletionContext.Status.SUCCESS,
                            lbRequest,
                            exchange.getAttribute(GATEWAY_LOADBALANCER_RESPONSE_ATTR),
                            new ResponseData(
                                    exchange.getResponse(),
                                    new RequestData(exchange.getRequest())));
        }
        lifecycleProcessors.forEach(lifecycle -> lifecycle.onComplete(context));
    }
}
