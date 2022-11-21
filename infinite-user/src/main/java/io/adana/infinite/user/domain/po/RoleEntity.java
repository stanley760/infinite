package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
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
@ApiModel(value = "角色实体", description = "用户角色")
public class RoleEntity extends Model<RoleEntity> {

    @ApiModelProperty("角色编码")
    @TableField("role_code")
    private String roleCode;

    @ApiModelProperty("角色名称")
    @TableField("role_name")
    private String roleName;
    /**
     * 数据可见范围：4.所有数据；3.自定义数据； 2.本部门数据  1.本部门及以下数据  0.本人可见
     */
    @ApiModelProperty(value = "数据范围", allowableValues = "0: 本人可见; 1: 本部门及以下数据; 2: 本部门数据; 3: 自定义数据; 4: 所有数据;")
    @TableField("data_scope")
    private String dataScope;

    @ApiModelProperty("角色排序")
    @TableField("sort")
    private String sort;

    @TableField("description")
    private String description;
}
