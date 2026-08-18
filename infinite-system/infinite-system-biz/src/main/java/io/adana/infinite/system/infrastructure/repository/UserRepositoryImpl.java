package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.framework.common.utils.collection.CollectionOptional;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.domain.repository.UserRoleRepository;
import io.adana.infinite.system.infrastructure.converter.UserConverter;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.infrastructure.persistence.user.UserEntity;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;
import org.springframework.util.CollectionUtils;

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
    public boolean save(User user) {
        UserEntity entity = userConverter.toEntity(user);
        boolean result;
        if (entity.getId() == null) {
            // 新建：MyBatis-Flex 通过 @Id(keyType = Generator, value = "definedId") 自动生成 ID
            int count = userMapper.insert(entity);
            // 回填自动生成的 ID 到聚合根，并触发 UserCreatedEvent
            user.assignId(new UserId(entity.getId()));
            result = count > 0;
        } else {
            int update = userMapper.update(entity);
            result = update > 0;
        }

        // 提取领域事件并发布到 Spring 事件总线
        publishDomainEvents(user);

        return result;
    }

    @Override
    public Optional<User> findById(UserId userId) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id = ?", userId.getValue());
        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::enrichWithRoles);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("username = ?", username);
        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::enrichWithRoles);
    }

    @Override
    public Optional<User> findByMobile(String mobile) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("mobile = ?", mobile);
        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);
        return Optional.ofNullable(entity).map(this::enrichWithRoles);
    }

    @Override
    public boolean existsByUsername(String username) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("username = ?", username);
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByUsernameAndIdNot(String username, Long excludeUserId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("username = ?", username).and("id != ?", excludeUserId);
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByMobile(String mobile) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("mobile = ?", mobile);
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByMobileAndIdNot(String mobile, Long excludeUserId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("mobile = ?", mobile).and("id != ?", excludeUserId);
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByEmail(String email) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("email = ?", email);
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByEmailAndIdNot(String email, Long excludeUserId) {
        QueryWrapper queryWrapper =
                QueryWrapper.create().where("email = ?", email).and("id != ?", excludeUserId);
        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean delete(User user) {
        UserEntity entity = userConverter.toEntity(user);
        // 必须继承BaseEntity 因为使用了逻辑删除字段
        return userMapper.delete(entity) > 0;
    }

    @Override
    public boolean deleteByIds(List<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return false;
        }

        List<Long> idList = userIds.stream().filter(Objects::nonNull).toList();
        if (CollectionUtils.isEmpty(idList)) {
            return false;
        }
        return userMapper.deleteBatchByIds(idList) > 0;
    }

    @Override
    public List<User> findByIds(List<Long> userIds) {
        QueryWrapper queryWrapper = QueryWrapper.create().where("id IN (?)", userIds);
        List<UserEntity> entities = userMapper.selectListByQuery(queryWrapper);

        return CollectionOptional.ofNullable(entities).orElseGet(List::of).stream()
                .map(this::enrichWithRoles)
                .collect(Collectors.toList());
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create();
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
