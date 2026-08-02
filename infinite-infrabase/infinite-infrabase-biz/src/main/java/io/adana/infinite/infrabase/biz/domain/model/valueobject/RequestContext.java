package io.adana.infinite.infrabase.biz.domain.model.valueobject;

/**
 * 请求上下文值对象
 *
 * <p>封装发起请求的客户端环境信息：IP 和 User-Agent。 这两个字段在语义上始终成对出现，描述"谁从哪里来"。
 *
 * @author stanley
 */
public record RequestContext(
        /** 用户 IP */
        String userIp,
        /** 浏览器 UA */
        String userAgent) {

    public RequestContext {
        if (userIp == null || userIp.isBlank()) {
            throw new IllegalArgumentException("用户 IP 不能为空");
        }
        if (userAgent == null || userAgent.isBlank()) {
            throw new IllegalArgumentException("User-Agent 不能为空");
        }
    }
}
