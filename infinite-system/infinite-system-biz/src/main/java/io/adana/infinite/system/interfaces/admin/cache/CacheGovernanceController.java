package io.adana.infinite.system.interfaces.admin.cache;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.system.application.command.cache.CacheGovernanceCommandHandler;
import io.adana.infinite.system.dto.query.CacheGovernanceModeReq;
import io.adana.infinite.system.dto.query.CacheNamespaceIdReq;
import io.adana.infinite.system.dto.query.CacheNamespaceRejectReq;
import io.adana.infinite.system.dto.response.CacheNamespaceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 缓存治理控制器（P3 审批工作台）。读挂 system::cache:query，审批/模式写挂 system::cache:approve。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/cache/governance")
@RequiredArgsConstructor
@Tag(name = "缓存监控", description = "缓存命名空间审批与治理模式接口")
public class CacheGovernanceController {

    private final CacheGovernanceCommandHandler governanceHandler;

    @GetMapping("/namespaces")
    @Operation(summary = "命名空间审批清单（appName 可选）")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public List<CacheNamespaceResponse> listNamespaces(
            @Parameter(description = "应用名，空为全部") @RequestParam(required = false) String appName) {
        return governanceHandler.listNamespaces(appName);
    }

    @GetMapping("/mode")
    @Operation(summary = "查询应用治理模式")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public String getMode(@Parameter(description = "应用名") @RequestParam String appName) {
        return governanceHandler.getMode(appName);
    }

    @PostMapping("/approve")
    @Operation(summary = "批准命名空间")
    @PreAuthorize("@ss.hasPermission('system::cache:approve')")
    public BaseResponse<Boolean> approve(@Valid @RequestBody CacheNamespaceIdReq req) {
        return BaseResponse.success(governanceHandler.handleApprove(req));
    }

    @PostMapping("/reject")
    @Operation(summary = "拒绝命名空间（需理由）")
    @PreAuthorize("@ss.hasPermission('system::cache:approve')")
    public BaseResponse<Boolean> reject(@Valid @RequestBody CacheNamespaceRejectReq req) {
        return BaseResponse.success(governanceHandler.handleReject(req));
    }

    @PostMapping("/disable")
    @Operation(summary = "禁用命名空间")
    @PreAuthorize("@ss.hasPermission('system::cache:approve')")
    public BaseResponse<Boolean> disable(@Valid @RequestBody CacheNamespaceIdReq req) {
        return BaseResponse.success(governanceHandler.handleDisable(req));
    }

    @PostMapping("/enable")
    @Operation(summary = "启用命名空间")
    @PreAuthorize("@ss.hasPermission('system::cache:approve')")
    public BaseResponse<Boolean> enable(@Valid @RequestBody CacheNamespaceIdReq req) {
        return BaseResponse.success(governanceHandler.handleEnable(req));
    }

    @PostMapping("/mode")
    @Operation(summary = "切换应用治理模式（OBSERVE/ENFORCE）")
    @PreAuthorize("@ss.hasPermission('system::cache:approve')")
    public BaseResponse<Boolean> setMode(@Valid @RequestBody CacheGovernanceModeReq req) {
        return BaseResponse.success(governanceHandler.handleMode(req));
    }
}
