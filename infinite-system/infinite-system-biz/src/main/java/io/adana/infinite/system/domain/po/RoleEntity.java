package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * @author sakura
 * @date 2020/8/6 17:41
 * @description <pre>
 *     the entity of role
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_role", schema = "infinite")
@ApiModel(value = "角色实体", description = "用户角色")
public class RoleEntity extends BaseEntity<RoleEntity> {

    @ApiModelProperty("角色编码")
    @Column("role_code")
    private String roleCode;

    @ApiModelProperty("角色名称")
    @Column("role_name")
    private String roleName;
    /**
     * 数据可见范围：4.所有数据；3.自定义数据； 2.本部门数据  1.本部门及以下数据  0.本人可见
     */
    @ApiModelProperty(value = "数据范围", allowableValues = "0: 本人可见; 1: 本部门及以下数据; 2: 本部门数据; 3: 自定义数据; 4: 所有数据;")
    @Column("data_scope")
    private String dataScope;

    @ApiModelProperty("角色排序")
    @Column("sort")
    private Integer sort;

    @Column("description")
    private String description;
}
