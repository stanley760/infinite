package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.system.dto.enums.MenuTypeEnum;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Getter;

/**
 * 菜单聚合根
 *
 * <p>菜单聚合的核心实体，负责： 1. 维护菜单的核心状态和行为 2. 支持树形结构 3. 管理菜单与权限的关联 4. 保证聚合内数据一致性
 */
@Getter
public class Menu {

    // ===== 聚合根标识 =====
    private final Long menuId;

    // ===== 基本属性 =====
    private String menuName;
    private Long parentId;
    private String parentName;
    private MenuTypeEnum type;
    private Integer sort;

    // ===== 路由相关属性 =====
    private String url;
    private String routeName;
    private String component;
    private String icon;

    // ===== 权限相关属性 =====
    private String perms;

    // ===== 显示属性 =====
    private Integer visible;
    private Integer isCache;
    private Integer isFrame;
    private String link;
    private Integer status;

    // ===== 审计字段 =====
    private LocalDateTime createTime;
    private Long creatorId;
    private String creatorName;
    private LocalDateTime updateTime;
    private Long updaterId;
    private String updaterName;
    private Integer delFlag;

    // ===== 子菜单（用于构建树形结构） =====
    private transient List<Menu> children;

    // ===== 私有构造函数 =====
    private Menu(Long menuId, String menuName, Long parentId, MenuTypeEnum type) {
        this.menuId = menuId;
        this.menuName = menuName;
        this.parentId = parentId != null ? parentId : 0L;
        this.type = type;
        this.visible = 1;
        this.isCache = 0;
        this.isFrame = 0;
        this.status = 1;
        this.sort = 0;
        this.createTime = LocalDateTime.now();
        this.delFlag = 0;
        this.children = new ArrayList<>();
    }

    // ===== 工厂方法 =====

    /**
     * 创建新菜单
     *
     * @param menuId 菜单ID
     * @param menuName 菜单名称
     * @param parentId 父菜单ID
     * @param type 菜单类型
     * @param creatorId 创建者ID
     * @param creatorName 创建者名称
     * @return 菜单聚合根
     */
    public static Menu create(
            Long menuId,
            String menuName,
            Long parentId,
            MenuTypeEnum type,
            Long creatorId,
            String creatorName) {
        Menu menu = new Menu(menuId, menuName, parentId, type);
        menu.creatorId = creatorId;
        menu.creatorName = creatorName;
        menu.updaterId = creatorId;
        menu.updaterName = creatorName;
        return menu;
    }

    // ===== 业务行为方法 =====

    /**
     * 修改菜单基本信息
     *
     * @param menuName 菜单名称
     * @param url 菜单路径
     * @param routeName 路由名称
     * @param component 组件路径
     * @param icon 图标
     * @param sort 排序
     */
    public void updateBasicInfo(
            String menuName,
            String url,
            String routeName,
            String component,
            String icon,
            Integer sort) {
        if (menuName != null && !menuName.equals(this.menuName)) {
            this.menuName = menuName;
        }
        if (url != null) {
            this.url = url;
        }
        if (routeName != null) {
            this.routeName = routeName;
        }
        if (component != null) {
            this.component = component;
        }
        if (icon != null) {
            this.icon = icon;
        }
        if (sort != null) {
            this.sort = sort;
        }
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 设置父菜单
     *
     * @param parentId 父菜单ID
     * @param parentName 父菜单名称
     */
    public void setParent(Long parentId, String parentName) {
        // 不能设置自己为父菜单
        if (parentId != null && parentId.equals(this.menuId)) {
            throw new IllegalStateException("不能设置自己为父菜单");
        }

        this.parentId = parentId != null ? parentId : 0L;
        this.parentName = parentName;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 设置权限标识
     *
     * @param perms 权限标识
     */
    public void setPerms(String perms) {
        this.perms = perms;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 设置是否缓存
     *
     * @param isCache 是否缓存
     */
    public void setCache(Integer isCache) {
        this.isCache = isCache != null ? isCache : 0;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 设置是否外链
     *
     * @param isFrame 是否外链
     * @param link 外链地址
     */
    public void setFrame(Integer isFrame, String link) {
        this.isFrame = isFrame != null ? isFrame : 0;
        this.link = link;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 修改状态
     *
     * @param status 状态
     */
    public void changeStatus(Integer status) {
        this.status = status != null ? status : 1;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 删除菜单（逻辑删除）
     *
     * @param deletorId 删除者ID
     * @param deletorName 删除者名称
     */
    public void delete(Long deletorId, String deletorName) {
        this.delFlag = 1;
        this.updaterId = deletorId;
        this.updaterName = deletorName;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 恢复已删除的菜单
     *
     * @param restorerId 恢复者ID
     * @param restorerName 恢复者名称
     */
    public void restore(Long restorerId, String restorerName) {
        this.delFlag = 0;
        this.updaterId = restorerId;
        this.updaterName = restorerName;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 检查菜单是否可见
     *
     * @return 是否可见
     */
    public boolean isVisible() {
        return this.delFlag == 0 && this.visible == 1 && this.status == 1;
    }

    /**
     * 设置可见性
     *
     * @param visible 是否可见
     */
    public void setVisible(Integer visible) {
        this.visible = visible != null ? visible : 1;
        this.updateTime = LocalDateTime.now();
    }

    /**
     * 检查菜单是否已删除
     *
     * @return 是否已删除
     */
    public boolean isDeleted() {
        return this.delFlag == 1;
    }

    /**
     * 检查是否为根菜单
     *
     * @return 是否为根菜单
     */
    public boolean isRoot() {
        return this.parentId == null || this.parentId == 0L;
    }

    /**
     * 检查是否为目录
     *
     * @return 是否为目录
     */
    public boolean isDirectory() {
        return this.type == MenuTypeEnum.DIRECTORY;
    }

    /**
     * 检查是否为菜单
     *
     * @return 是否为菜单
     */
    public boolean isMenu() {
        return this.type == MenuTypeEnum.MENU;
    }

    /**
     * 检查是否为按钮
     *
     * @return 是否为按钮
     */
    public boolean isButton() {
        return this.type == MenuTypeEnum.BUTTON;
    }

    /**
     * 添加子菜单
     *
     * @param child 子菜单
     */
    public void addChild(Menu child) {
        if (child != null) {
            if (this.children == null) {
                this.children = new ArrayList<>();
            }
            this.children.add(child);
        }
    }

    /**
     * 设置子菜单列表
     *
     * @param children 子菜单列表
     */
    public void setChildren(List<Menu> children) {
        this.children = children != null ? children : new ArrayList<>();
    }

    /**
     * 获取权限标识列表
     *
     * @return 权限标识列表
     */
    public List<String> getPermsList() {
        if (this.perms == null || this.perms.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Arrays.stream(this.perms.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
}
