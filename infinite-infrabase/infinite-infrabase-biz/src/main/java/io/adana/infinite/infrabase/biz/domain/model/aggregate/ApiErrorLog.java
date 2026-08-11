package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.*;
import lombok.Getter;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-08-10 17:32
 */
@Getter
public class ApiErrorLog extends AggregateRoot {

    private ErrorLogId errorId;

    /**
     * 用户编号
     */
    private Long userId;

    /**
     * 链路追踪编号
     */
    private String traceId;

    /**
     * 用户类型（枚举，参见 UserTypeEnum）
     */
    private Integer userType;

    /**
     * 应用名（读取 spring.application.name）
     */
    private String applicationName;

    /**
     * 请求信息
     */
    private RequestInfo requestInfo;

    /**
     * 请求上下文
     */
    private RequestContext requestContext;
    /**
     * 异常
     */
    private ExceptionInfo exceptionInfo;
    /**
     * 处理状态、时间、用户编号
     */
    private ProcessInfo processInfo;

    public ApiErrorLog(
            ErrorLogId errorId,
            String traceId,
            Long userId,
            Integer userType,
            String applicationName,
            RequestInfo requestInfo,
            RequestContext requestContext,
            ExceptionInfo exceptionInfo,
            ProcessInfo processInfo) {
        super();
        this.errorId = errorId;
        this.traceId = traceId;
        this.userId = userId;
        this.userType = userType;
        this.applicationName = applicationName;
        this.requestInfo = requestInfo;
        this.requestContext = requestContext;
        this.exceptionInfo = exceptionInfo;
        this.processInfo = processInfo;
    }

    public static ApiErrorLog create(String traceId,
                                     Long userId,
                                     Integer userType,
                                     String applicationName,
                                     RequestInfo requestInfo,
                                     RequestContext requestContext,
                                     ExceptionInfo exceptionInfo,
                                     ProcessInfo processInfo) {
        return new ApiErrorLog(null, traceId,
                userId,
                userType,
                applicationName,
                requestInfo,
                requestContext,
                exceptionInfo,
                processInfo);
    }

    public static ApiErrorLog reconstitute(
            ErrorLogId errorId,
            String traceId,
            Long userId,
            Integer userType,
            String applicationName,
            RequestInfo requestInfo,
            RequestContext requestContext,
            ExceptionInfo exceptionInfo,
            ProcessInfo processInfo) {
        return new ApiErrorLog(errorId, traceId,
                userId,
                userType,
                applicationName,
                requestInfo,
                requestContext,
                exceptionInfo,
                processInfo);
    }

    public void assignId(ErrorLogId errorId) {
        if (this.errorId != null) {
            throw new IllegalStateException("AccessLogId already assigned");
        }
        this.errorId = errorId;
    }
}
