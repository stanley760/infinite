package io.adana.infinite.system.domain.po;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.web.domain.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 菜单实体类
 * <p>
 * 系统中的菜单定义，支持树形结构，包含目录、菜单、按钮三种类型
 * </p>
 *
 * @author sakura
 * @date 2020/8/6 17:59
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_menu", schema = "infinite")
@Schema(description = "菜单实体")
public class MenuEntity extends BaseEntity<MenuEntity> {

    @Schema(description = "菜单名称")
    @Column("menu_name")
    private String menuName;

    @Schema(description = "父级菜单ID（一级菜单的ID为0）")
    @Column("parent_id")
    private Long parentId;

    @Schema(description = "父级菜单名称")
    @Column("parent_name")
    private String parentName;

    @Schema(description = "菜单排序")
    @Column("sort")
    private Integer sort;

    @Schema(description = "菜单路径（前端路由路径）")
    @Column("url")
    private String url;

    @Schema(description = "菜单路由名称")
    @Column("route_name")
    private String routeName;

    @Schema(description = "组件路径")
    @Column("component")
    private String component;

    @Schema(description = "授权标识（多个使用英文逗号分隔，如：user:add,user:update）")
    @Column("perms")
    private String perms;

    @Schema(description = "菜单类型：0-目录，1-菜单，2-按钮")
    @Column("type")
    private Integer type;

    @Schema(description = "菜单图标")
    @Column("icon")
    private String icon;

    @Schema(description = "是否可见：0-隐藏，1-显示")
    @Column("visible")
    private Integer visible;

    @Schema(description = "是否缓存：0-不缓存，1-缓存")
    @Column("is_cache")
    private Integer isCache;

    @Schema(description = "是否外链：0-否，1-是")
    @Column("is_frame")
    private Integer isFrame;

    @Schema(description = "外链地址")
    @Column("link")
    private String link;

    @Schema(description = "菜单状态：0-停用，1-正常")
    @Column("status")
    private Integer status;
}
