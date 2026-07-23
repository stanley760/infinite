package io.adana.infinite.framework.data.permission.rpc;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.adana.infinite.framework.data.permission.context.DataPermissionContextHolder;

/**
 * Feign 请求拦截器，传播数据权限上下文到下游服务
 *
 * <p>当当前线程的数据权限被禁用时，通过 HTTP Header 将禁用标记传递给下游服务。
 *
 * @author stanley
 */
public class DataPermissionRequestInterceptor implements RequestInterceptor {

    /** 禁用标记的 Header 名称 */
    public static final String DISABLE_HEADER_NAME = "data-permission-disable";

    @Override
    public void apply(RequestTemplate template) {
        if (DataPermissionContextHolder.isDisabled()) {
            template.header(DISABLE_HEADER_NAME, Boolean.TRUE.toString());
        }
    }
}
