package io.adana.infinite.framework.common.system.logger;

import io.adana.infinite.framework.common.exception.ServerException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @description:
 * @datetime 2026-03-04 10:16
 * @version: 1.0
 */
@Component
public class OperateLogCommonApiFallbackFactory implements FallbackFactory<OperateLogCommonApi> {
    @Override
    public OperateLogCommonApi create(Throwable cause) {
        return dto -> {
            throw new ServerException("system服务 ---- 创建操作日志接口 ----服务降级: " + cause.getCause(), cause);
        };
    }
}
