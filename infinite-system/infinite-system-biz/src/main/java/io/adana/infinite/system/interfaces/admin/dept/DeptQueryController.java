package io.adana.infinite.system.interfaces.admin.dept;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.query.DeptQueryHandler;
import io.adana.infinite.system.dto.query.DeptListQuery;
import io.adana.infinite.system.dto.response.DeptResponse;
import io.adana.infinite.system.dto.response.DeptSimpleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 部门查询
 *
 * <p>直接注入查询处理器，
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/depts/query")
@RequiredArgsConstructor
@Tag(name = "部门查询", description = "部门查询相关接口")
public class DeptQueryController {

    private final DeptQueryHandler deptQueryHandler;

    @GetMapping("/list")
    @Operation(summary = "获取部门列表")
    @PreAuthorize("@ss.hasPermission('system::dept:query')")
    public BaseResponse<List<DeptResponse>> getDeptList(DeptListQuery query) {
        return BaseResponse.success(deptQueryHandler.findList(query));
    }

    @GetMapping("/{deptId}")
    @Operation(summary = "查询部门详情")
    @PreAuthorize("@ss.hasPermission('system::dept:query')")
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
