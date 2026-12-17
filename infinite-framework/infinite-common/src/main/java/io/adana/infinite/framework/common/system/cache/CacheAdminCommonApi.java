package io.adana.infinite.framework.common.system.cache;

import io.adana.infinite.framework.common.exception.BaseResponse;
import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;
import jakarta.validation.Valid;

/**
 * 缓存管理数据上报 API（system 侧实现，业务应用调用）。
 *
 * <p>对齐 {@link io.adana.infinite.framework.common.system.logger.OperateLogCommonApi} 的契约模式。
 *
 * @author stanley
 */
public interface CacheAdminCommonApi {

    /** 上报一个统计窗口的缓存指标 */
    BaseResponse<Boolean> reportStat(@Valid CacheStatReportDTO dto);

    /** 应用启动时全量注册缓存实例元数据 */
    BaseResponse<Boolean> registerInstances(@Valid CacheInstanceRegisterDTO dto);

    /** 心跳（携带最新实例清单） */
    BaseResponse<Boolean> heartbeat(@Valid CacheHeartbeatDTO dto);

    /** 拉取应用级参数覆盖全量清单（节点启动与心跳自愈） */
    BaseResponse<io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO>
            fetchOverrides(String appName);

    /** 命名空间注册上报（P3）：新命名空间待审批，已存在保留状态 */
    BaseResponse<Boolean> registerNamespaces(
            @Valid
                    io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO
                            dto);

    /** 拉取应用级治理策略全量清单（P3，节点启动与心跳自愈） */
    BaseResponse<io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO>
            fetchPolicies(String appName);
}
