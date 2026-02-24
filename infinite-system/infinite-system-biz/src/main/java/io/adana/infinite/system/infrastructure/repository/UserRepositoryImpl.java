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
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 用户仓储实现
 * <p>
 * 实现用户聚合根的持久化操作
 * </p>
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepository {

    private final UserMapper userMapper;
    private final UserPOConverter userPOConverter;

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
}
