package io.adana.infinite.security.config.operatelog;

import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
public class OperateLogRpcAutoConfiguration {

    @DubboReference
    private OperateLogCommonApi operateLogCommonApi;

    @Bean
    public OperateLogCommonApi operateLogCommonApi() {
        return operateLogCommonApi;
    }
}
