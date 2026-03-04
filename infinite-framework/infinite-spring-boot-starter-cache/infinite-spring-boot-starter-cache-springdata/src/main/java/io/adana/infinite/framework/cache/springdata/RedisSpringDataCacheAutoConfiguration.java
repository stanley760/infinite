package io.adana.infinite.framework.cache.springdata;

import io.adana.infinite.framework.cache.springdata.condition.RedisSpringDataCondition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;

/**
 * @author stanley
 * @description:
 * @datetime 2026-03-04 15:26
 * @version: 1.0
 */
@AutoConfiguration
@Conditional(RedisSpringDataCondition.class)
public class RedisSpringDataCacheAutoConfiguration{
    @Bean
    public SpringDataRedisAutoInit springDataRedisAutoInit() {
        return new SpringDataRedisAutoInit();
    }
}
