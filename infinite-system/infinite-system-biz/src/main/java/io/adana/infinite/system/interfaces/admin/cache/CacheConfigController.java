package io.adana.infinite.system.interfaces.admin.cache;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.cache.dto.CacheConfigOverrideDTO;
import io.adana.infinite.system.application.command.cache.CacheConfigCommandHandler;
import io.adana.infinite.system.dto.query.CacheConfigResetReq;
import io.adana.infinite.system.dto.query.CacheConfigUpdateReq;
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
 * 缓存参数覆盖控制器（P2）。写操作挂 system::cache:update，读挂 system::cache:query。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/cache/config")
@RequiredArgsConstructor
@Tag(name = "缓存监控", description = "缓存参数覆盖接口")
public class CacheConfigController {

    private final CacheConfigCommandHandler configCommandHandler;

    @GetMapping("/list")
    @Operation(summary = "查询应用的参数覆盖清单")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public List<CacheConfigOverrideDTO> listOverrides(
            @Parameter(description = "应用名") @RequestParam String appName) {
        return configCommandHandler.listOverrides(appName);
    }

    @PostMapping("/update")
    @Operation(summary = "更新缓存参数覆盖（作用于该应用全部实例，广播同步）")
    @PreAuthorize("@ss.hasPermission('system::cache:update')")
    public BaseResponse<Boolean> update(@Valid @RequestBody CacheConfigUpdateReq req) {
        return BaseResponse.success(configCommandHandler.handleUpdate(req));
    }

    @PostMapping("/reset")
    @Operation(summary = "重置缓存参数覆盖为基线")
    @PreAuthorize("@ss.hasPermission('system::cache:update')")
    public BaseResponse<Boolean> reset(@Valid @RequestBody CacheConfigResetReq req) {
        return BaseResponse.success(configCommandHandler.handleReset(req));
    }
}
