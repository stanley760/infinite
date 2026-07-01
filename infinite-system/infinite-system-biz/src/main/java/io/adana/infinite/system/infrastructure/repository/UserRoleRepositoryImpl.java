package io.adana.infinite.system.infrastructure.repository;

import io.adana.infinite.system.domain.model.entity.UserRole;
import io.adana.infinite.system.infrastructure.persistence.po.permission.UserRoleEntity;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.infrastructure.mapper.UserRoleMapper;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/** 用户角色仓储实现 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRoleRepositoryImpl implements UserRoleRepository {

    private final UserRoleMapper userRoleMapper;

    @Override
    public void save(UserRole userRole) {
        log.info(
                "Saving user role association: userId={}, roleId={}",
                userRole.getUserId(),
                userRole.getRoleId());

        UserRoleEntity entity = new UserRoleEntity();
        entity.setUserId(userRole.getUserId());
        entity.setRoleId(userRole.getRoleId());
        entity.setCreateTime(userRole.getAssignedTime());

        userRoleMapper.insert(entity);
    }

    @Override
    public void saveBatch(List<UserRole> userRoles) {
        log.info("Batch saving user role associations, count: {}", userRoles.size());

        List<UserRoleEntity> entities =
                userRoles.stream()
                        .map(
                                ur -> {
                                    UserRoleEntity entity = new UserRoleEntity();
                                    entity.setUserId(ur.getUserId());
                                    entity.setRoleId(ur.getRoleId());
                                    entity.setCreateTime(ur.getAssignedTime());
                                    return entity;
                                })
                        .collect(Collectors.toList());

        userRoleMapper.insertBatch(entities);
    }

    @Override
    public List<Long> findRoleIdsByUserId(Long userId) {
        log.info("Finding role IDs by user ID: {}", userId);

        return userRoleMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    public void deleteByUserId(Long userId) {
        log.info("Deleting user role associations by user ID: {}", userId);

        userRoleMapper.deleteByUserId(userId);
    }

    @Override
    public List<Long> findUserIdsByRoleId(Long roleId) {
        log.info("Finding user IDs by role ID: {}", roleId);

        return userRoleMapper.selectUserIdsByRoleId(roleId);
    }

    @Override
    public void deleteByRoleId(Long roleId) {
        log.info("Deleting user role associations by role ID: {}", roleId);

        userRoleMapper.deleteByRoleId(roleId);
    }
}
