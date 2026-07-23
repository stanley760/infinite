package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import lombok.Getter;

/**
 * 角色聚合根
 *
 * <p>角色聚合的核心实体。菜单分配通过 {@code t_role_menu} 关联表在应用层管理， 不属于聚合内部。
 *
 * @author stanley
 */
@Getter
public class Role extends AggregateRoot {

    // ===== 标识 =====
    private final RoleId roleId;
    private final String code;

    // ===== 基本属性 =====
    private String name;
    private Integer sort;
    private DataScopeEnum dataScope;
    private Set<Long> dataScopeDeptIds;
    private Integer status;
    private Integer type;
    private String remark;

    // ===== 构造 =====

    private Role(RoleId roleId, String code, String name) {
        super();
        this.roleId = roleId;
        this.code = code;
        this.name = name;
        this.sort = 0;
        this.dataScope = DataScopeEnum.SELF;
        // 默认启用
        this.status = CommonStatusEnum.ENABLE.getStatus();
        // 2-自定义
        this.type = 2;
    }

    // ===== 工厂方法 =====

    /**
     * 创建新角色
     *
     * @param roleId 角色ID
     * @param code 角色编码
     * @param name 角色名称
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 角色聚合根
     */
    public static Role create(
            RoleId roleId, String code, String name, Long creatorId, String creatorName) {
        Role role = new Role(roleId, code, name);
        role.initCreator(creatorId, creatorName);
        return role;
    }

    // ===== 业务行为 =====

    /** 修改角色名称 */
    public void changeName(String newName) {
        if (newName != null && !newName.equals(this.name)) {
            this.name = newName;
            this.setUpdateTime(LocalDateTime.now());
        }
    }

    /** 修改状态 */
    public void changeStatus(Integer newStatus) {
        if (newStatus != null
                && !CommonStatusEnum.isEnable(newStatus)
                && !CommonStatusEnum.isDisable(newStatus)) {
            throw new IllegalArgumentException(
                    "状态值不合法，仅支持: " + Arrays.toString(CommonStatusEnum.ARRAYS));
        }
        if (this.status.equals(newStatus)) {
            return;
        }
        // 系统内置角色不能禁用
        if (this.type == 1 && CommonStatusEnum.isDisable(newStatus)) {
            throw new IllegalStateException("系统内置角色不能禁用");
        }
        this.status = newStatus;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 修改数据权限范围 */
    public void changeDataScope(DataScopeEnum newDataScope, Set<Long> deptIds) {
        this.dataScope = newDataScope;
        this.dataScopeDeptIds = deptIds;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 逻辑删除 */
    @Override
    public void delete(Long deletorId, String deletorName) {
        if (this.type == 1) {
            throw new IllegalStateException("系统内置角色不能删除");
        }
        super.delete(deletorId, deletorName);
    }

    /** 检查角色是否启用 */
    public boolean isEnabled() {
        return !isDeleted() && CommonStatusEnum.isEnable(this.status);
    }

    /** 检查是否为系统内置角色 */
    public boolean isSystemRole() {
        return this.type == 1;
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public Role setSort(Integer sort) {
        this.sort = sort;
        return this;
    }

    public Role setDataScope(DataScopeEnum dataScope) {
        this.dataScope = dataScope;
        return this;
    }

    public Role setDataScopeDeptIds(Set<Long> dataScopeDeptIds) {
        this.dataScopeDeptIds = dataScopeDeptIds;
        return this;
    }

    public Role setStatus(Integer status) {
        this.status = status;
        return this;
    }

    public Role setType(Integer type) {
        this.type = type;
        return this;
    }

    public Role setRemark(String remark) {
        this.remark = remark;
        return this;
    }
}
