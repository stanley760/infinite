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
 * @author sakura
 * @description: 角色与部门关系类，获取部门层级的数据权限
 * @datetime 2022-11-30 10:44
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@TableName(value = "t_role_menu", schema = "infinite")
@ApiModel(value = "角色部门关联表", description = "角色与部门关系")
public class RoleDeptEntity extends BaseEntity<RoleDeptEntity> implements Serializable {

    private static final long serialVersionUID = -4114204709751455447L;

    @ApiModelProperty("角色主键id")
    @TableField("role_id")
    private Long roleId;

    @ApiModelProperty("部门主键id")
    @TableField("dept_id")
    private Long deptId;
}
