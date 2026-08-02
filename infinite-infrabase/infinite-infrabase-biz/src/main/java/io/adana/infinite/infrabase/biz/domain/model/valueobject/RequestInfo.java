package io.adana.infinite.infrabase.biz.domain.model.valueobject;

/**
 * 请求信息值对象
 *
 * <p>封装 HTTP 请求相关的核心数据：方法、URL、参数、响应体。 将原本散落在聚合根中的 4 个基本类型字段收敛为一个内聚的值对象。
 *
 * @author stanley
 */
public record RequestInfo(
        /** 请求方法名（GET / POST / PUT / DELETE ...） */
        String requestMethod,
        /** 访问地址 */
        String requestUrl,
        /** 请求参数（query string 或 request body） */
        String requestParams,
        /** 响应结果 */
        String responseBody) {

    /** {@link #requestParams} 的最大长度 */
    public static final int REQUEST_PARAMS_MAX_LENGTH = 8000;

    public RequestInfo {
        if (requestMethod == null || requestMethod.isBlank()) {
            throw new IllegalArgumentException("请求方法不能为空");
        }
        if (requestUrl == null || requestUrl.isBlank()) {
            throw new IllegalArgumentException("访问地址不能为空");
        }
        if (requestParams != null && requestParams.length() > REQUEST_PARAMS_MAX_LENGTH) {
            throw new IllegalArgumentException("请求参数长度不能超过 " + REQUEST_PARAMS_MAX_LENGTH + " 字符");
        }
    }
}
