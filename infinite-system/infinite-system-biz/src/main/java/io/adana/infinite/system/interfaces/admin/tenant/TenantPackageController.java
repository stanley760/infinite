package io.adana.infinite.system.interfaces.admin.tenant;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.tenant.TenantCommandHandler;
import io.adana.infinite.system.application.command.tenant.query.TenantQueryHandler;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPackageReqVO;
import io.adana.infinite.system.interfaces.admin.tenant.vo.TenantPackageRespVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
 * 租户套餐控制器（平台侧）
 *
 * <p>套餐决定租户的角色最多可以分配哪些菜单。接口只对系统租户的成员开放，并由 {@code system::package:*} 权限标识控制。
 *
 * @author stanley
 */
@RestController
@RequestMapping("/system/tenant-package")
@RequiredArgsConstructor
@Tag(name = "租户套餐", description = "平台定义租户可用的菜单范围")
public class TenantPackageController {

    private final TenantCommandHandler tenantCommandHandler;
    private final TenantQueryHandler tenantQueryHandler;

    @GetMapping("/list")
    @Operation(summary = "套餐列表")
    @PreAuthorize(
            "@ss.hasPermission('system::package:query') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<List<TenantPackageRespVO>> list() {
        return BaseResponse.success(tenantQueryHandler.getPackageRespList());
    }

    @PostMapping
    @Operation(summary = "创建套餐")
    @PreAuthorize(
            "@ss.hasPermission('system::package:create') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Long> create(@Valid @RequestBody TenantPackageReqVO reqVO) {
        return BaseResponse.success(tenantCommandHandler.handleSavePackage(reqVO));
    }

    @PutMapping
    @Operation(summary = "更新套餐")
    @PreAuthorize(
            "@ss.hasPermission('system::package:update') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Long> update(@Valid @RequestBody TenantPackageReqVO reqVO) {
        return BaseResponse.success(tenantCommandHandler.handleSavePackage(reqVO));
    }

    @DeleteMapping
    @Operation(summary = "删除套餐")
    @PreAuthorize(
            "@ss.hasPermission('system::package:delete') and @systemTenant.isSystemTenantMember()")
    public BaseResponse<Boolean> delete(
            @Parameter(description = "套餐编号", required = true) @RequestParam("id") Long id) {
        return BaseResponse.of(tenantCommandHandler.handleDeletePackage(id), "删除套餐失败");
    }
}
