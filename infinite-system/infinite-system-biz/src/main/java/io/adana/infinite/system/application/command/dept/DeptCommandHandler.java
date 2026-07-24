package io.adana.infinite.system.application.command.dept;

import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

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

    public void handleUpdate(DeptUpdateCommand command) {
        Dept dept = deptRepository.findOrThrow(new DeptId(command.getDeptId()));
        dept.updateBasicInfo(
                command.getName(),
                command.getSort(),
                command.getLeaderUserId(),
                command.getPhone(),
                command.getEmail());
        if (command.getStatus() != null) dept.changeStatus(command.getStatus());
        deptRepository.save(dept);
    }

    public void handleDelete(Long deptId) {
        Dept dept = deptRepository.findOrThrow(new DeptId(deptId));
        dept.delete(0L, "system");
        deptRepository.save(dept);
    }

    public void handleBatchDelete(java.util.List<Long> deptIds) {
        for (Long deptId : deptIds) {
            deptRepository
                    .findById(new DeptId(deptId))
                    .ifPresent(
                            dept -> {
                                dept.delete(0L, "system");
                                deptRepository.save(dept);
                            });
        }
    }
}
