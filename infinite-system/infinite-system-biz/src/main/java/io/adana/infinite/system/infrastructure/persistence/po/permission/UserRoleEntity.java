package io.adana.infinite.system.infrastructure.persistence.po.permission;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serializable;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author simon
 * @date 2020/8/6 18:10
 * @description
 *     <pre>
 *     the entity of the relation which is user and role.
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_user_role", schema = "infinite")
@Schema(description = "用户与角色id关联关系")
public class UserRoleEntity extends BaseEntity<UserRoleEntity> implements Serializable {

    private static final long serialVersionUID = -754178785818038420L;

    @Schema(description = "用户主键id")
    @Column("user_id")
    private Long userId;

    @Schema(description = "角色主键id")
    @Column("role_id")
    private Long roleId;
}
