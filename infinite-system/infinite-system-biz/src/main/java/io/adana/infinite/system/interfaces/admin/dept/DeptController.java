package io.adana.infinite.system.interfaces.admin.dept;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.dept.DeptCommandHandler;
import io.adana.infinite.system.application.command.dept.DeptCreateCommand;
import io.adana.infinite.system.application.command.dept.DeptUpdateCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 部门控制器
 *
 * <p>直接注入命令/查询处理器，消除应用服务门面层的冗余转发
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/depts")
@RequiredArgsConstructor
@Tag(name = "部门管理", description = "部门相关接口")
public class DeptController {

    private final DeptCommandHandler deptCommandHandler;

    // ==================== 部门 CRUD ====================

    @PostMapping
    @Operation(summary = "创建部门")
    @PreAuthorize("@ss.hasPermission('system::dept:create')")
    public BaseResponse<Long> createDept(@Valid @RequestBody DeptCreateCommand command) {
        return BaseResponse.success(deptCommandHandler.handleCreate(command));
    }

    @PutMapping("/{deptId}")
    @Operation(summary = "更新部门")
    @PreAuthorize("@ss.hasPermission('system::dept:update')")
    public BaseResponse<Boolean> updateDept(
            @Parameter(description = "部门ID") @PathVariable Long deptId,
            @Valid @RequestBody DeptUpdateCommand command) {
        command.setDeptId(deptId);
        return BaseResponse.of(deptCommandHandler.handleUpdate(command), "更新部门失败");
    }

    @DeleteMapping("/{deptId}")
    @Operation(summary = "删除部门")
    @PreAuthorize("@ss.hasPermission('system::dept:delete')")
    public BaseResponse<Boolean> deleteDept(
            @Parameter(description = "部门ID") @PathVariable Long deptId) {
        return BaseResponse.of(deptCommandHandler.handleDelete(deptId), "删除部门失败");
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除部门")
    @PreAuthorize("@ss.hasPermission('system::dept:delete')")
    public BaseResponse<Boolean> deleteDepts(@RequestBody List<Long> deptIds) {
        return BaseResponse.of(deptCommandHandler.handleBatchDelete(deptIds), "批量删除部门失败");
    }
}
