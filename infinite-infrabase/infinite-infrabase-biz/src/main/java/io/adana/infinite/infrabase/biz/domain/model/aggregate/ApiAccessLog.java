package io.adana.infinite.infrabase.biz.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.AccessLogId;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.OperateInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.RequestContext;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.RequestInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.ResultInfo;
import io.adana.infinite.infrabase.biz.domain.model.valueobject.TimeProfile;
import lombok.Getter;

/**
 * API 访问日志聚合根
 *
 * <p>记录系统中所有 API 请求的访问信息，用于审计、排错和统计分析。 内部字段通过值对象分组，保持领域模型的语义内聚性：
 *
 * <ul>
 *   <li>{@link RequestInfo} — 请求内容（方法、URL、参数、响应）
 *   <li>{@link RequestContext} — 请求来源（IP、UA）
 *   <li>{@link OperateInfo} — 操作语义（模块、名称、分类）
 *   <li>{@link TimeProfile} — 时间画像（开始、结束、耗时）
 *   <li>{@link ResultInfo} — 执行结果（结果码、提示）
 * </ul>
 *
 * @author stanley
 */
@Getter
public class ApiAccessLog extends AggregateRoot {

    private AccessLogId logId;

    /** 链路追踪编号 */
    private String traceId;

    /** 用户编号 */
    private Long userId;

    /** 用户类型（枚举，参见 UserTypeEnum） */
    private Integer userType;

    /** 应用名（读取 spring.application.name） */
    private String applicationName;

    /** 请求信息 */
    private RequestInfo requestInfo;

    /** 响应结果 */
    private String responseBody;

    /** 请求上下文 */
    private RequestContext requestContext;

    /** 操作信息 */
    private OperateInfo operateInfo;

    /** 时间画像 */
    private TimeProfile timeProfile;

    /** 结果信息 */
    private ResultInfo resultInfo;

    /** 全参构造函数（供 MyBatis / MapStruct 等基础设施层反序列化使用） */
    public ApiAccessLog(
            AccessLogId logId,
            String traceId,
            Long userId,
            Integer userType,
            String applicationName,
            RequestInfo requestInfo,
            String responseBody,
            RequestContext requestContext,
            OperateInfo operateInfo,
            TimeProfile timeProfile,
            ResultInfo resultInfo) {
        super();
        this.logId = logId;
        this.traceId = traceId;
        this.userId = userId;
        this.userType = userType;
        this.applicationName = applicationName;
        this.requestInfo = requestInfo;
        this.responseBody = responseBody;
        this.requestContext = requestContext;
        this.operateInfo = operateInfo;
        this.timeProfile = timeProfile;
        this.resultInfo = resultInfo;
    }

    /**
     * 工厂方法：创建 API 访问日志聚合
     *
     * <p>接收值对象而非基本类型参数，确保领域规则在值对象构造时已校验完毕。 聚合层面只负责组装，不做散落的字段校验。
     *
     * @param traceId 链路追踪编号
     * @param userId 用户编号
     * @param userType 用户类型
     * @param applicationName 应用名
     * @param requestInfo 请求信息
     * @param requestContext 请求上下文
     * @param operateInfo 操作信息
     * @param timeProfile 时间画像
     * @param resultInfo 结果信息
     * @return 新建的 ApiAccessLog 实例
     */
    public static ApiAccessLog create(
            String traceId,
            Long userId,
            Integer userType,
            String applicationName,
            RequestInfo requestInfo,
            String responseBody,
            RequestContext requestContext,
            OperateInfo operateInfo,
            TimeProfile timeProfile,
            ResultInfo resultInfo) {
        return new ApiAccessLog(
                null,
                traceId,
                userId,
                userType,
                applicationName,
                requestInfo,
                responseBody,
                requestContext,
                operateInfo,
                timeProfile,
                resultInfo);
    }

    public static ApiAccessLog reconstitute(
            AccessLogId logId,
            String traceId,
            Long userId,
            Integer userType,
            String applicationName,
            RequestInfo requestInfo,
            String responseBody,
            RequestContext requestContext,
            OperateInfo operateInfo,
            TimeProfile timeProfile,
            ResultInfo resultInfo) {
        return new ApiAccessLog(
                logId,
                traceId,
                userId,
                userType,
                applicationName,
                requestInfo,
                responseBody,
                requestContext,
                operateInfo,
                timeProfile,
                resultInfo);
    }

    /**
     * 分配日志 ID（仅允许分配一次）
     *
     * @param logId 日志 ID 值对象
     */
    public void assignId(AccessLogId logId) {
        if (this.logId != null) {
            throw new IllegalStateException("AccessLogId already assigned");
        }
        this.logId = logId;
    }
}
