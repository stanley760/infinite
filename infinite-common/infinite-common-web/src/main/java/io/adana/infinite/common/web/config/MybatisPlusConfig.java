package io.adana.infinite.common.web.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author sakura
 */

@Configuration
@MapperScan({"io.adana.infinite.*.mapper", "io.adana.infinite.*.dao"})
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor innerInterceptor = new PaginationInnerInterceptor();
        // allow the max count which is 500.
        innerInterceptor.setMaxLimit(500L);

        interceptor.addInnerInterceptor(innerInterceptor);
        return interceptor;
    }
}
