package io.adana.infinite.framework.common.system.permission;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.permission.dto.DeptDataPermissionRespDTO;

public interface PermissionCommonApi {

    BaseResponse<Boolean> hasAnyPermissions(Long userId, String... permissions);

    BaseResponse<Boolean> hasAnyRoles(Long userId, String... roles);

    BaseResponse<DeptDataPermissionRespDTO> getDeptDataPermission(Long userId);
}
