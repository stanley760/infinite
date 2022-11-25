package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author simon
 * @date 2020/8/6 18:10
 * @description <pre>
 *     the entity of the relation which is user and role.
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName(value = "t_user_role", schema = "infinite")
@ApiModel(value = "用户角色关联表", description = "用户与角色id关联关系")
public class UserRoleEntity extends BaseEntity<UserRoleEntity> implements Serializable {


    private static final long serialVersionUID = -754178785818038420L;

    @ApiModelProperty("用户主键id")
    @TableField("user_id")
    private Long userId;

    @ApiModelProperty("角色主键id")
    @TableField("role_id")
    private Long roleId;
}
