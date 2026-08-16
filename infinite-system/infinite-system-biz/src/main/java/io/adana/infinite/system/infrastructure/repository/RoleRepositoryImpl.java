package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import io.adana.infinite.system.domain.repository.RoleRepository;
import io.adana.infinite.system.infrastructure.converter.RoleConverter;
import io.adana.infinite.system.infrastructure.mapper.RoleMapper;
import io.adana.infinite.system.infrastructure.persistence.role.RoleEntity;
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
    public Boolean save(Role role) {
        RoleEntity entity = roleConverter.toEntity(role);
        Boolean result;
        if (entity.getId() == null) {
            // 新建：MyBatis-Flex 通过 @Id(keyType = Generator, value = "definedId") 自动生成 ID
            int insert = roleMapper.insert(entity);
            // 回填自动生成的 ID 到聚合根
            role.assignId(new RoleId(entity.getId()));
            result = insert > 0;
        } else {
            int update = roleMapper.update(entity);
            result = update > 0;
        }

        return result;
    }

    @Override
    public Optional<Role> findById(RoleId roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", roleId.getValue());
        RoleEntity entity = roleMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toRole);
    }

    @Override
    public Optional<Role> findByCode(String code) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("code = ?", code);
        RoleEntity entity = roleMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::toRole);
    }

    @Override
    public boolean existsByCode(String code) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("code = ?", code);
        return roleMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, Long excludeRoleId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("code = ?", code).and("id != ?", excludeRoleId);
        return roleMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public List<Role> findByIds(List<Long> roleIds) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id IN (?)", roleIds);
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toRole)
                .collect(Collectors.toList());
    }

    @Override
    public List<Role> findByStatus(Integer status) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("status = ?", status).orderBy("sort", true);
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toRole)
                .collect(Collectors.toList());
    }

    @Override
    public List<Role> findAll() {
        QueryWrapper queryWrapper = QueryWrapper.create().orderBy("sort", true);
        List<RoleEntity> entities = roleMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::toRole)
                .collect(Collectors.toList());
    }

    @Override
    public Boolean delete(Role role) {
        RoleEntity entity = roleConverter.toEntity(role);
        return roleMapper.delete(entity) > 0;
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create();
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
