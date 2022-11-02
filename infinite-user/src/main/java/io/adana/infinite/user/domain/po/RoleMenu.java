package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * @author sakura
 * @date 2020/8/6 18:33
 * @description
 */
@FluentMybatis(table = "t_role_menu")
@Accessors(chain = true)
@Data
public class RoleMenu implements Serializable {


    private static final long serialVersionUID = 3478191449729334785L;

    private Long id;

    @TableField("f_role_id")
    private Long roleId;

    @TableField("f_menu_id")
    private Long menuId;
}
