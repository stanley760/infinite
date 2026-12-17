package io.adana.infinite.system.interfaces.admin.cache;

import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceDetailDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyPageDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheValuePreviewDTO;
import io.adana.infinite.system.application.command.cache.query.CacheQueryHandler;
import io.adana.infinite.system.dto.query.CacheInstancePageQuery;
import io.adana.infinite.system.dto.query.CacheKeyBrowseQuery;
import io.adana.infinite.system.dto.query.CacheStatHistoryQuery;
import io.adana.infinite.system.dto.query.CacheValuePreviewQuery;
import io.adana.infinite.system.dto.response.CacheInstanceResponse;
import io.adana.infinite.system.dto.response.CacheStatHistoryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 缓存监控查询控制器（P1 全部只读）。
 *
 * <p>所有接口统一挂 system::cache:query 权限，与前端菜单/路由守卫一致。
 *
 * @author stanley
 */
@Slf4j
@RestController
@RequestMapping("/system/cache/query")
@RequiredArgsConstructor
@Tag(name = "缓存监控", description = "缓存实例/指标/key 只读查询接口")
public class CacheQueryController {

    private final CacheQueryHandler cacheQueryHandler;

    @PostMapping("/instance/page")
    @Operation(summary = "分页查询缓存实例")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public PageResult<CacheInstanceResponse> queryInstancePage(
            @Valid @RequestBody CacheInstancePageQuery query) {
        return cacheQueryHandler.findInstancePage(query);
    }

    @GetMapping("/instance/{id}/detail")
    @Operation(summary = "缓存实例详情（实时代理到目标节点）")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public CacheInstanceDetailDTO queryInstanceDetail(
            @Parameter(description = "实例记录ID") @PathVariable Long id) {
        return cacheQueryHandler.getInstanceDetail(id);
    }

    @PostMapping("/stat/history")
    @Operation(summary = "缓存指标历史曲线")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public List<CacheStatHistoryResponse> queryStatHistory(
            @Valid @RequestBody CacheStatHistoryQuery query) {
        return cacheQueryHandler.findStatHistory(query);
    }

    @PostMapping("/keys/browse")
    @Operation(summary = "key 只读浏览（SCAN 分页，实时代理到目标节点）")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public CacheKeyPageDTO browseKeys(@Valid @RequestBody CacheKeyBrowseQuery query) {
        return cacheQueryHandler.browseKeys(query);
    }

    @PostMapping("/keys/preview")
    @Operation(summary = "缓存值预览（脱敏 + 审计）")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public CacheValuePreviewDTO previewValue(@Valid @RequestBody CacheValuePreviewQuery query) {
        return cacheQueryHandler.previewValue(query);
    }

    @GetMapping("/apps")
    @Operation(summary = "有缓存的应用列表（下拉选项）")
    @PreAuthorize("@ss.hasPermission('system::cache:query')")
    public List<String> queryApps() {
        return cacheQueryHandler.findApps();
    }
}
