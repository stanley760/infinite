package io.adana.infinite.system.domain.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.system.domain.exception.PermissionDomainException;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.PermissionRepository;
import io.adana.infinite.system.domain.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 权限领域服务
 * <p>
 * 处理跨聚合根的权限相关业务逻辑，包括：
 * 1. 权限校验
 * 2. 权限查询
 * 3. 权限继承
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PermissionDomainService {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;

    /**
     * 检查用户是否拥有指定权限
     * <p>
     * 支持权限继承，如果用户拥有父角色的权限，则视为拥有该权限
     * </p>
     *
     * @param userId         用户ID
     * @param permissionCode 权限编码
     * @return 是否拥有权限
     */
    public boolean hasPermission(UserId userId, String permissionCode) {
        return permissionRepository.hasPermission(userId.getValue(), permissionCode);
    }

    /**
     * 检查用户是否拥有任意指定权限
     *
     * @param userId          用户ID
     * @param permissionCodes 权限编码列表
     * @return 是否拥有任意权限
     */
    public boolean hasAnyPermission(UserId userId, List<String> permissionCodes) {
        return permissionRepository.hasAnyPermission(userId.getValue(), permissionCodes);
    }

    /**
     * 检查用户是否拥有所有指定权限
     *
     * @param userId          用户ID
     * @param permissionCodes 权限编码列表
     * @return 是否拥有所有权限
     */
    public boolean hasAllPermissions(UserId userId, List<String> permissionCodes) {
        return permissionRepository.hasAllPermissions(userId.getValue(), permissionCodes);
    }

    /**
     * 获取用户的所有权限编码
     * <p>
     * 包含用户直接拥有的权限和通过角色继承获得的权限
     * </p>
     *
     * @param userId 用户ID
     * @return 权限编码列表
     */
    public List<String> getUserPermissions(UserId userId) {
        return permissionRepository.getUserPermissionCodes(userId.getValue());
    }

    /**
     * 验证用户权限
     * <p>
     * 如果用户没有权限，抛出异常
     * </p>
     *
     * @param userId         用户ID
     * @param permissionCode 权限编码
     */
    public void checkPermission(UserId userId, String permissionCode) {
        Asserts.isTrue(hasPermission(userId, permissionCode))
                .throwException(PermissionDomainException.PERMISSION_DENIED);
    }

    /**
     * 验证用户是否拥有任意指定权限
     * <p>
     * 如果用户没有任意权限，抛出异常
     * </p>
     *
     * @param userId          用户ID
     * @param permissionCodes 权限编码列表
     */
    public void checkAnyPermission(UserId userId, List<String> permissionCodes) {
        Asserts.isTrue(hasAnyPermission(userId, permissionCodes))
                .throwException(PermissionDomainException.PERMISSION_DENIED);
    }

    /**
     * 验证用户是否拥有所有指定权限
     * <p>
     * 如果用户没有所有权限，抛出异常
     * </p>
     *
     * @param userId          用户ID
     * @param permissionCodes 权限编码列表
     */
    public void checkAllPermissions(UserId userId, List<String> permissionCodes) {
        Asserts.isTrue(hasAllPermissions(userId, permissionCodes))
                .throwException(PermissionDomainException.PERMISSION_DENIED);
    }

    /**
     * 获取用户的数据权限范围
     * <p>
     * 返回用户拥有最大权限范围的数据范围
     * </p>
     *
     * @param userId 用户ID
     * @return 数据权限范围
     */
    public Integer getUserDataScope(UserId userId) {
        // TODO: 实现获取用户数据权限范围的逻辑
        // 需要从用户角色中获取最大的数据权限范围
        return 0; // 默认返回本人可见
    }

    /**
     * 获取用户可访问的部门ID列表
     * <p>
     * 根据数据权限范围返回可访问的部门ID列表
     * </p>
     *
     * @param userId 用户ID
     * @return 部门ID列表
     */
    public List<Long> getUserAccessibleDeptIds(UserId userId) {
        // TODO: 实现获取用户可访问部门ID列表的逻辑
        return List.of();
    }
}
