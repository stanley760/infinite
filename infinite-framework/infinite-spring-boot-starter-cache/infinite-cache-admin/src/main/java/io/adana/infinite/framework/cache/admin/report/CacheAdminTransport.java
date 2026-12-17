package io.adana.infinite.framework.cache.admin.report;

import io.adana.infinite.framework.common.system.cache.dto.CacheHeartbeatDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheInstanceRegisterDTO;
import io.adana.infinite.framework.common.system.cache.dto.CacheStatReportDTO;

/**
 * 管理数据上报传输层。实现必须自行吞掉所有异常——管理面故障不得影响业务面。
 *
 * @author stanley
 */
public interface CacheAdminTransport {

    void reportStat(CacheStatReportDTO dto);

    void registerInstances(CacheInstanceRegisterDTO dto);

    void heartbeat(CacheHeartbeatDTO dto);

    /** 拉取应用级覆盖全量清单；失败返回 null（调用方跳过） */
    io.adana.infinite.framework.common.system.cache.dto.CacheOverrideListDTO fetchOverrides(
            String appName);

    /** 命名空间注册上报（P3） */
    void registerNamespaces(
            io.adana.infinite.framework.common.system.cache.dto.CacheNamespaceRegisterDTO dto);

    /** 拉取应用级治理策略全量清单；失败返回 null（调用方跳过，fail-open 保留旧快照） */
    io.adana.infinite.framework.common.system.cache.dto.CachePolicyListDTO fetchPolicies(
            String appName);
}
