package io.adana.infinite.framework.common.system.cache;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceDetailDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceInfoDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyBrowseReqDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheKeyPageDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheValuePreviewDTO;
import jakarta.validation.Valid;
import java.util.List;

/**
 * 缓存节点实时查询 API（业务应用侧实现，system 管理端代理调用）。
 *
 * <p>provider 的 Dubbo group 为应用名（spring.application.name），version 为 {@link #VERSION}； system
 * 侧按目标应用名编程式创建 ReferenceConfig 调用。
 *
 * <p>所有方法只读。
 *
 * @author stanley
 */
public interface CacheNodeAdminApi {

    String VERSION = "1.0.0";

    /** 列举本节点全部缓存实例 */
    BaseResponse<List<CacheInstanceInfoDTO>> listInstances();

    /** 实例详情：配置 + 方法声明 + 当前统计瞬时值 */
    BaseResponse<CacheInstanceDetailDTO> getInstanceDetail(String group, String cacheName);

    /** key 只读浏览（SCAN 分页） */
    BaseResponse<CacheKeyPageDTO> browseKeys(@Valid CacheKeyBrowseReqDTO req);

    /** 值预览（解码 + JSON + 截断） */
    BaseResponse<CacheValuePreviewDTO> previewValue(String group, String cacheName, String key);

    /** 应用参数覆盖全量清单；broadcast=true 时经广播通道同步同应用其余节点（P2） */
    BaseResponse<Boolean> applyOverrides(
            @Valid
                    io.adana.infinite.framework.common.system.cache.dto.CacheOverrideApplyReqDTO
                            req);

    /** 应用治理策略全量清单；broadcast=true 时经广播通道同步同应用其余节点（P3） */
    BaseResponse<Boolean> applyPolicies(
            @Valid io.adana.infinite.framework.common.system.cache.dto.CachePolicyApplyReqDTO req);
}
