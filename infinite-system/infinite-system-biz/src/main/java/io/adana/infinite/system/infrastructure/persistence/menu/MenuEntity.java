package io.adana.infinite.system.infrastructure.persistence.menu;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 菜单实体
 *
 * @author stanley
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_menu", schema = "infinite")
public class MenuEntity extends BaseEntity<MenuEntity> {

    @Column("name")
    private String name;

    @Column("permission")
    private String permission;

    @Column("type")
    private Integer type;

    @Column("sort")
    private Integer sort;

    @Column("parent_id")
    private Long parentId;

    @Column("path")
    private String path;

    @Column("icon")
    private String icon;

    @Column("component")
    private String component;

    @Column("component_name")
    private String componentName;

    /** 状态：{@link io.adana.infinite.framework.common.domain.enums.CommonStatusEnum} */
    @Column("status")
    private Integer status;

    @Column("visible")
    private Integer visible;

    @Column("keep_alive")
    private Integer keepAlive;

    @Column("always_show")
    private Integer alwaysShow;
}
