package io.adana.infinite.common.system.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.adana.infinite.common.dependencies.domain.po.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author ywb
 * @description: 角色与菜单关系
 * @datetime 2022-11-28 17:19
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName(value = "t_role_menu", schema = "infinite")
@ApiModel(value = "角色菜单关联表", description = "角色与菜单关系")
public class RoleMenuEntity extends BaseEntity<UserRoleEntity> implements Serializable {

    private static final long serialVersionUID = -1189929955066400632L;

    @ApiModelProperty("角色主键id")
    @TableField("role_id")
    private Long roleId;

    @ApiModelProperty("菜单主键id")
    @TableField("menu_id")
    private Long menuId;

}
