package io.adana.infinite.system.application.command.logger;

import io.adana.infinite.system.domain.model.aggregate.OperateLog;
import io.adana.infinite.system.domain.repository.OperateLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-30 11:20
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OperateLogCommandHandler {

    private final OperateLogRepository operateLogRepository;

    public Long handleCreate(OperateLogCreateCommand command) {
        OperateLog operateLog =
                OperateLog.create(
                        command.getTraceId(),
                        command.getUserId(),
                        command.getUserType(),
                        command.getType(),
                        command.getSubType(),
                        command.getBizId(),
                        command.getAction(),
                        command.getExtra(),
                        command.getRequestMethod(),
                        command.getRequestUrl(),
                        command.getUserIp(),
                        command.getUserAgent());
        operateLogRepository.save(operateLog);
        log.info("[handleCreate] operateLogId={}", operateLog.getLogId().getValue());
        return operateLog.getLogId().getValue();
    }
}
