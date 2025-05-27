package io.adana.infinite.framework.cache.redisson.redisson;

import io.adana.infinite.framework.cache.redisson.condition.RedissonCondition;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-14 14:17
 * @version: 1.0
 */
@Configuration
@Conditional(RedissonCondition.class)
public class RedissonAutoConfiguration {
    // TODO: 配置Redisson客户端
}
