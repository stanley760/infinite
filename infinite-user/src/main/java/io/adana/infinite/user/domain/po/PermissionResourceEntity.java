package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import cn.org.atool.fluent.mybatis.base.RichEntity;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author sakura
 * @description: the relation table which about permission and resource.
 * @datetime 2022-11-07 15:07
 * @version: 1.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@FluentMybatis(table = "t_permission_resource", schema = "infinite")
public class PermissionResourceEntity extends RichEntity implements Serializable {


    private static final long serialVersionUID = -5948272701534217385L;

    @TableId
    private Long id;

    @ApiModelProperty(value = "权限id")
    @TableField("permission_id")
    private Long permissionId;

    @ApiModelProperty(value = "资源id")
    @TableField("resource_id")
    private Long resourceId;
}
