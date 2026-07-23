package io.adana.infinite.framework.common.system.tenant;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import java.util.List;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 多租户 API 降级工厂
 *
 * @author stanley
 */
@Component
public class TenantCommonApiFallbackFactory implements FallbackFactory<TenantCommonApi> {

    @Override
    public TenantCommonApi create(Throwable cause) {
        return new TenantCommonApi() {
            @Override
            public BaseResponse<List<Long>> getTenantIdList() {
                throw new ServerException(
                        "system服务 ---- 获得所有租户编号接口 ---- 服务降级: " + cause.getCause(), cause);
            }

            @Override
            public BaseResponse<Boolean> validTenant(Long id) {
                throw new ServerException(
                        "system服务 ---- 校验租户是否合法接口 ---- 服务降级: " + cause.getCause(), cause);
            }
        };
    }
}
