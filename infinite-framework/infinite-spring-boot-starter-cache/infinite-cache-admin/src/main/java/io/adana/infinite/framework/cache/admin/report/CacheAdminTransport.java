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
}
