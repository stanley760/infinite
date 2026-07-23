package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;

/**
 * 部门聚合根
 *
 * <p>部门聚合的核心实体，支持树形结构（通过 parentId 关联）。
 *
 * @author stanley
 */
@Getter
public class Dept extends AggregateRoot {

    // ===== 标识 =====
    private final DeptId deptId;

    // ===== 基本属性 =====
    private String name;
    private Long parentId;
    private Integer sort;
    private Long leaderUserId;
    private String phone;
    private String email;
    private Integer status;

    // ===== 子部门（树形结构，非持久化） =====
    private transient List<Dept> children;

    // ===== 构造 =====

    private Dept(DeptId deptId, String name, Long parentId) {
        super();
        this.deptId = deptId;
        this.name = name;
        this.parentId = parentId != null ? parentId : 0L;
        this.sort = 0;
        this.status = CommonStatusEnum.ENABLE.getStatus(); // 默认启用
        this.children = new ArrayList<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新部门
     *
     * @param deptId 部门ID
     * @param name 部门名称
     * @param parentId 父部门ID
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 部门聚合根
     */
    public static Dept create(
            DeptId deptId, String name, Long parentId, Long creatorId, String creatorName) {
        Dept dept = new Dept(deptId, name, parentId);
        dept.initCreator(creatorId, creatorName);
        return dept;
    }

    // ===== 业务行为 =====

    /** 更新部门基本信息 */
    public void updateBasicInfo(
            String name, Integer sort, Long leaderUserId, String phone, String email) {
        if (name != null) this.name = name;
        if (sort != null) this.sort = sort;
        if (leaderUserId != null) this.leaderUserId = leaderUserId;
        if (phone != null) this.phone = phone;
        if (email != null) this.email = email;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 修改状态 */
    public void changeStatus(Integer status) {
        if (status != null
                && !CommonStatusEnum.isEnable(status)
                && !CommonStatusEnum.isDisable(status)) {
            throw new IllegalArgumentException(
                    "状态值不合法，仅支持: " + Arrays.toString(CommonStatusEnum.ARRAYS));
        }
        this.status = status != null ? status : CommonStatusEnum.ENABLE.getStatus();
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 设置负责人 */
    public void setLeader(Long leaderUserId) {
        this.leaderUserId = leaderUserId;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 添加子部门 */
    public void addChild(Dept child) {
        if (child != null) {
            if (this.children == null) {
                this.children = new ArrayList<>();
            }
            this.children.add(child);
        }
    }

    /** 设置子部门列表 */
    public void setChildren(List<Dept> children) {
        this.children = children != null ? children : new ArrayList<>();
    }

    /** 是否为根部门 */
    public boolean isRoot() {
        return this.parentId == null || this.parentId == 0L;
    }

    /** 是否启用 */
    public boolean isEnabled() {
        return !isDeleted() && CommonStatusEnum.isEnable(this.status);
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public Dept setSort(Integer sort) {
        this.sort = sort;
        return this;
    }

    public Dept setLeaderUserId(Long leaderUserId) {
        this.leaderUserId = leaderUserId;
        return this;
    }

    public Dept setPhone(String phone) {
        this.phone = phone;
        return this;
    }

    public Dept setEmail(String email) {
        this.email = email;
        return this;
    }

    public Dept setStatus(Integer status) {
        this.status = status;
        return this;
    }
}
