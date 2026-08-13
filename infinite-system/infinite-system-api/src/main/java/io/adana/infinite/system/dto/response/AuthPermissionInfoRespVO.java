package io.adana.infinite.system.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Set;
import lombok.AllArgsConstructor;
import java.util.ArrayList;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录用户权限信息响应
 *
 * <p>前端获取当前用户：用户资料 + 角色编码集合 + 按钮权限标识集合 + 菜单树。
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "登录用户权限信息响应")
public class AuthPermissionInfoRespVO implements Serializable {

    @Serial private static final long serialVersionUID = 1L;

    @Schema(description = "用户信息")
    private UserVO user;

    @Schema(description = "角色编码集合")
    private Set<String> roles;

    @Schema(description = "权限标识集合")
    private Set<String> permissions;

    @Schema(description = "菜单树（不含按钮）")
    private List<MenuVO> menus;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "用户信息")
    public static class UserVO implements Serializable {
        @Serial private static final long serialVersionUID = 1L;

        @Schema(description = "用户ID")
        private Long id;

        @Schema(description = "用户名")
        private String username;

        @Schema(description = "昵称")
        private String nickname;

        @Schema(description = "头像")
        private String avatar;

        @Schema(description = "部门ID")
        private Long deptId;

        @Schema(description = "邮箱")
        private String email;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "菜单节点")
    public static class MenuVO implements Serializable {
        @Serial private static final long serialVersionUID = 1L;

        @Schema(description = "菜单ID")
        private Long id;

        @Schema(description = "父菜单ID")
        private Long parentId;

        @Schema(description = "菜单名称")
        private String name;

        @Schema(description = "路由路径")
        private String path;

        @Schema(description = "组件路径")
        private String component;

        @Schema(description = "组件名称")
        private String componentName;

        @Schema(description = "图标")
        private String icon;

        @Schema(description = "是否可见")
        private Boolean visible;

        @Schema(description = "是否缓存")
        private Boolean keepAlive;

        @Schema(description = "是否始终显示")
        private Boolean alwaysShow;

        @Schema(description = "子菜单")
        @Builder.Default
        private List<MenuVO> children = new ArrayList<>();
    }
}
