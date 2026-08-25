package io.adana.infinite.infrabase.api.loginlog;

import io.adana.infinite.framework.common.utils.TraceUtils;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录日志 Kafka 消息
 *
 * <p>由 system-biz 的 {@code LoginLogCommandHandler} 在登录成功/失败后异步发送至 Kafka， 由 infrabase 的 {@code
 * LoginLogConsumer} 消费并持久化到 {@code t_infra_login_log}。
 *
 * <p>异步设计：登录主流程不阻塞于日志落库，日志写入失败不影响登录。 trace-id 由 Kafka 框架通过 header 自动传播。
 *
 * @author stanley
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginLogMessage implements Serializable {

    /** 业务键（用户名，用于 Kafka 分区路由） */
    private String key;

    /** 消息来源 */
    @Builder.Default private String source = "system";

    /** 跟踪 ID（由 Kafka 框架 header 传播，此处仅做记录） */
    @Builder.Default private String traceId = TraceUtils.getTraceId();

    /** 用户编号（登录失败可能为 null） */
    private Long userId;

    /** 用户类型（1=会员, 2=管理员） */
    private Integer userType;

    /** 用户名（登录账号/手机号） */
    private String username;

    /** 登录方式（100=密码, 101=短信, 102=社交） */
    private Integer logType;

    /** 登录结果（true=成功, false=失败） */
    private Boolean success;

    /** 失败原因（成功时为 null） */
    private String failReason;

    /** 客户端 IP */
    private String clientIp;

    /** User-Agent */
    private String userAgent;

    /** 登录时间 */
    private LocalDateTime loginTime;
}
