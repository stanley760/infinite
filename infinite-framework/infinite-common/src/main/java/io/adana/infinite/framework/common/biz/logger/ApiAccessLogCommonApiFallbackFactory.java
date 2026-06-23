package io.adana.infinite.framework.common.biz.logger;

import io.adana.infinite.framework.common.exception.ServerException;
import org.springframework.cloud.openfeign.FallbackFactory;

/**
 * @author stanley
 * @description: defined FallbackFactory.
 * @date 2026-03-04 9:29
 * @version 1.0
 */
public class ApiAccessLogCommonApiFallbackFactory
        implements FallbackFactory<ApiAccessLogCommonApi> {
    @Override
    public ApiAccessLogCommonApi create(Throwable cause) {
        return createDTO -> {
            throw new ServerException("创建 API 访问日志接口----降级:" + cause.getMessage(), cause);
        };
    }
}
