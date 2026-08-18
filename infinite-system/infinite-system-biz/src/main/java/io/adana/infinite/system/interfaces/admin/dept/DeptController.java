package io.adana.infinite.system.interfaces.admin.dept;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.dept.DeptCommandHandler;
import io.adana.infinite.system.application.command.dept.DeptCreateCommand;
import io.adana.infinite.system.application.command.dept.DeptUpdateCommand;
import io.adana.infinite.system.application.command.dept.query.DeptQueryHandler;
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
import org.apache.commons.collections4.CollectionUtils;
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

    // ==================== 部门 数据操作 ====================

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

    @PostMapping("/batch")
    @Operation(summary = "批量/删除部门")
    @Parameter(name = "ids", description = "编号列表", required = true)
    @PreAuthorize("@ss.hasPermission('system::dept:delete')")
    public BaseResponse<Boolean> deleteDepts(@RequestParam("ids") @Valid List<Long> ids) {
        return BaseResponse.of(
                CollectionUtils.isNotEmpty(ids) && ids.size() > 1
                        ? deptCommandHandler.handleBatchDelete(ids)
                        : deptCommandHandler.handleDelete(ids.get(0)),
                "批量删除部门失败");
    }

    // ==================== 部门 查询 ====================

    @GetMapping("/list")
    @Operation(summary = "获取部门列表")
    @PreAuthorize("@ss.hasPermission('system::dept:query')")
    @Parameter(
            name = "query",
            description = "条件",
            example = "{\"name\": \"name_86250c4704c1\"," + "  \"status\": 0}")
    public BaseResponse<List<DeptResponse>> getDeptList(DeptListQuery query) {
        return BaseResponse.success(deptQueryHandler.findList(query));
    }

    @GetMapping("/{deptId}")
    @Operation(summary = "查询部门详情")
    @PreAuthorize("@ss.hasPermission('system::dept:query')")
    @Parameter(name = "deptId", description = "编号", required = true, example = "1024")
    public BaseResponse<DeptResponse> queryDeptDetail(
            @Parameter(description = "部门ID") @PathVariable Long deptId) {
        return BaseResponse.success(deptQueryHandler.findById(deptId));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获取部门精简列表", description = "只包含启用的部门，主要用于前端的下拉选项")
    public BaseResponse<List<DeptSimpleResponse>> getSimpleDeptList() {
        return BaseResponse.success(deptQueryHandler.findSimpleList());
    }
}
