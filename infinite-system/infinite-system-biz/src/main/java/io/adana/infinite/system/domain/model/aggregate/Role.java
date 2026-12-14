package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.framework.web.domain.aggregate.StatusAggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.dto.enums.DataScopeEnum;
import java.time.LocalDateTime;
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
public class Role extends StatusAggregateRoot {

    /** 系统管理员角色编码：拥有该角色的用户直接通过所有功能权限校验 */
    public static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";

    /** 租户管理员角色编码：平台创建租户时，为租户管理员账号自动创建的角色 */
    public static final String TENANT_ADMIN_CODE = "tenant_admin";

    private final String code;
    // ===== 标识 =====
    private RoleId roleId;
    // ===== 基本属性 =====
    private String name;
    private Integer sort;
    private DataScopeEnum dataScope;
    private Set<Long> dataScopeDeptIds;
    private Integer type;
    private String remark;

    // ===== 构造 =====

    private Role(String code, String name) {
        super();
        this.code = code;
        this.name = name;
        this.sort = 0;
        this.dataScope = DataScopeEnum.SELF;
        // 默认启用（由基类 StatusAggregateRoot 初始化 status）
        // 2-自定义
        this.type = 2;
    }

    // ===== 工厂方法 =====

    /**
     * 创建新角色
     *
     * <p>角色ID 由持久化层（MyBatis-Flex {@code @Id} 生成器）在 insert 时自动生成， insert 后通过 {@link
     * #assignId(RoleId)} 回填到聚合根。
     *
     * @param code 角色编码
     * @param name 角色名称
     * @return 角色聚合根
     */
    public static Role create(String code, String name) {
        return new Role(code, name);
    }

    /**
     * 回填角色ID
     *
     * <p>仅在持久化层 insert 成功后调用，将 MyBatis-Flex 自动生成的 ID 回填到聚合根。 重复调用会抛出异常。
     *
     * @param roleId 角色ID
     */
    public void assignId(RoleId roleId) {
        if (this.roleId != null) {
            throw new IllegalStateException("RoleId already assigned");
        }
        this.roleId = roleId;
    }

    // ===== 业务行为 =====

    /** 修改角色名称 */
    public void changeName(String newName) {
        if (newName != null && !newName.equals(this.name)) {
            this.name = newName;
            this.setUpdateTime(LocalDateTime.now());
        }
    }

    /** 系统内置角色不能禁用 */
    @Override
    protected void onStatusChanging(Integer currentStatus, Integer newStatus) {
        if (this.type == 1 && CommonStatusEnum.isDisable(newStatus)) {
            throw new IllegalStateException("系统内置角色不能禁用");
        }
    }

    /** 修改数据权限范围 */
    public void changeDataScope(DataScopeEnum newDataScope, Set<Long> deptIds) {
        this.dataScope = newDataScope;
        this.dataScopeDeptIds = deptIds;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 逻辑删除 */
    @Override
    public void delete() {
        if (this.type == 1) {
            throw new IllegalStateException("系统内置角色不能删除");
        }
        super.delete();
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
