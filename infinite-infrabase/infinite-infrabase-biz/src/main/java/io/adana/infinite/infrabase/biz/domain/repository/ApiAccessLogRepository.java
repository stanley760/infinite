package io.adana.infinite.infrabase.biz.domain.repository;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 17:46
 */
public interface ApiAccessLogRepository {

    Long save(ApiAccessLog accessLog);
}
