package io.adana.infinite.system.application.command.dept;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.exception.ServerException;
import io.adana.infinite.framework.id.api.DistributedIdApi;
import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.vavr.control.Try;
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
    private final DistributedIdApi distributedIdApi;

    public Long handleCreate(DeptCreateCommand command) {
        Long deptId = generateId("system_dept_id");
        Dept dept =
                Dept.create(
                        new DeptId(deptId),
                        command.getName(),
                        command.getParentId(),
                        command.getOperatorId(),
                        command.getOperatorName());
        dept.setSort(command.getSort());
        dept.setLeaderUserId(command.getLeaderUserId());
        dept.setPhone(command.getPhone());
        dept.setEmail(command.getEmail());
        deptRepository.save(dept);
        log.info("[handleCreate] deptId={}, name={}", deptId, command.getName());
        return deptId;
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

    private Long generateId(String bizTag) {
        return Try.of(() -> distributedIdApi.getNextId(bizTag))
                .map(BaseResponse::getData)
                .map(Long::valueOf)
                .getOrElseThrow(e -> new ServerException("生成分布式ID服务发生异常错误", e));
    }
}
