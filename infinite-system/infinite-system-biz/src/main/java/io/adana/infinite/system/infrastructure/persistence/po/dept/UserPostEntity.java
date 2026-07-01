package io.adana.infinite.system.infrastructure.persistence.po.dept;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 用户和岗位关联
 *
 * @author ruoyi
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Table(value = "t_post", schema = "infinite")
@Schema(description = "用户和岗位关联信息")
public class UserPostEntity extends BaseEntity<UserPostEntity> {

    /**
     * 用户 ID
     * <p>
     * 关联 {@link io.adana.infinite.system.infrastructure.persistence.po.user.UserEntity#getId()}
     */
    @Schema(description = "用户 ID")
    @Column("user_id")
    private Long userId;
    /**
     * 岗位 ID
     * <p>
     * 关联 {@link PostEntity#getId()}
     */
    @Schema(description = "岗位 ID")
    @Column("post_id")
    private Long postId;

}
