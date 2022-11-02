package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import cn.org.atool.fluent.mybatis.annotation.TableId;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * function description:
 * <pre>
 *      the entity of the relation of which role and dept.
 *  </pre>
 *
 * @author sakura
 * @date 2020/10/21 10:52
 */
@Data
@Accessors(chain = true)
@FluentMybatis(table = "t_role_dept")
public class RoleDept implements Serializable {

    @TableId
    private Long id;

    @TableField("f_role_id")
    private Long roleId;

    @TableField("f_dept_id")
    private Long deptId;
}
