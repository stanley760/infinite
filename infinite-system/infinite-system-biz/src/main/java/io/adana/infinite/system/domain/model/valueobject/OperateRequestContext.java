package io.adana.infinite.system.domain.model.valueobject;

/**
 * 操作日志请求上下文值对象
 *
 * <p>封装发起操作请求的客户端环境信息：IP 和 User-Agent。 描述"谁从哪里发起的操作"。
 *
 * @author stanley
 */
public record OperateRequestContext(
        /** 用户 IP */
        String userIp,
        /** 浏览器 UA */
        String userAgent) {

    public OperateRequestContext {
        if (userIp == null || userIp.isBlank()) {
            throw new IllegalArgumentException("用户 IP 不能为空");
        }
        if (userAgent == null || userAgent.isBlank()) {
            throw new IllegalArgumentException("浏览器 UA 不能为空");
        }
    }
}
