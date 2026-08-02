package io.adana.infinite.system.domain.model.valueobject;

/**
 * 操作日志请求信息值对象
 *
 * <p>封装操作日志中 HTTP 请求的方式信息：请求方法和请求地址。 描述"通过什么方式触发的操作"。
 *
 * @author stanley
 */
public record OperateRequestInfo(
        /** 请求方法名（GET / POST / PUT / DELETE ...） */
        String requestMethod,
        /** 请求地址 */
        String requestUrl) {

    public OperateRequestInfo {
        if (requestMethod == null || requestMethod.isBlank()) {
            throw new IllegalArgumentException("请求方法名不能为空");
        }
        if (requestUrl == null || requestUrl.isBlank()) {
            throw new IllegalArgumentException("请求地址不能为空");
        }
    }
}
