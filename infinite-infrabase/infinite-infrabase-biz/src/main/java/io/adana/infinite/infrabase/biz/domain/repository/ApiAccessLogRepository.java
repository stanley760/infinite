package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.framework.common.exception.AggregateNotFoundException;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.AccessLogId;
import java.util.List;
import java.util.Optional;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 17:46
 */
public interface ApiAccessLogRepository {

    Long save(ApiAccessLog accessLog);

    Optional<ApiAccessLog> findById(AccessLogId id);

    Boolean delete(ApiAccessLog log);

    Boolean deleteByIds(List<Long> ids);

    default ApiAccessLog findOrThrow(AccessLogId id) {
        return findById(id)
                .orElseThrow(() -> new AggregateNotFoundException("ApiAccessLog", id.getValue()));
    }
}
