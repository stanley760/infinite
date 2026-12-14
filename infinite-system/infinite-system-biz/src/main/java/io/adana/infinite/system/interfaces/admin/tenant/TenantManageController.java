package io.adana.infinite.system.interfaces.admin.tenant;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.tenant.TenantCommandHandler;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantCreateReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPageReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantRespVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantUpdateReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantUpdateStatusReqVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 租户管理控制器（平台侧）
 *
 * <p>租户是全局数据，接口只对系统租户的成员开放；具体哪个账号能做什么，由数据库中的权限数据（角色 → 菜单 → 权限标识）决定， 即 {@code system::tenant:query /
 * create / update / delete}。
 *
 * <p>登录页的租户识别接口见 {@link TenantController}。
 *
 * @author stanley
 */
@RestController
@RequestMapping("/system/tenant")
@RequiredArgsConstructor
@Tag(name = "租户管理", description = "平台创建、修改、停用租户")
public class TenantManageController {

    private static final String READ_ACCESS =
            "@ss.hasPermission('system::tenant:query') and @systemTenant.isSystemTenantMember()";

    private final TenantCommandHandler tenantCommandHandler;
    private final TenantQueryHandler tenantQueryHandler;

    @PostMapping("/query/page")
    @Operation(summary = "分页查询租户")
    @PreAuthorize(READ_ACCESS)
    public BaseResponse<PageResult<TenantRespVO>> getPage(
            @Valid @RequestBody TenantPageReqVO reqVO) {
        return BaseResponse.success(tenantQueryHandler.findTenantPage(reqVO));
    }

    @GetMapping("/get")
    @Operation(summary = "读取租户")
    @PreAuthorize(READ_ACCESS)
    public BaseResponse<TenantRespVO> get(
            @Parameter(description = "租户编号", required = true) @RequestParam("id") Long id) {
        return BaseResponse.success(tenantQueryHandler.getTenantRespVO(id));
    }

    @PostMapping
    @Operation(summary = "创建租户（同时创建租户管理员账号）")
    @PreAuthorize(
            "@ss.hasPermission('system::tenant:create') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Long> create(@Valid @RequestBody TenantCreateReqVO reqVO) {
        return BaseResponse.success(tenantCommandHandler.handleCreate(reqVO));
    }

    @PutMapping
    @Operation(summary = "更新租户（含更换套餐）")
    @PreAuthorize(
            "@ss.hasPermission('system::tenant:update') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> update(@Valid @RequestBody TenantUpdateReqVO reqVO) {
        return BaseResponse.of(tenantCommandHandler.handleUpdate(reqVO), "更新租户失败");
    }

    @PutMapping("/update-status")
    @Operation(summary = "启用 / 停用租户")
    @PreAuthorize(
            "@ss.hasPermission('system::tenant:update') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> updateStatus(@Valid @RequestBody TenantUpdateStatusReqVO reqVO) {
        return BaseResponse.of(tenantCommandHandler.handleUpdateStatus(reqVO), "更新租户状态失败");
    }

    @DeleteMapping
    @Operation(summary = "删除租户")
    @PreAuthorize(
            "@ss.hasPermission('system::tenant:delete') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> delete(
            @Parameter(description = "租户编号", required = true) @RequestParam("id") Long id) {
        return BaseResponse.of(tenantCommandHandler.handleDelete(id), "删除租户失败");
    }
}
