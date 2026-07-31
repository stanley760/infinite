package io.adana.infinite.infrabase.biz.infrastucture.repository;

import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;
import io.adana.infinite.infrabase.biz.domain.repository.ApiAccessLogRepository;
import io.adana.infinite.infrabase.biz.infrastucture.mapper.ApiAccessLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 17:48
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class ApiAccessLogRespositoryImpl implements ApiAccessLogRepository {

    private final ApiAccessLogMapper apiAccessLogMapper;


    @Override
    public Long save(ApiAccessLog accessLog) {
        // todo
        return 0L;
    }
}
