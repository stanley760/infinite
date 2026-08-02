package io.adana.infinite.system.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.system.domain.model.aggregate.Role;
import io.adana.infinite.system.domain.model.valueobject.RoleId;
import java.util.List;
import java.util.Optional;

/**
 * 角色仓储接口
 *
 * <p>定义角色聚合根的持久化操作
 */
public interface RoleRepository {

    Boolean save(Role role);

    Optional<Role> findById(RoleId roleId);

    Optional<Role> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long excludeRoleId);

    List<Role> findByIds(List<Long> roleIds);

    List<Role> findByStatus(Integer status);

    List<Role> findAll();

    Boolean delete(Role role);

    long count();

    default Role findOrThrow(RoleId roleId) {
        return findById(roleId)
                .orElseThrow(() -> new AggregateNotFoundException("Role", roleId.getValue()));
    }
}
