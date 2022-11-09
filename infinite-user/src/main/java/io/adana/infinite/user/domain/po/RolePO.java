package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author sakura
 * @date 2020/8/6 17:41
 * @description <pre>
 *     the entity of role
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@FluentMybatis(table = "t_role")
public class RolePO extends BaseEntity {

    @TableField("role_name")
    private String roleName;

    /**
     * all permissions of which the role belongs.
     */
    private List<PermissionPO> permissions;
}
