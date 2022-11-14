package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.List;
import java.util.Set;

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
@TableName(value = "t_role", schema = "infinite")
public class RoleEntity extends Model<RoleEntity> {

    @TableField("role_name")
    private String roleName;

    @TableField("permission")
    private String permission;

    @TableField("sort")
    private String sort;

    /**
     * 数据可见范围：4.所有数据；3.自定义数据； 2.本部门数据  1.本部门及以下数据  0.本人可见
     */
    @TableField("data_scope")
    private String dataScope;

    @TableField("menu_ids")
    private List<Long> menuIds;

    @TableField("dept_ids")
    private List<Long> deptIds;

    /**
     * all permissions of which the role belongs.
     */
    private Set<String> permissions;
}
