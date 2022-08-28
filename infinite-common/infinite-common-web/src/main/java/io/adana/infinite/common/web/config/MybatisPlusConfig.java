package io.adana.infinite.common.web.config;

import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 功能描述：
 * <p>
 * mybatis-plus 插件配置类
 * </p>
 *
 * @author sakura
 * @date 2020-10-22 16:58
 */
@Configuration
@MapperScan("io.adana.infinite.*.dao")
public class MybatisPlusConfig {


    /**
     * mybatis-plus分页插件
     */
    @Bean
    public PaginationInnerInterceptor paginationInterceptor() {
        PaginationInnerInterceptor interceptor = new PaginationInnerInterceptor();
        // 设置最大单页数量
        interceptor.setMaxLimit(500L);
        return interceptor;
    }
}
