package io.adana.infinite.user.domain.po;

import cn.org.atool.fluent.mybatis.annotation.FluentMybatis;
import cn.org.atool.fluent.mybatis.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.adana.infinite.common.web.domain.po.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author sakura
 * @date 2020/8/6 17:59
 * @description <pre>
 *     the entity of menu
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@FluentMybatis(table = "t_resource")
public class ResourcePO extends BaseEntity {

    /**
     * the menu name.
     */
    @TableField("name")
    @NotBlank(message = "菜单名称不能为空")
    private String name;
    /**
     * the menu's icon.
     */
    @JsonIgnore
    @TableField("url")
    private String url;

    /**
     * the permission which need to access some interface address.
     */
    private List<PermissionPO> permissions;
}
