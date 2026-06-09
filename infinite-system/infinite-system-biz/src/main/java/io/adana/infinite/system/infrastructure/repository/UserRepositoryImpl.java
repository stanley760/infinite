package io.adana.infinite.system.infrastructure.repository;

import com.mybatisflex.core.query.QueryWrapper;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import io.adana.infinite.system.domain.repository.UserRepository;
import io.adana.infinite.system.infrastructure.converter.UserPOConverter;
import io.adana.infinite.system.infrastructure.mapper.UserMapper;
import io.adana.infinite.system.domain.po.UserEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户仓储实现
 * <p>
 * 实现用户聚合根的持久化操作
 * <p>
 * DDD 仓储的职责：
 * <ul>
 *   <li>聚合根的持久化（insert/update）</li>
 *   <li>聚合根的重建（从 PO 转换为领域模型）</li>
 *   <li>领域事件的提取与发布（聚合根内部事件 → Spring 事件总线）</li>
 * </ul>
 * 领域事件在持久化成功后、事务提交前发布到 Spring 事件总线，
 * 由 @TransactionalEventListener(AFTER_COMMIT) 保证事件处理器在事务提交后才执行。
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;
    private final UserPOConverter userPOConverter;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    public User save(User user) {
        log.info("Saving user with ID: {}", user.getUserId().getValue());

        UserEntity entity = userPOConverter.toEntity(user);

        if (entity.getId() == null) {
            // 新增
            userMapper.insert(entity);
        } else {
            // 更新
            userMapper.update(entity);
        }

        // 提取领域事件并发布到 Spring 事件总线
        // 聚合根内部通过 addDomainEvent() 累积的事件在此处被桥接到 Spring 事件机制，
        // 使 @EventListener / @TransactionalEventListener 能够感知并处理这些事件。
        publishDomainEvents(user);

        return userPOConverter.toDomain(entity);
    }

    @Override
    public Optional<User> findById(UserId userId) {
        log.info("Finding user by ID: {}", userId.getValue());

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("id = ?", userId.getValue())
            .and("del_flag = 0");

        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);

        return Optional.ofNullable(entity)
            .map(userPOConverter::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        log.info("Finding user by username: {}", username);

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("user_name = ?", username)
            .and("del_flag = 0");

        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);

        return Optional.ofNullable(entity)
            .map(userPOConverter::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        log.info("Finding user by email: {}", email);

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("email = ?", email)
            .and("del_flag = 0");

        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);

        return Optional.ofNullable(entity)
            .map(userPOConverter::toDomain);
    }

    @Override
    public Optional<User> findByPhone(String phone) {
        log.info("Finding user by phone: {}", phone);

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("telephone = ?", phone)
            .and("del_flag = 0");

        UserEntity entity = userMapper.selectOneByQuery(queryWrapper);

        return Optional.ofNullable(entity)
            .map(userPOConverter::toDomain);
    }

    @Override
    public boolean existsByUsername(String username) {
        log.info("Checking if username exists: {}", username);

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("user_name = ?", username)
            .and("del_flag = 0");

        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public boolean existsByUsernameAndIdNot(String username, Long excludeUserId) {
        log.info("Checking if username exists excluding user ID: {}", excludeUserId);

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("user_name = ?", username)
            .and("id != ?", excludeUserId)
            .and("del_flag = 0");

        return userMapper.selectCountByQuery(queryWrapper) > 0;
    }

    @Override
    public void delete(User user) {
        log.info("Deleting user with ID: {}", user.getUserId().getValue());

        // 逻辑删除
        user.delete(0L, "system");

        UserEntity entity = userPOConverter.toEntity(user);
        userMapper.update(entity);
    }

    @Override
    public void deleteBatch(List<User> users) {
        log.info("Batch deleting users, count: {}", users.size());

        List<Long> userIds = users.stream()
            .map(u -> u.getUserId().getValue())
            .collect(Collectors.toList());

        userMapper.deleteBatchByIds(userIds);
    }

    @Override
    public List<User> findByIds(List<Long> userIds) {
        log.info("Finding users by IDs, count: {}", userIds.size());

        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("id IN (?)", userIds)
            .and("del_flag = 0");

        List<UserEntity> entities = userMapper.selectListByQuery(queryWrapper);

        return entities.stream()
            .map(userPOConverter::toDomain)
            .collect(Collectors.toList());
    }

    @Override
    public long count() {
        QueryWrapper queryWrapper = QueryWrapper.create()
            .where("del_flag = 0");

        return userMapper.selectCountByQuery(queryWrapper);
    }

    /**
     * 提取聚合根内部的领域事件并发布到 Spring 事件总线
     * <p>
     * DDD 中聚合根通过 addDomainEvent() 累积领域事件，
     * 仓储在持久化成功后负责将这些事件桥接到 Spring 的事件机制，
     * 使 @EventListener / @TransactionalEventListener 能够处理。
     * <p>
     * 事件发布后清空聚合内的事件列表，避免重复发布。
     *
     * @param user 用户聚合根
     */
    private void publishDomainEvents(User user) {
        List<Object> events = user.getDomainEvents();
        if (events.isEmpty()) {
            return;
        }

        log.debug("Publishing {} domain event(s) for user ID: {}", events.size(), user.getUserId().getValue());
        events.forEach(event -> {
            log.debug("Publishing domain event: {}", event.getClass().getSimpleName());
            eventPublisher.publishEvent(event);
        });
        user.clearDomainEvents();
    }
}
