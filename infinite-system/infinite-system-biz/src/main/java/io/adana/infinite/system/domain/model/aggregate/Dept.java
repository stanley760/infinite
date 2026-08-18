package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.StatusAggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
public class Dept extends StatusAggregateRoot {
    public static final long PARENT_ID_ROOT = 0L;
    // ===== 标识 =====
    private DeptId deptId;

    // ===== 基本属性 =====
    private String name;
    private final Long parentId;
    private Integer sort;
    private Long leaderUserId;
    private String phone;
    private String email;

    // ===== 子部门（树形结构，非持久化） =====
    private transient List<Dept> children;

    // ===== 构造 =====

    private Dept(String name, Long parentId) {
        super();
        this.name = name;
        this.parentId = parentId != null ? parentId : PARENT_ID_ROOT;
        this.sort = 0;
        // 默认启用（由基类 StatusAggregateRoot 初始化 status）
        this.children = new ArrayList<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新部门
     *
     * <p>部门ID 由持久化层（MyBatis-Flex {@code @Id} 生成器）在 insert 时自动生成， insert 后通过 {@link
     * #assignId(DeptId)} 回填到聚合根。
     *
     * @param name 部门名称
     * @param parentId 父部门ID
     * @return 部门聚合根
     */
    public static Dept create(String name, Long parentId) {

        return new Dept(name, parentId);
    }

    /**
     * 回填部门ID
     *
     * <p>仅在持久化层 insert 成功后调用，将 MyBatis-Flex 自动生成的 ID 回填到聚合根。 重复调用会抛出异常，防止误用。
     *
     * @param deptId 部门ID
     */
    public void assignId(DeptId deptId) {
        if (this.deptId != null) {
            throw new IllegalStateException("DeptId already assigned");
        }
        this.deptId = deptId;
    }

    // ===== 业务行为 =====

    /** 更新部门基本信息 */
    public void updateBasicInfo(
            String name, Integer sort, Long leaderUserId, String phone, String email) {
        if (name != null) {
            this.name = name;
        }
        if (sort != null) {
            this.sort = sort;
        }
        if (leaderUserId != null) {
            this.leaderUserId = leaderUserId;
        }
        if (phone != null) {
            this.phone = phone;
        }
        if (email != null) {
            this.email = email;
        }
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
        return this.parentId == null || this.parentId == PARENT_ID_ROOT;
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
