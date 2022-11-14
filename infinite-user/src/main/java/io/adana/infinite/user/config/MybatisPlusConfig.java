package io.adana.infinite.user.config;


import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * @author sakura
 */

@Configuration
@MapperScan("io.adana.infinite.user.mapper")
public class MybatisPlusConfig {


}
