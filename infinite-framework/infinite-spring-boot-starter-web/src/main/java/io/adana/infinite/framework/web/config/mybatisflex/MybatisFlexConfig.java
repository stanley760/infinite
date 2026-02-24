package io.adana.infinite.framework.web.config.mybatisflex;

import com.mybatisflex.core.FlexGlobalConfig;
import com.mybatisflex.spring.boot.MyBatisFlexCustomizer;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * @author ywb
 * @description: mybatis-flex configuration
 * @datetime 2023-11-09 16:48
 * @version: 1.0
 */
@Configuration
@MapperScan({"io.adana.infinite.*.mapper", "io.adana.infinite.*.dao"})
@EnableTransactionManagement
public class MybatisFlexConfig implements MyBatisFlexCustomizer {

    @Override
    public void customize(FlexGlobalConfig flexGlobalConfig) {

    }
}
