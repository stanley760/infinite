package io.adana.infinite.infrabase.biz.application.command.logger.error;

import com.mybatisflex.core.paginate.Page;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.infrabase.api.domain.dto.ApiErrorLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiErrorLogPageQuery;
import io.adana.infinite.infrabase.biz.infrastructure.converter.ApiErrorLogConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.ApiErrorLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiErrorLogEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-11 15:31
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiErrorLogQueryHandler {

    private final ApiErrorLogMapper apiErrorLogMapper;

    private final ApiErrorLogConverter apiErrorLogConverter;

    public PageResult<ApiErrorLogResponse> handlePage(ApiErrorLogPageQuery query) {
        Page<ApiErrorLogEntity> page = apiErrorLogMapper.findPage(query);
        return PageResult.of(page, apiErrorLogConverter::toResponse);
    }


}
