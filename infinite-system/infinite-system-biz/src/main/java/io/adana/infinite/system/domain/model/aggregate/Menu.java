package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.common.domain.enums.CommonStatusEnum;
import io.adana.infinite.system.domain.model.valueobject.MenuId;
import io.adana.infinite.system.dto.enums.MenuTypeEnum;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;

/**
 * 菜单聚合根
 *
 * <p>菜单聚合的核心实体，支持树形结构（通过 parentId 关联）。
 *
 * @author stanley
 */
@Getter
public class Menu extends AggregateRoot {

    // ===== 标识 =====
    private final MenuId menuId;

    // ===== 基本属性 =====
    private String name;
    private String permission;
    private MenuTypeEnum type;
    private Integer sort;
    private Long parentId;

    // ===== 路由属性 =====
    private String path;
    private String icon;
    private String component;
    private String componentName;

    // ===== 显示属性 =====
    private Integer status;
    private Boolean visible;
    private Boolean keepAlive;
    private Boolean alwaysShow;

    // ===== 子菜单（树形结构，非持久化） =====
    private transient List<Menu> children;

    // ===== 构造 =====

    private Menu(MenuId menuId, String name, Long parentId, MenuTypeEnum type) {
        super();
        this.menuId = menuId;
        this.name = name;
        this.parentId = parentId != null ? parentId : 0L;
        this.type = type;
        this.sort = 0;
        // 默认启用
        this.status = CommonStatusEnum.ENABLE.getStatus();
        this.visible = true;
        this.keepAlive = true;
        this.alwaysShow = true;
        this.children = new ArrayList<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新菜单
     *
     * @param menuId 菜单ID
     * @param name 菜单名称
     * @param parentId 父菜单ID
     * @param type 菜单类型
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 菜单聚合根
     */
    public static Menu create(
            MenuId menuId,
            String name,
            Long parentId,
            MenuTypeEnum type,
            Long creatorId,
            String creatorName) {
        Menu menu = new Menu(menuId, name, parentId, type);
        menu.initCreator(creatorId, creatorName);
        return menu;
    }

    // ===== 业务行为 =====

    /** 更新菜单基本信息 */
    public void updateBasicInfo(
            String name,
            String permission,
            Integer sort,
            String path,
            String icon,
            String component,
            String componentName) {
        if (name != null) {
            this.name = name;
        }
        if (permission != null) {
            this.permission = permission;
        }
        if (sort != null) {
            this.sort = sort;
        }
        if (path != null) {
            this.path = path;
        }
        if (icon != null) {
            this.icon = icon;
        }
        if (component != null) {
            this.component = component;
        }
        if (componentName != null) {
            this.componentName = componentName;
        }
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 修改状态 */
    public void changeStatus(Integer status) {
        if (status != null
                && !CommonStatusEnum.isEnable(status)
                && !CommonStatusEnum.isDisable(status)) {
            throw new IllegalArgumentException(
                    "状态值不合法，仅支持: " + Arrays.toString(CommonStatusEnum.ARRAYS));
        }
        this.status = status != null ? status : CommonStatusEnum.ENABLE.getStatus();
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 设置父菜单 */
    public void setParent(Long parentId) {
        if (parentId != null && parentId.equals(this.menuId.getValue())) {
            throw new IllegalStateException("不能设置自己为父菜单");
        }
        this.parentId = parentId != null ? parentId : 0L;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 设置可见性 */
    public void changeVisibility(Boolean visible) {
        this.visible = visible != null ? visible : true;
        this.setUpdateTime(LocalDateTime.now());
    }

    /** 添加子菜单 */
    public void addChild(Menu child) {
        if (child != null) {
            if (this.children == null) {
                this.children = new ArrayList<>();
            }
            this.children.add(child);
        }
    }

    /** 设置子菜单列表 */
    public void setChildren(List<Menu> children) {
        this.children = children != null ? children : new ArrayList<>();
    }

    /** 是否为根菜单 */
    public boolean isRoot() {
        return this.parentId == null || this.parentId == 0L;
    }

    /** 是否为目录 */
    public boolean isDirectory() {
        return this.type == MenuTypeEnum.DIRECTORY;
    }

    /** 是否为菜单 */
    public boolean isMenu() {
        return this.type == MenuTypeEnum.MENU;
    }

    /** 是否为按钮 */
    public boolean isButton() {
        return this.type == MenuTypeEnum.BUTTON;
    }

    // ===== 从数据库恢复时使用的设置方法 =====

    public Menu setPermission(String permission) {
        this.permission = permission;
        return this;
    }

    public Menu setSort(Integer sort) {
        this.sort = sort;
        return this;
    }

    public Menu setPath(String path) {
        this.path = path;
        return this;
    }

    public Menu setIcon(String icon) {
        this.icon = icon;
        return this;
    }

    public Menu setComponent(String component) {
        this.component = component;
        return this;
    }

    public Menu setComponentName(String componentName) {
        this.componentName = componentName;
        return this;
    }

    public Menu setStatus(Integer status) {
        this.status = status;
        return this;
    }

    public Menu setVisible(Boolean visible) {
        this.visible = visible;
        return this;
    }

    public Menu setKeepAlive(Boolean keepAlive) {
        this.keepAlive = keepAlive;
        return this;
    }

    public Menu setAlwaysShow(Boolean alwaysShow) {
        this.alwaysShow = alwaysShow;
        return this;
    }
}
