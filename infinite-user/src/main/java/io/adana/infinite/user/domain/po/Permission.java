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
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@FluentMybatis(table = "t_permission")
public class Permission extends BaseEntity {

    @TableField("f_parent_pid")
    private Long parentPid;

    @TableField("f_permission_name")
    private String permsName;

    @TableField("f_permission_value")
    private String permsVal;

    @TableField("f_icon")
    private String icon;

    @TableField("f_type")
    private Integer type;

    @TableField("f_url")
    private String url;

    @TableField("f_order_num")
    private Integer orderNum;

}
