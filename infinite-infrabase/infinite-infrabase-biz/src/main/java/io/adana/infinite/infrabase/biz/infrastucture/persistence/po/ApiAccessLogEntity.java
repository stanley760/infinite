package io.adana.infinite.infrabase.biz.infrastucture.persistence.po;

import com.mybatisflex.annotation.Table;
import io.adana.infinite.framework.mybatisflex.domain.TenantBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @author stanley
 * @version 1.0
 * @date 2026-07-31 23:11
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
@Table(value = "t_api_access_log", schema = "infinite")
public class ApiAccessLogEntity extends TenantBaseEntity<ApiAccessLogEntity> {

    /**
     * 链路追踪编号
     * <p>
     * 一般来说，通过链路追踪编号，可以将访问日志，错误日志，链路追踪日志，logger 打印日志等，结合在一起，从而进行排错。
     */
    private String traceId;
    /**
     * 用户编号
     */
    private Long userId;
    /**
     * 用户类型
     * <p>
     * 枚举 {@link io.adana.infinite.framework.common.domain.enums.UserTypeEnum}
     */
    private Integer userType;
    /**
     * 应用名
     * <p>
     * 目前读取 `spring.application.name` 配置项
     */
    private String applicationName;

    // ========== 请求相关字段 ==========

    /**
     * 请求方法名
     */
    private String requestMethod;
    /**
     * 访问地址
     */
    private String requestUrl;
    /**
     * 请求参数
     * <p>
     * query: Query String
     * body: Quest Body
     */
    private String requestParams;
    /**
     * 响应结果
     */
    private String responseBody;
    /**
     * 用户 IP
     */
    private String userIp;
    /**
     * 浏览器 UA
     */
    private String userAgent;

    // ========== 执行相关字段 ==========

    /**
     * 操作模块
     */
    private String operateModule;
    /**
     * 操作名
     */
    private String operateName;
    /**
     * 操作分类
     * <p>
     * 枚举 {@link io.adana.infinite.framework.web.domain.enums.OperateTypeEnum}
     */
    private Integer operateType;

    /**
     * 开始请求时间
     */
    private LocalDateTime beginTime;
    /**
     * 结束请求时间
     */
    private LocalDateTime endTime;
    /**
     * 执行时长，单位：毫秒
     */
    private Integer duration;

    /**
     * 结果码
     * <p>
     * 目前使用的 {@link io.adana.infinite.framework.common.exception.BaseResponse#getCode()} 属性
     */
    private Integer resultCode;
    /**
     * 结果提示
     * <p>
     * 目前使用的 {@link io.adana.infinite.framework.common.exception.BaseResponse#getMsg()} 属性
     */
    private String resultMsg;
}
