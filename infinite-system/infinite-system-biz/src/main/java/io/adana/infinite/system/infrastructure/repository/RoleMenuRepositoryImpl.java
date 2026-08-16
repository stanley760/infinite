package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.entity.RoleMenu;
import io.adana.infinite.system.domain.repository.RoleMenuRepository;
import io.adana.infinite.system.infrastructure.mapper.RoleMenuMapper;
import io.adana.infinite.system.infrastructure.persistence.role.RoleMenuEntity;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Repository;

/**
 * 角色菜单关联仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class RoleMenuRepositoryImpl implements RoleMenuRepository {

    private final RoleMenuMapper roleMenuMapper;

    @Override
    public Boolean save(RoleMenu roleMenu) {
        RoleMenuEntity entity = new RoleMenuEntity();
        entity.setRoleId(roleMenu.getRoleId());
        entity.setMenuId(roleMenu.getMenuId());
        return roleMenuMapper.insert(entity) > 0;
    }

    @Override
    public Boolean saveBatch(List<RoleMenu> roleMenus) {
        List<RoleMenuEntity> entities =
                roleMenus.stream()
                        .map(
                                rm -> {
                                    RoleMenuEntity entity = new RoleMenuEntity();
                                    entity.setRoleId(rm.getRoleId());
                                    entity.setMenuId(rm.getMenuId());
                                    return entity;
                                })
                        .collect(Collectors.toList());
        return roleMenuMapper.insertBatch(entities) > 0;
    }

    @Override
    public Set<Long> findMenuIdsByRoleId(Long roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("role_id = ?", roleId);
        List<RoleMenuEntity> entities = roleMenuMapper.selectListByQuery(queryWrapper);
        if (CollectionUtils.isEmpty(entities)) {
            return Set.of();
        }
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(RoleMenuEntity::getMenuId)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<Long> findMenuIdsByRoleIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return new HashSet<>();
        }
        QueryWrapper queryWrapper = QueryWrapper.create().where("role_id IN (?)", roleIds);
        List<RoleMenuEntity> entities = roleMenuMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(RoleMenuEntity::getMenuId)
                .collect(Collectors.toSet());
    }

    @Override
    public Boolean deleteByRoleId(Long roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("role_id = ?", roleId);
        return roleMenuMapper.deleteByQuery(queryWrapper) > 0;
    }

    @Override
    public Boolean deleteByMenuId(Long menuId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("menu_id = ?", menuId);
        return roleMenuMapper.deleteByQuery(queryWrapper) > 0;
    }
}
