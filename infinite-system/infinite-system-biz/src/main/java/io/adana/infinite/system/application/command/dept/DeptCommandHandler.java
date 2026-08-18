package io.adana.infinite.system.application.command.dept;

import io.adana.infinite.framework.cache.annotation.CacheInvalidate;
import io.adana.infinite.system.domain.model.aggregate.Dept;
import io.adana.infinite.system.domain.model.valueobject.DeptId;
import io.adana.infinite.system.domain.repository.DeptRepository;
import io.adana.infinite.system.domain.service.DeptDomainService;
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

    private final DeptDomainService deptDomainService;

    @CacheInvalidate(name = "sysDept:", key = "#command.deptId", multi = true)
    public Long handleCreate(DeptCreateCommand command) {
        validateDeptCreate(command);
        Dept dept = Dept.create(command.getName(), command.getParentId());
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

    private void validateDeptCreate(DeptCreateCommand cmd) {
        if (cmd.getParentId() == null) {
            cmd.setParentId(Dept.PARENT_ID_ROOT);
        }
        deptDomainService.validateParentDept(null, cmd.getParentId());
        deptDomainService.validateDeptNameUnique(null, cmd.getParentId(), cmd.getName());
    }

    @CacheInvalidate(name = "sysDept:", key = "#command.deptId", multi = true)
    public Boolean handleUpdate(DeptUpdateCommand command) {

        validateDepteUpdate(command);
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

    private void validateDepteUpdate(DeptUpdateCommand cmd) {
        if (cmd.getParentId() == null) {
            cmd.setParentId(Dept.PARENT_ID_ROOT);
        }

        deptDomainService.validateDeptExists(cmd.getDeptId());
        deptDomainService.validateParentDept(cmd.getDeptId(), cmd.getParentId());
        deptDomainService.validateDeptNameUnique(cmd.getDeptId(), cmd.getParentId(), cmd.getName());
    }

    @CacheInvalidate(name = "sysDept:", key = "#deptId")
    public Boolean handleDelete(Long deptId) {
        deptDomainService.validateDeptExists(deptId);
        Dept dept = deptRepository.findOrThrow(new DeptId(deptId));
        dept.delete();
        return deptRepository.delete(dept);
    }

    @CacheInvalidate(name = "sysDept:", key = "#deptIds", multi = true)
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
