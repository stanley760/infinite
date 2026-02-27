package io.adana.infinite.security.config.operatelog;

import com.mzt.logapi.service.ILogRecordService;
import com.mzt.logapi.starter.annotation.EnableLogRecord;
import io.adana.infinite.security.service.operatelog.OperateLogRecordServiceImpl;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * @author stanley
 * @version v1.0
 * @description
 * @date 2026/02/26 11:29
 **/
@EnableLogRecord(tenant = "")
@AutoConfiguration
public class OperateLogConfiguration {

    @Bean
    @Primary
    public ILogRecordService iLogRecordService() {
        return new OperateLogRecordServiceImpl();
    }
}
