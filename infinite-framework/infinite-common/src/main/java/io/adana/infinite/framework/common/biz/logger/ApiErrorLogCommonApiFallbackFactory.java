package io.adana.infinite.framework.common.biz.logger;

import io.adana.infinite.framework.common.exception.ServerException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @description:
 * @datetime 2026-03-04 9:06
 * @version: 1.0
 */
@Component
public class ApiErrorLogCommonApiFallbackFactory implements FallbackFactory<ApiErrorLogCommonApi>{

    @Override
    public ApiErrorLogCommonApi create(Throwable cause) {
        return createDTO -> {
            throw new ServerException("创建 API 异常日志接口----服务降级: " + cause.getMessage(), cause);
        };
    }
}
