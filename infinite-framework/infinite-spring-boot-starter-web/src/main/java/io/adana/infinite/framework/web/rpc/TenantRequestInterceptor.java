package io.adana.infinite.framework.web.rpc;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.web.context.TenantContextHolder;

/**
 * 多租户 Feign RequestInterceptor
 *
 * <p>Feign 请求时，将 {@link TenantContextHolder} 中的租户编号设置到 Header 中， 透传给被调用的服务。
 *
 * @author stanley
 */
public class TenantRequestInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate requestTemplate) {
        Long tenantId = TenantContextHolder.getTenantId();
        if (tenantId != null) {
            requestTemplate.header(RpcConstant.HEADER_TENANT_ID, String.valueOf(tenantId));
        }
    }
}
