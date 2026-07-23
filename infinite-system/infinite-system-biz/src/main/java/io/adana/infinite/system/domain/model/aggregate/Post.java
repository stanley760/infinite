package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.model.valueobject.PostId;
import java.time.LocalDateTime;
import java.util.Arrays;
import lombok.Getter;

/**
 * 岗位聚合根
 *
 * <p>岗位聚合的核心实体。
 *
 * @author stanley
 */
@Getter
public class Post extends AggregateRoot {

    // ===== 标识 =====
    private final PostId postId;
    private final String code;

    // ===== 基本属性 =====
    private String name;
    private Integer sort;
    private Integer status;
    private String remark;

    // ===== 构造 =====

    private Post(PostId postId, String code, String name) {
        super();
        this.postId = postId;
        this.code = code;
        this.name = name;
        this.sort = 0;
        this.status = CommonStatusEnum.ENABLE.getStatus(); // 默认启用
    }

    // ===== 工厂方法 =====

    /**
     * 创建新岗位
     *
     * @param postId 岗位ID
     * @param code 岗位编码
     * @param name 岗位名称
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 岗位聚合根
     */
    public static Post create(
            PostId postId, String code, String name, Long creatorId, String creatorName) {
        Post post = new Post(postId, code, name);
        post.initCreator(creatorId, creatorName);
        return post;
    }

    // ===== 业务行为 =====

    /** 修改岗位名称 */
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
        this.status = newStatus;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 是否启用 */
    public boolean isEnabled() {
        return !isDeleted() && CommonStatusEnum.isEnable(this.status);
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public Post setSort(Integer sort) {
        this.sort = sort;
        return this;
    }

    public Post setStatus(Integer status) {
        this.status = status;
        return this;
    }

    public Post setRemark(String remark) {
        this.remark = remark;
        return this;
    }
}
