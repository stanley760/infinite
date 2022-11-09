package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author sakura
 * @date 2020/8/6 18:02
 * @description the entity of permission
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@FluentMybatis(table = "t_permission")
public class PermissionPO extends BaseEntity {

    @TableField("name")
    private String name;
}
