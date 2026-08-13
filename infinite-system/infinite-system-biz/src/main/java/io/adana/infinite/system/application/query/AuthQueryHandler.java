package io.adana.infinite.system.application.query;

import io.adana.infinite.system.domain.model.aggregate.Menu;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.repository.MenuRepository;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.dto.enums.MenuTypeEnum;
import io.adana.infinite.system.dto.response.AuthPermissionInfoRespVO;
import io.adana.infinite.system.dto.response.AuthPermissionInfoRespVO.MenuVO;
import io.adana.infinite.system.dto.response.AuthPermissionInfoRespVO.UserVO;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

/**
 * CQRS 查询端 — 认证读操作
 *
 * <p>聚合用户、角色、菜单数据，构建前端所需的权限信息（用户资料 + 角色编码 + 按钮权限 + 菜单树）。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthQueryHandler {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final RoleMenuRepository roleMenuRepository;
    private final MenuRepository menuRepository;

    /**
     * 获取当前登录用户的权限信息
     *
     * @param userId 用户ID
     * @return 权限信息（用户不存在返回 empty）
     */
    public Optional<AuthPermissionInfoRespVO> getPermissionInfo(Long userId) {
        Optional<User> userOpt = userRepository.findById(new io.adana.infinite.system.domain.model.valueobject.UserId(userId));
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }
        User user = userOpt.get();

        // 1. 用户角色
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(userId);
        if (CollectionUtils.isEmpty(roleIds)) {
            return Optional.of(buildRespVO(user, Set.of(), List.of(), List.of()));
        }

        // 2. 启用的角色
        List<Role> roles = roleRepository.findByIds(roleIds);
        List<Role> enabledRoles =
                roles.stream().filter(Role::isEnabled).collect(Collectors.toList());
        Set<String> roleCodes =
                enabledRoles.stream().map(Role::getCode).collect(Collectors.toSet());
        Set<Long> enabledRoleIds =
                enabledRoles.stream()
                        .map(r -> r.getRoleId().getValue())
                        .collect(Collectors.toSet());

        // 3. 角色拥有的菜单
        Set<Long> menuIds = roleMenuRepository.findMenuIdsByRoleIds(enabledRoleIds);
        if (CollectionUtils.isEmpty(menuIds)) {
            return Optional.of(buildRespVO(user, roleCodes, List.of(), List.of()));
        }

        // 4. 启用的菜单
        List<Menu> menus = menuRepository.findByIds(new ArrayList<>(menuIds));
        List<Menu> enabledMenus =
                menus.stream().filter(Menu::isEnabled).collect(Collectors.toList());

        return Optional.of(buildRespVO(user, roleCodes, enabledMenus, enabledMenus));
    }

    private AuthPermissionInfoRespVO buildRespVO(
            User user, Set<String> roleCodes, List<Menu> allMenus, List<Menu> enabledMenus) {
        // 按钮权限标识：所有非空的 menu.permission
        Set<String> permissions =
                enabledMenus.stream()
                        .map(Menu::getPermission)
                        .filter(p -> p != null && !p.isEmpty())
                        .collect(Collectors.toSet());

        // 菜单树：仅目录与菜单（不含按钮）
        List<MenuVO> menuTree = buildMenuTree(allMenus);

        UserVO userVO =
                UserVO.builder()
                        .id(user.getUserId().getValue())
                        .username(user.getUsername())
                        .nickname(user.getNickname())
                        .avatar(user.getAvatar())
                        .deptId(user.getDeptId())
                        .email(user.getEmail())
                        .build();

        return AuthPermissionInfoRespVO.builder()
                .user(userVO)
                .roles(roleCodes)
                .permissions(permissions)
                .menus(menuTree)
                .build();
    }

    /** 构建菜单树（过滤按钮，按 sort 排序） */
    private List<MenuVO> buildMenuTree(List<Menu> menus) {
        List<Menu> nonButtonMenus =
                menus.stream()
                        .filter(m -> m.getType() == null || m.getType() != MenuTypeEnum.BUTTON)
                        .sorted(
                                Comparator.comparingInt(
                                        m -> m.getSort() != null ? m.getSort() : 0))
                        .collect(Collectors.toList());

        Map<Long, MenuVO> idToVO =
                nonButtonMenus.stream()
                        .collect(
                                Collectors.toMap(
                                        m -> m.getMenuId().getValue(),
                                        this::toMenuVO));

        List<MenuVO> roots = new ArrayList<>();
        for (Menu menu : nonButtonMenus) {
            MenuVO vo = idToVO.get(menu.getMenuId().getValue());
            Long parentId = menu.getParentId();
            if (parentId == null || parentId == 0L || !idToVO.containsKey(parentId)) {
                roots.add(vo);
            } else {
                idToVO.get(parentId).getChildren().add(vo);
            }
        }
        return roots;
    }

    private MenuVO toMenuVO(Menu menu) {
        return MenuVO.builder()
                .id(menu.getMenuId().getValue())
                .parentId(menu.getParentId())
                .name(menu.getName())
                .path(menu.getPath())
                .component(menu.getComponent())
                .componentName(menu.getComponentName())
                .icon(menu.getIcon())
                .visible(menu.getVisible())
                .keepAlive(menu.getKeepAlive())
                .alwaysShow(menu.getAlwaysShow())
                .children(new ArrayList<>())
                .build();
    }
}
