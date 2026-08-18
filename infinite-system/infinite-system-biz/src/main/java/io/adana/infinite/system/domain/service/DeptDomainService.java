package io.adana.infinite.system.domain.service;

import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.system.common.exception.DeptException;
import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-18 10:20
 */
@Service
@RequiredArgsConstructor
public class DeptDomainService {

    private final DeptRepository deptRepository;

    public void validateDeptExists(Long id) {
        if (id == null) {
            return;
        }
        Optional<Dept> dept = deptRepository.findById(new DeptId(id));
        Asserts.isFalse(dept.isEmpty()).throwException(DeptException.CURRENT_DEPT_NOT_EXISTED);
    }

    public void validateDeptNameUnique(Long id, Long parentId, String name) {
        Dept dept = deptRepository.findByParentIdAndName(parentId, name);
        if (dept == null) {
            return;
        }
        // 如果 id 为空，说明不用比较是否为相同 id 的部门
        if (id == null) {
            throw new ServerException(DeptException.DEPT_NAME_DUPLICATE);
        }
        if (!Objects.equals(dept.getDeptId().getValue(), id)) {
            throw new ServerException(DeptException.DEPT_NAME_DUPLICATE);
        }
    }

    public void validateParentDept(Long id, Long parentId) {
        // 根部门
        if (parentId == null || parentId == Dept.PARENT_ID_ROOT) {
            return;
        }
        Asserts.isFalse(Objects.equals(id, parentId))
                .throwException(DeptException.DEPT_PARENT_ERROR);
        Dept parentDept = deptRepository.findOrThrow(new DeptId(parentId));

        Asserts.isFalse(parentDept != null && !parentDept.isEnabled())
                .throwException(DeptException.PARENT_ID_NOT_EXISTED);

        // 场景（id == null）
        if (id == null) {
            return;
        }

        // 更新场景：从新父部门向上遍历祖先链，遇到自身说明新父是自己的后代（环路）
        Dept current = parentDept;
        for (int i = 0; i < Short.MAX_VALUE; i++) {
            // 3.1 校验环路
            Long ancestorId = current.getParentId();
            Asserts.isFalse(Objects.equals(id, ancestorId))
                    .throwException(DeptException.DEPT_PARENT_IS_CHILD);

            // 3.2 到达根 / 数据缺失，链终止
            if (ancestorId == null || current.isRoot()) {
                break;
            }
            Optional<Dept> ancestor = deptRepository.findById(new DeptId(ancestorId));

            Asserts.isFalse(ancestor.isEmpty())
                    .throwException(DeptException.CURRENT_DEPT_NOT_EXISTED);
            current = ancestor.get();
        }
    }
}
