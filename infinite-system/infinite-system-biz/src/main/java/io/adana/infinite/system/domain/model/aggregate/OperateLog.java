package io.adana.infinite.system.domain.model.aggregate;

import io.adana.infinite.framework.web.domain.aggregate.AggregateRoot;
import io.adana.infinite.system.domain.model.valueobject.OperateDetail;
import io.adana.infinite.system.domain.model.valueobject.OperateLogId;
import io.adana.infinite.system.domain.model.valueobject.OperateRequestContext;
import io.adana.infinite.system.domain.model.valueobject.OperateRequestInfo;
import lombok.Getter;

/**
 * 操作日志聚合根
 *
 * <p>记录系统中业务操作的审计日志，用于追溯"谁在什么时候做了什么"。 内部字段通过值对象分组，保持领域模型的语义内聚性：
 *
 * <ul>
 *   <li>{@link OperateDetail} — 操作业务语义（类型、名称、业务ID、内容、扩展）
 *   <li>{@link OperateRequestInfo} — 请求方式（方法、地址）
 *   <li>{@link OperateRequestContext} — 请求来源（IP、UA）
 * </ul>
 *
 * @author stanley
 */
@Getter
public class OperateLog extends AggregateRoot {

    private OperateLogId logId;

    /** 链路追踪编号 */
    private String traceId;

    /** 用户编号 */
    private Long userId;

    /** 用户类型（枚举，参见 UserTypeEnum） */
    private Integer userType;

    /** 操作详情 */
    private OperateDetail operateDetail;

    /** 请求信息 */
    private OperateRequestInfo requestInfo;

    /** 请求上下文 */
    private OperateRequestContext requestContext;

    /** 全参构造函数（供基础设施层反序列化使用） */
    private OperateLog(
            OperateLogId logId,
            String traceId,
            Long userId,
            Integer userType,
            OperateDetail operateDetail,
            OperateRequestInfo requestInfo,
            OperateRequestContext requestContext) {
        super();
        this.logId = logId;
        this.traceId = traceId;
        this.userId = userId;
        this.userType = userType;
        this.operateDetail = operateDetail;
        this.requestInfo = requestInfo;
        this.requestContext = requestContext;
    }

    /**
     * 工厂方法：创建操作日志聚合
     *
     * <p>接收值对象而非基本类型参数，确保领域规则在值对象构造时已校验完毕。 聚合层面只负责组装，不做散落的字段校验。
     *
     * @param traceId 链路追踪编号
     * @param userId 用户编号
     * @param userType 用户类型
     * @param operateDetail 操作详情
     * @param requestInfo 请求信息
     * @param requestContext 请求上下文
     * @return 新建的 OperateLog 实例
     */
    public static OperateLog create(
            String traceId,
            Long userId,
            Integer userType,
            OperateDetail operateDetail,
            OperateRequestInfo requestInfo,
            OperateRequestContext requestContext) {
        return new OperateLog(
                null, traceId, userId, userType, operateDetail, requestInfo, requestContext);
    }

    /**
     * 分配日志 ID（仅允许分配一次）
     *
     * @param logId 日志 ID 值对象
     */
    public void assignId(OperateLogId logId) {
        if (this.logId != null) {
            throw new IllegalStateException("OperateLogId already assigned");
        }
        this.logId = logId;
    }
}
