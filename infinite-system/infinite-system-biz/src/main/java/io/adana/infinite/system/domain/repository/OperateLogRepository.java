package io.adana.infinite.system.domain.repository;

import io.adana.infinite.system.domain.model.aggregate.OperateLog;
import io.adana.infinite.system.domain.model.valueobject.OperateLogId;

import java.util.Optional;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 9:47
 */
public interface OperateLogRepository {

    Boolean save(OperateLog log);

    /**
     * 获得操作日志
     *
     * @param logId 编号
     * @return 操作日志
     */
    Optional<OperateLog> findById(OperateLogId logId);

}
