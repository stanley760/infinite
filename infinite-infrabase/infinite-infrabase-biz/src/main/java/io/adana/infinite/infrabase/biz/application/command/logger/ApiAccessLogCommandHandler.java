package io.adana.infinite.infrabase.biz.application.command.logger;

import io.adana.infinite.infrabase.biz.domain.repository.ApiAccessLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 16:03
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiAccessLogCommandHandler {

    private final ApiAccessLogRepository apiAccessLogRepository;


}
