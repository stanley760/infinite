package io.adana.infinite.framework.cache.redisson;

import io.adana.infinite.framework.cache.redisson.condition.RedissonCondition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Conditional;

/**
 * @author stanley
 * @version v1.0
 * @description cache initializing autoConfiguration class.
 * @date 2025/05/07 10:28
 **/
@AutoConfiguration
@Conditional(RedissonCondition.class)
public class RedissonCacheAutoConfiguration {

    @Bean
    public RedissonCacheAutoInit redissonCacheAutoInit() {
        return new RedissonCacheAutoInit();
    }
}
