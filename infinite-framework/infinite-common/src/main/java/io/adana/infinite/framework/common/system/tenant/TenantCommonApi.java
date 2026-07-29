package io.adana.infinite.framework.common.system.tenant;

import io.adana.infinite.framework.common.exception.BaseResponse;
import java.util.List;

public interface TenantCommonApi {

    BaseResponse<List<Long>> getTenantIdList();

    BaseResponse<Boolean> validTenant(Long id);
}
