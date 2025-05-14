package io.adana.infinite.framework.cache.config.redis;

import io.adana.infinite.framework.cache.config.condition.JedisCondition;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

/**
 * @author stanley
 * @description: configure jedis auto configuration
 * @datetime 2025-04-21 16:03
 * @version: 1.0
 */
@Configuration
@Conditional(JedisCondition.class)
public class JedisAutoConfiguration {
    //TODO: add jedis configuration here
}
