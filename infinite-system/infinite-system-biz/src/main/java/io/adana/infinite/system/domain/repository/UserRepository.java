package io.adana.infinite.system.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.system.domain.exception.UserDomainException;
import io.adana.infinite.system.domain.model.aggregate.User;
import io.adana.infinite.system.domain.model.valueobject.UserId;
import java.util.List;
import java.util.Optional;

/**
 * 用户仓储接口
 *
 * <p>定义用户聚合根的持久化操作
 */
public interface UserRepository {

    boolean save(User user);

    Optional<User> findById(UserId userId);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, Long excludeUserId);

    boolean delete(User user);

    boolean deleteByIds(List<Long> userIds);

    List<User> findByIds(List<Long> userIds);

    long count();

    default User findOrThrow(UserId userId) {
        return findById(userId)
                .orElseThrow(
                        () ->
                                new AggregateNotFoundException(
                                        "User",
                                        userId.getValue(),
                                        UserDomainException.USER_NOT_FOUND_ERROR));
    }
}
