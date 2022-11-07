package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import lombok.Data;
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
@Accessors(chain = true)
@FluentMybatis(table = "t_user_role")
public class UserRolePO implements Serializable {


    private static final long serialVersionUID = -754178785818038420L;

    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("role_id")
    private Long roleId;
}
