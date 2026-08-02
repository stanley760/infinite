package io.adana.infinite.system.application.command.logger;

import io.adana.infinite.system.domain.model.aggregate.OperateLog;
import io.adana.infinite.system.domain.model.valueobject.OperateDetail;
import io.adana.infinite.system.domain.model.valueobject.OperateRequestContext;
import io.adana.infinite.system.domain.model.valueobject.OperateRequestInfo;
import io.adana.infinite.system.domain.repository.OperateLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 操作日志命令处理器
 *
 * <p>负责将 Command（应用层 DTO）翻译为领域模型（值对象 + 聚合）， 是 CQRS 写链路中"应用层 → 领域层"的桥梁。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OperateLogCommandHandler {

    private final OperateLogRepository operateLogRepository;

    /**
     * 处理创建操作日志命令
     *
     * <p>转换流程：Command 基本类型 → 值对象 → 聚合根工厂方法
     *
     * <ol>
     *   <li>将 Command 中的基本类型字段组装为值对象（校验在值对象构造时完成）
     *   <li>调用聚合根工厂方法创建实例
     *   <li>持久化（ID 由 MyBatis-Flex definedId 生成器在 insert 时自动分配）
     * </ol>
     *
     * @param command 创建命令
     * @return 日志 ID
     */
    public Long handleCreate(OperateLogCreateCommand command) {
        // 1. Command → 值对象（校验逻辑内聚在值对象中）
        OperateDetail operateDetail =
                new OperateDetail(
                        command.getType(),
                        command.getSubType(),
                        command.getBizId(),
                        command.getAction(),
                        command.getExtra());

        OperateRequestInfo requestInfo =
                new OperateRequestInfo(command.getRequestMethod(), command.getRequestUrl());

        OperateRequestContext requestContext =
                new OperateRequestContext(command.getUserIp(), command.getUserAgent());

        // 2. 值对象 → 聚合根（工厂方法只做组装，不做散落校验）
        OperateLog operateLog =
                OperateLog.create(
                        command.getTraceId(),
                        command.getUserId(),
                        command.getUserType(),
                        operateDetail,
                        requestInfo,
                        requestContext);

        // 3. 持久化
        operateLogRepository.save(operateLog);
        log.info("[handleCreate] operateLogId={}", operateLog.getLogId().getValue());
        return operateLog.getLogId().getValue();
    }
}
