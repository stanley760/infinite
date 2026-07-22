package io.adana.infinite.system.interfaces;

import io.adana.infinite.system.application.command.dept.DeptCommandHandler;
import io.adana.infinite.system.application.command.dept.DeptCreateCommand;
import io.adana.infinite.system.application.command.dept.DeptUpdateCommand;
import io.adana.infinite.system.application.query.DeptQueryHandler;
import io.adana.infinite.system.dto.query.DeptListQuery;
import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.dto.response.DeptSimpleResponse;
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
    private final DeptQueryHandler deptQueryHandler;

    // ==================== 部门 CRUD ====================

    @PostMapping
    @Operation(summary = "创建部门")
    @PreAuthorize("@ss.hasPermission('system::dept:create')")
    public Long createDept(@Valid @RequestBody DeptCreateCommand command) {
        return deptCommandHandler.handleCreate(command);
    }

    @PutMapping("/{deptId}")
    @Operation(summary = "更新部门")
    @PreAuthorize("@ss.hasPermission('system::dept:update')")
    public void updateDept(
            @Parameter(description = "部门ID") @PathVariable Long deptId,
            @Valid @RequestBody DeptUpdateCommand command) {
        command.setDeptId(deptId);
        deptCommandHandler.handleUpdate(command);
    }

    @DeleteMapping("/{deptId}")
    @Operation(summary = "删除部门")
    @PreAuthorize("@ss.hasPermission('system::dept:delete')")
    public void deleteDept(@Parameter(description = "部门ID") @PathVariable Long deptId) {
        deptCommandHandler.handleDelete(deptId);
    }

    @DeleteMapping("/batch")
    @Operation(summary = "批量删除部门")
    @PreAuthorize("@ss.hasPermission('system::dept:delete')")
    public void deleteDepts(@RequestBody List<Long> deptIds) {
        deptCommandHandler.handleBatchDelete(deptIds);
    }

    // ==================== 部门查询 ====================

    @GetMapping("/list")
    @Operation(summary = "获取部门列表")
    @PreAuthorize("@ss.hasPermission('system::dept:query')")
    public List<DeptResponse> getDeptList(DeptListQuery query) {
        return deptQueryHandler.findList(query);
    }

    @GetMapping("/{deptId}")
    @Operation(summary = "查询部门详情")
    @PreAuthorize("@ss.hasPermission('system::dept:query')")
    public DeptResponse queryDeptDetail(
            @Parameter(description = "部门ID") @PathVariable Long deptId) {
        return deptQueryHandler.findById(deptId);
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获取部门精简列表", description = "只包含启用的部门，主要用于前端的下拉选项")
    public List<DeptSimpleResponse> getSimpleDeptList() {
        return deptQueryHandler.findSimpleList();
    }
}
