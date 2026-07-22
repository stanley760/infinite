package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.infrastructure.converter.RoleConverter;
import io.adana.infinite.system.infrastructure.mapper.RoleMapper;
import io.adana.infinite.system.infrastructure.persistence.po.RoleEntity;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 角色仓储实现
 *
 * <p>角色聚合根不包含菜单关联（菜单分配通过 t_role_menu 在应用层管理）。 仓储仅负责角色本身的持久化。
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class RoleRepositoryImpl implements RoleRepository {

    private final RoleMapper roleMapper;
    private final RoleConverter roleConverter;

    @Override
    public Role save(Role role) {
        RoleEntity entity = roleConverter.toEntity(role);

        if (entity.getId() == null) {
            roleMapper.insert(entity);
        } else {
            roleMapper.update(entity);
        }

        return role;
    }

    @Override
    public Optional<Role> findById(RoleId roleId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", roleId.getValue()).and("del_flag = 0");
        RoleEntity entity = roleMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toRole);
    }

    @Override
    public Optional<Role> findByCode(String code) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("code = ?", code).and("del_flag = 0");
        RoleEntity entity = roleMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toRole);
    }

    @Override
    public boolean existsByCode(String code) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("code = ?", code).and("del_flag = 0");
        return roleMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, Long excludeRoleId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("code = ?", code)
                        .and("id != ?", excludeRoleId)
                        .and("del_flag = 0");
        return roleMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public List<Role> findByIds(List<Long> roleIds) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id IN (?)", roleIds).and("del_flag = 0");
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toRole).collect(Collectors.toList());
    }

    @Override
    public List<Role> findByStatus(Integer status) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("status = ?", status)
                        .and("del_flag = 0")
                        .orderBy("sort", true);
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toRole).collect(Collectors.toList());
    }

    @Override
    public List<Role> findAll() {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("del_flag = 0").orderBy("sort", true);
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::toRole).collect(Collectors.toList());
    }

    @Override
    public void delete(Role role) {
        role.delete(0L, "system");
        RoleEntity entity = roleConverter.toEntity(role);
        roleMapper.update(entity);
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create().where("del_flag = 0");
        return roleMapper.selectCountByQuery(queryWrapper);
    }

    private Role toRole(RoleEntity entity) {
        Role role = roleConverter.toDomain(entity);
        if (role != null) {
            role.clearDomainEvents();
        }
        return role;
    }
}
