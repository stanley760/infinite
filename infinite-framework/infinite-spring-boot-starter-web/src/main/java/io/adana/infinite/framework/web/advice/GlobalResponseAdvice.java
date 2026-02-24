package io.adana.infinite.framework.web.advice;

import io.adana.infinite.framework.common.exception.BaseResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.util.Objects;

/**
 * @author sakura
 */
@RestControllerAdvice(basePackages = "io.adana.infinite")
public class GlobalResponseAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter methodParameter, Class<? extends HttpMessageConverter<?>> aClass) {
        // 可添加对应的校验，如添加标记排除的注解.
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter methodParameter, MediaType mediaType, Class<? extends HttpMessageConverter<?>> msgCoverter, ServerHttpRequest request, ServerHttpResponse response) {

        if (Objects.isNull(body)) {
            return BaseResponse.success();
        }
        // 提供响应返回包装类，如果是BaseReponse返回，则直接不再给数据嵌套一层.
        if (body instanceof BaseResponse) {
            return body;
        }
        return BaseResponse.success(body);
    }
}
