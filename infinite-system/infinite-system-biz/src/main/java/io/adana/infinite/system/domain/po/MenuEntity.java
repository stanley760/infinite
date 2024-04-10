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
 * @date 2020/8/6 17:59
 * @description <pre>
 *     the entity of menu
 * </pre>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_menu", schema = "infinite")
@ApiModel(value = "菜单实体", description = "权限系统中的资源")
public class MenuEntity extends BaseEntity<MenuEntity> {

    /**
     * the menu name.
     */
    @ApiModelProperty("菜单名称")
    @Column("menu_name")
    private String menuName;

    @ApiModelProperty(value = "父级菜单id", allowableValues = "一级菜单的id为0")
    @Column("parent_id")
    private Long parentId;

    @ApiModelProperty("父级菜单名称")
    @Column("parent_name")
    private String parentName;

    @ApiModelProperty("菜单排序")
    @Column("sort")
    private Integer sort;

    /**
     * the menu's path.
     */
    @ApiModelProperty("菜单url")
    @Column("url")
    private String url;

    @ApiModelProperty(value = "授权标识[多个使用英文逗号,分隔]", allowableValues = "user:add,user:update")
    @Column("perms")
    private String perms;

    @ApiModelProperty(value = "菜单类型", allowableValues = "0:目录; 1:菜单; 2:按钮")
    @Column("type")
    private Integer type;

    /**
     * the menu's icon.
     */
    @ApiModelProperty("菜单图标")
    @Column("icon")
    private String icon;

    /**
     * 0:隐藏； 1: 显示
     */
    @ApiModelProperty(value = "是否可见", allowableValues = "0:隐藏; 1: 显示;")
    @Column("visible")
    private Integer visible;
}
