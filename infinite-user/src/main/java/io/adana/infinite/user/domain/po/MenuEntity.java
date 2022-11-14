package io.adana.infinite.user.domain.po;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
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
public class MenuEntity extends Model<MenuEntity> {

    /**
     * the menu name.
     */
    @TableField("menu_name")
    private String menuName;

    @TableField("parent_id")
    private Long parentId;

    @TableField("parent_name")
    private String parentName;

    @TableField("sort_num")
    private Integer sortNum;

    /**
     * the menu's path.
     */
    @TableField("url")
    private String url;

    /**
     * the menu's icon.
     */
    @TableField("icon")
    private String icon;

    /**
     * 0: 无效； 1: 有效
     */
    @TableField("status")
    private Integer status;

    /**
     *  0:隐藏； 1: 显示
     */
    @TableField("visible")
    private Integer visible;
}
