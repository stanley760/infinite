package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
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
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName(value = "t_menu", schema = "infinite")
@ApiModel(value = "菜单实体", description = "权限系统中的资源")
public class MenuEntity extends Model<MenuEntity> {

    /**
     * the menu name.
     */
    @ApiModelProperty("菜单名称")
    @TableField("menu_name")
    private String menuName;

    @ApiModelProperty(value = "父级菜单id", allowableValues = "一级菜单的id为0")
    @TableField("parent_id")
    private Long parentId;

    @ApiModelProperty("父级菜单名称")
    @TableField("parent_name")
    private String parentName;

    @ApiModelProperty("菜单排序")
    @TableField("sort_num")
    private Integer sortNum;

    /**
     * the menu's path.
     */
    @ApiModelProperty("菜单url")
    @TableField("url")
    private String url;

    @ApiModelProperty(value = "授权标识[多个使用英文逗号,分隔]", allowableValues = "user:add,user:update")
    @TableField("perms")
    private String perms;

    @ApiModelProperty(value = "菜单类型", allowableValues = "0:目录; 1:菜单; 2:按钮")
    @TableField("type")
    private Integer type;

    /**
     * the menu's icon.
     */
    @ApiModelProperty("菜单图标")
    @TableField("icon")
    private String icon;

    /**
     * 0: 无效； 1: 有效
     */
    @ApiModelProperty(value = "菜单状态", allowableValues = "0: 无效; 1: 有效;")
    @TableField("status")
    private Integer status;

    /**
     * 0:隐藏； 1: 显示
     */
    @ApiModelProperty(value = "是否可见",allowableValues = "0:隐藏; 1: 显示;")
    @TableField("visible")
    private Integer visible;
}
