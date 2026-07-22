package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.infrastructure.converter.UserConverter;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.infrastructure.persistence.po.UserEntity;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

/**
 * 用户仓储实现
 *
 * <p>职责：聚合根持久化、领域模型↔PO转换、领域事件桥接
 *
 * <p>角色关联不再在此处同步 — 由 UserCommandHandler.handleRoleAssign() 直接通过 UserRoleRepository 管理。
 *
 * @author stanley
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;
    private final UserConverter userConverter;
    private final UserRoleRepository userRoleRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public User save(User user) {
        UserEntity entity = userConverter.toEntity(user);

        if (entity.getId() == null) {
            userMapper.insert(entity);
        } else {
            userMapper.update(entity);
        }

        // 提取领域事件并发布到 Spring 事件总线
        publishDomainEvents(user);

        return user;
    }

    @Override
    public Optional<User> findById(UserId userId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id = ?", userId.getValue()).and("del_flag = 0");
        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::enrichWithRoles);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("username = ?", username).and("del_flag = 0");
        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::enrichWithRoles);
    }

    @Override
    public boolean existsByUsername(String username) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("username = ?", username).and("del_flag = 0");
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByUsernameAndIdNot(String username, Long excludeUserId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create()
                        .where("username = ?", username)
                        .and("id != ?", excludeUserId)
                        .and("del_flag = 0");
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public void delete(User user) {
        user.delete(0L, "system");
        UserEntity entity = userConverter.toEntity(user);
        userMapper.update(entity);
    }

    @Override
    public List<User> findByIds(List<Long> userIds) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("id IN (?)", userIds).and("del_flag = 0");
        List<UserEntity> entities = userMapper.selectListByQuery(queryWrapper);
        return entities.stream().map(this::enrichWithRoles).collect(Collectors.toList());
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create().where("del_flag = 0");
        return userMapper.selectCountByQuery(queryWrapper);
    }

    // ===== 内部方法 =====

    /** 从关联表加载角色ID，再转换为领域模型 */
    private User enrichWithRoles(UserEntity entity) {
        List<Long> roleIds = userRoleRepository.findRoleIdsByUserId(entity.getId());
        entity.setRoleIds(roleIds != null ? Set.copyOf(roleIds) : Set.of());
        User user = userConverter.toDomain(entity);
        if (user != null) {
            user.clearDomainEvents();
        }
        return user;
    }

    /** 提取聚合根内部的领域事件并发布到 Spring 事件总线 */
    private void publishDomainEvents(User user) {
        List<Object> events = user.getDomainEvents();
        if (events.isEmpty()) {
            return;
        }
        events.forEach(eventPublisher::publishEvent);
        user.clearDomainEvents();
    }
}
