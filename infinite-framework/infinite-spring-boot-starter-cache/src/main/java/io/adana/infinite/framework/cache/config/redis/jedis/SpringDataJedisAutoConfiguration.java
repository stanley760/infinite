package io.adana.infinite.framework.cache.config.redis.jedis;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

/**
 * @author stanley
 * @description: configure jedis auto configuration
 * @datetime 2025-04-21 16:03
 * @version: 1.0
 */
@Configuration
@ConditionalOnProperty(prefix = "spring.redis", name = "type", havingValue = "jedis")
public class SpringDataJedisAutoConfiguration {

}
