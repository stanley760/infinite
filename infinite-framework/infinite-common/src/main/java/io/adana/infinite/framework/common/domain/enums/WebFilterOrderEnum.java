package io.adana.infinite.framework.common.domain.enums;

/**
 * Web 过滤器顺序的枚举类，保证过滤器按照符合我们的预期
 *
 * <p>考虑到每个 starter 都需要用到该工具类，所以放到 common 模块下的 enum 包下
 *
 * @author stanley
 */
public interface WebFilterOrderEnum {

    /** 跨域（CORS）已统一由 infinite-gateway 作为唯一出口处理， 下游服务不再注册 CorsFilter；此常量仅作为后续 Filter 的排序基准保留 */
    int CORS_FILTER = Integer.MIN_VALUE;

    int TRACE_FILTER = CORS_FILTER + 1;

    // 必须在 REQUEST_BODY_CACHE_FILTER 之前执行，
    // 确保 RequestBodyCacheFilter 缓存的是解压后的 body，下游 filter/controller 能正确读取
    int GZIP_FILTER = Integer.MIN_VALUE + 100;

    int REQUEST_BODY_CACHE_FILTER = Integer.MIN_VALUE + 500;

    // OrderedRequestContextFilter 默认为 -105，用于国际化上下文等等
    // 需要保证在 ApiAccessLogFilter 前面
    int TENANT_CONTEXT_FILTER = -104;
    // 需要保证在 RequestBodyCacheFilter 后面
    int API_ACCESS_LOG_FILTER = -103;

    // Spring Security Filter 默认为 -100，可见
    // org.springframework.boot.autoconfigure.security.SecurityProperties 配置属性类
    // 需要保证在 Spring Security 过滤器后面
    int TENANT_SECURITY_FILTER = -99;
}
