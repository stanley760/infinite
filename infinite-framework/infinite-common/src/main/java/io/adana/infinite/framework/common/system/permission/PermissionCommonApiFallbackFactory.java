package io.adana.infinite.framework.common.system.permission;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.common.system.permission.dto.DeptDataPermissionRespDTO;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @description:
 * @date 2026-03-04 10:23
 * @version 1.0
 */
@Component
public class PermissionCommonApiFallbackFactory implements FallbackFactory<PermissionCommonApi> {
    @Override
    public PermissionCommonApi create(Throwable cause) {
        return new PermissionCommonApi() {
            @Override
            public BaseResponse<Boolean> hasAnyPermissions(Long userId, String... permissions) {
                throw new ServerException(
                        "system服务 ---- 判断是否有权限接口 ----服务降级: " + cause.getCause(), cause);
            }

            @Override
            public BaseResponse<Boolean> hasAnyRoles(Long userId, String... roles) {
                throw new ServerException(
                        "system服务 ---- 判断是否有角色接口 ----服务降级: " + cause.getCause(), cause);
            }

            @Override
            public BaseResponse<DeptDataPermissionRespDTO> getDeptDataPermission(Long userId) {
                throw new ServerException(
                        "system服务 ---- 获得登陆用户的部门数据权限接口 ----服务降级: " + cause.getCause(), cause);
            }
        };
    }
}
