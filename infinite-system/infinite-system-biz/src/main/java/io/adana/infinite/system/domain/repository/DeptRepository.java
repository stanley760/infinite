package io.adana.infinite.system.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import java.util.List;
import java.util.Optional;

/**
 * 部门仓储接口
 *
 * <p>定义部门聚合根的持久化操作
 */
public interface DeptRepository {

    boolean save(Dept dept);

    Optional<Dept> findById(DeptId deptId);

    List<Dept> findByIds(List<Long> deptIds);

    List<Dept> findByStatus(Integer status);

    List<Dept> findByParentId(Long parentId);

    List<Dept> findChildDepts(Long parentId);

    List<Dept> findAll();

    Dept findByParentIdAndName(Long parentId, String name);

    Boolean delete(Dept dept);

    Boolean deleteByIds(List<Long> deptIds);

    long count();

    default Dept findOrThrow(DeptId deptId) {
        return findById(deptId)
                .orElseThrow(() -> new AggregateNotFoundException("Dept", deptId.getValue()));
    }
}
