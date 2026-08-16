package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.infrastructure.mapper.UserRoleMapper;
import io.adana.infinite.system.infrastructure.persistence.user.UserRoleEntity;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * 用户角色仓储实现
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRoleRepositoryImpl implements UserRoleRepository {

    private final UserRoleMapper userRoleMapper;

    @Override
    public Boolean save(UserRole userRole) {
        UserRoleEntity entity = new UserRoleEntity();
        entity.setUserId(userRole.getUserId());
        entity.setRoleId(userRole.getRoleId());
        return userRoleMapper.insert(entity) > 0;
    }

    @Override
    public void saveBatch(List<UserRole> userRoles) {
        List<UserRoleEntity> entities =
                userRoles.stream()
                        .map(
                                ur -> {
                                    UserRoleEntity entity = new UserRoleEntity();
                                    entity.setUserId(ur.getUserId());
                                    entity.setRoleId(ur.getRoleId());
                                    return entity;
                                })
                        .collect(Collectors.toList());
        userRoleMapper.insertBatch(entities);
    }

    @Override
    public List<Long> findRoleIdsByUserId(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("user_id = ?", userId);
        List<UserRoleEntity> entities = userRoleMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(UserRoleEntity::getRoleId)
                .collect(Collectors.toList());
    }

    @Override
    public Boolean deleteByUserId(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("user_id = ?", userId);
        return userRoleMapper.deleteByQuery(queryWrapper) > 0;
    }

    @Override
    public List<Long> findUserIdsByRoleId(Long roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("role_id = ?", roleId);
        List<UserRoleEntity> entities = userRoleMapper.selectListByQuery(queryWrapper);
        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(UserRoleEntity::getUserId)
                .collect(Collectors.toList());
    }

    @Override
    public Boolean deleteByRoleId(Long roleId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("role_id = ?", roleId);
        return userRoleMapper.deleteByQuery(queryWrapper) > 0;
    }
}
