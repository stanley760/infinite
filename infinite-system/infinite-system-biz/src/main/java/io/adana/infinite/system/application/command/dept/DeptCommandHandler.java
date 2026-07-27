package io.adana.infinite.system.application.command.dept;

import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

/**
 * CQRS 命令端 — 部门写操作
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DeptCommandHandler {

    private final DeptRepository deptRepository;

    public Long handleCreate(DeptCreateCommand command) {
        Dept dept =
                Dept.create(
                        command.getName(),
                        command.getParentId(),
                        command.getOperatorId(),
                        command.getOperatorName());
        dept.setSort(command.getSort());
        dept.setLeaderUserId(command.getLeaderUserId());
        dept.setPhone(command.getPhone());
        dept.setEmail(command.getEmail());
        deptRepository.save(dept);
        log.info(
                "[handleCreate] deptId={}, name={}",
                dept.getDeptId().getValue(),
                command.getName());
        return dept.getDeptId().getValue();
    }

    public Boolean handleUpdate(DeptUpdateCommand command) {
        Dept dept = deptRepository.findOrThrow(new DeptId(command.getDeptId()));
        dept.updateBasicInfo(
                command.getName(),
                command.getSort(),
                command.getLeaderUserId(),
                command.getPhone(),
                command.getEmail());
        if (command.getStatus() != null) {
            dept.changeStatus(command.getStatus());
        }
        return deptRepository.save(dept);
    }

    public Boolean handleDelete(Long deptId) {
        Dept dept = deptRepository.findOrThrow(new DeptId(deptId));
        dept.delete(0L, "system");
        return deptRepository.delete(dept);
    }

    public Boolean handleBatchDelete(java.util.List<Long> deptIds) {
        if (CollectionUtils.isEmpty(deptIds)) {
            return false;
        }

        List<Long> ids = deptIds.stream().filter(Objects::nonNull).toList();
        if (CollectionUtils.isEmpty(ids)) {
            return false;
        }
        return deptRepository.deleteByIds(ids);
    }
}
