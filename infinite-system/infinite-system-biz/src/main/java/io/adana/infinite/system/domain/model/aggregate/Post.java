package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.system.domain.model.valueobject.PostId;
import java.time.LocalDateTime;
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
    private PostId postId;
    private final String code;

    // ===== 基本属性 =====
    private String name;
    private Integer sort;
    private String remark;

    // ===== 构造 =====

    private Post(String code, String name) {
        super();
        this.code = code;
        this.name = name;
        this.sort = 0;
        // 默认启用（由基类 AggregateRoot 初始化 status）
    }

    // ===== 工厂方法 =====

    /**
     * 创建新岗位
     *
     * <p>岗位ID 由持久化层（MyBatis-Flex {@code @Id} 生成器）在 insert 时自动生成， insert 后通过 {@link
     * #assignId(PostId)} 回填到聚合根。
     *
     * @param code 岗位编码
     * @param name 岗位名称
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 岗位聚合根
     */
    public static Post create(String code, String name, Long creatorId, String creatorName) {
        Post post = new Post(code, name);
        post.initCreator(creatorId, creatorName);
        return post;
    }

    /**
     * 回填岗位ID
     *
     * <p>仅在持久化层 insert 成功后调用，将 MyBatis-Flex 自动生成的 ID 回填到聚合根。 重复调用会抛出异常。
     *
     * @param postId 岗位ID
     */
    public void assignId(PostId postId) {
        if (this.postId != null) {
            throw new IllegalStateException("PostId already assigned");
        }
        this.postId = postId;
    }

    // ===== 业务行为 =====

    /** 修改岗位名称 */
    public void changeName(String newName) {
        if (newName != null && !newName.equals(this.name)) {
            this.name = newName;
            this.setUpdateTime(LocalDateTime.now());
        }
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
