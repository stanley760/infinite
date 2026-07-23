package io.adana.infinite.system.rpc.tenant;


import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.tenant.TenantCommonApi;
import io.adana.infinite.framework.web.annotation.TenantIgnore;
import io.adana.infinite.system.application.query.TenantQueryHandler;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static io.adana.infinite.framework.common.exception.BaseResponse.success;

/**
 * @author stanley
 */
@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class TenantRpcServiceImpl implements TenantCommonApi {

    @Resource
    private TenantQueryHandler queryHandler;

    @Override
    @TenantIgnore // 防止递归。避免调用 /rpc-api/system/tenant/valid 接口时，又去触发 /rpc-api/system/tenant/valid 去校验
    public BaseResponse<List<Long>> getTenantIdList() {
        return success(queryHandler.getTenantIdList());
    }

    @Override
    @TenantIgnore // 获得租户列表的时候，无需传递租户编号
    public BaseResponse<Boolean> validTenant(Long id) {
        queryHandler.validTenant(id);
        return success(true);
    }

}
