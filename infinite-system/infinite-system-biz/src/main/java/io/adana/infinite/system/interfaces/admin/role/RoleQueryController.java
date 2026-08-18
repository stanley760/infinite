package io.adana.infinite.system.interfaces.admin.role;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.role.query.RoleQueryHandler;
import io.adana.infinite.system.dto.query.RolePageQuery;
import io.adana.infinite.system.dto.response.RoleResponse;
import io.adana.infinite.system.dto.response.RoleSimpleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 角色查询控制器
 *
 * <p>直接注入查询处理器
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/roles/query")
@RequiredArgsConstructor
@Tag(name = "角色查询", description = "角色查询相关接口")
public class RoleQueryController {

    private final RoleQueryHandler roleQueryHandler;

    @PostMapping("/page")
    @Operation(summary = "分页查询角色")
    @PreAuthorize("@ss.hasPermission('system::role:query')")
    public BaseResponse<PageResult<RoleResponse>> queryRolePage(@RequestBody RolePageQuery query) {
        return BaseResponse.success(roleQueryHandler.findPage(query));
    }

    @GetMapping("/{roleId}")
    @Operation(summary = "查询角色详情")
    @PreAuthorize("@ss.hasPermission('system::role:query')")
    public BaseResponse<RoleResponse> queryRoleDetail(
            @Parameter(description = "角色ID") @PathVariable Long roleId) {
        return BaseResponse.success(roleQueryHandler.findById(roleId));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "获取角色精简列表", description = "只包含启用的角色，主要用于前端的下拉选项")
    public BaseResponse<List<RoleSimpleResponse>> getSimpleRoleList() {
        return BaseResponse.success(roleQueryHandler.findSimpleList());
    }
}
