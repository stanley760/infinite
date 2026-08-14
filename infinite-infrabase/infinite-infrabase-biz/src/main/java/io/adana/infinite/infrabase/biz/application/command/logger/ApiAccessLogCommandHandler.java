package io.adana.infinite.infrabase.biz.application.command.logger;

import com.mybatisflex.core.paginate.Page;
import io.adana.infinite.framework.common.domain.po.PageResult;
import io.adana.infinite.framework.common.exception.Asserts;
import io.adana.infinite.infrabase.api.domain.dto.ApiAccessLogResponse;
import io.adana.infinite.infrabase.api.domain.dto.query.ApiAccessLogPageQuery;
import io.adana.infinite.infrabase.biz.common.exception.ApiAccessLogException;
import io.adana.infinite.infrabase.biz.domain.model.aggregate.ApiAccessLog;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.*;
import io.adana.infinite.infrabase.biz.domain.repository.ApiAccessLogRepository;
import io.adana.infinite.infrabase.biz.infrastructure.converter.ApiAccessLogConverter;
import io.adana.infinite.infrabase.biz.infrastructure.mapper.ApiAccessLogMapper;
import io.adana.infinite.infrabase.biz.infrastructure.persistence.po.ApiAccessLogEntity;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * API 访问日志命令处理器
 *
 * <p>负责将 Command（应用层 DTO）翻译为领域模型（值对象 + 聚合）， 是 CQRS 写链路中"应用层 → 领域层"的桥梁。
 *
 * @author stanley
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiAccessLogCommandHandler {

    private final ApiAccessLogRepository apiAccessLogRepository;

    private final ApiAccessLogMapper apiAccessLogMapper;

    private final ApiAccessLogConverter apiAccessLogConverter;

    /**
     * 处理创建 API 访问日志命令
     *
     * <p>转换流程：Command 基本类型 → 值对象 → 聚合根工厂方法
     *
     * <ol>
     *   <li>将 Command 中的基本类型字段组装为值对象（校验在值对象构造时完成）
     *   <li>调用聚合根工厂方法创建实例
     *   <li>持久化（ID 由 MyBatis-Flex definedId 生成器在 insert 时自动分配）
     * </ol>
     *
     * @param cmd 创建命令
     * @return 日志 ID
     */
    public Long handleCreate(ApiAccessLogCreateCommand cmd) {
        // 1. Command → 值对象（校验逻辑内聚在值对象中）
        RequestInfo requestInfo =
                new RequestInfo(
                        cmd.getRequestMethod(), cmd.getRequestUrl(), cmd.getRequestParams());
        String responseBody = cmd.getResponseBody();
        RequestContext requestContext = new RequestContext(cmd.getUserIp(), cmd.getUserAgent());

        OperateInfo operateInfo =
                new OperateInfo(cmd.getOperateModule(), cmd.getOperateName(), cmd.getOperateType());

        TimeProfile timeProfile =
                new TimeProfile(cmd.getBeginTime(), cmd.getEndTime(), cmd.getDuration());

        ResultInfo resultInfo = new ResultInfo(cmd.getResultCode(), cmd.getResultMsg());

        // 2. 值对象 → 聚合根（工厂方法只做组装，不做散落校验）
        ApiAccessLog accessLog =
                ApiAccessLog.create(
                        cmd.getTraceId(),
                        cmd.getUserId(),
                        cmd.getUserType(),
                        cmd.getApplicationName(),
                        requestInfo,
                        responseBody,
                        requestContext,
                        operateInfo,
                        timeProfile,
                        resultInfo);
        return apiAccessLogRepository.save(accessLog);
    }

    /**
     * 删除访问日志（单条/批量统一入口）
     *
     * @param command 删除命令
     * @return 是否删除成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean handleDelete(ApiAccessLogDeleteCommand command) {
        Asserts.error(
                command.getLogId() == null && command.getLogIds().isEmpty(),
                ApiAccessLogException.ID_OR_IDS_NOT_EMPTY);

        if (command.getLogId() == null && !command.getLogIds().isEmpty()) {
            return doBatchDelete(command.getLogIds());
        } else if (command.getLogId() != null) {
            return doDelete(command.getLogId());
        } else {
            return false;
        }
    }

    private Boolean doDelete(Long logId) {
        ApiAccessLog apiLog = apiAccessLogRepository.findOrThrow(new AccessLogId(logId));
        apiLog.delete();
        return apiAccessLogRepository.delete(apiLog);
    }

    private Boolean doBatchDelete(List<Long> logIds) {
        if (logIds == null || logIds.isEmpty()) {
            return false;
        }
        List<Long> ids = logIds.stream().filter(Objects::nonNull).toList();
        if (ids.isEmpty()) {
            return false;
        }
        return apiAccessLogRepository.deleteByIds(logIds);
    }

    public PageResult<ApiAccessLogResponse> handlePage(ApiAccessLogPageQuery query) {
        Page<ApiAccessLogEntity> page = apiAccessLogMapper.findPage(query);
        return PageResult.of(page, apiAccessLogConverter::toResponse);
    }
}
