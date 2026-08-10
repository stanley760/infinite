package io.adana.infinite.security.config.operatelog;

import com.mzt.logapi.service.ILogRecordService;
import io.adana.infinite.framework.common.domain.consts.RpcConstant;
import io.adana.infinite.framework.common.system.logger.OperateLogCommonApi;
import io.adana.infinite.security.service.operatelog.OperateLogRecordServiceImpl;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * @author stanley
 * @version v1.0
 * @date 2026/02/26 11:29
 */
@AutoConfiguration
public class OperateLogConfiguration {

    @DubboReference(version = RpcConstant.SYSTEM_VERSION, group = RpcConstant.SYSTEM_GROUP)
    private OperateLogCommonApi operateLogCommonApi;

    @Bean
    public OperateLogCommonApi operateLogCommonApi() {
        return operateLogCommonApi;
    }

    @Bean
    @Primary
    public ILogRecordService iLogRecordService() {
        return new OperateLogRecordServiceImpl();
    }
}
