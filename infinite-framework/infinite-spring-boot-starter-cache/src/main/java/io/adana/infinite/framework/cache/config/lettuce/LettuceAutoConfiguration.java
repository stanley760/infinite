package io.adana.infinite.framework.cache.config.lettuce;

import io.adana.infinite.framework.cache.config.condition.LettuceCondition;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

/**
 * @author stanley
 * @description:
 * @datetime 2025-05-14 17:39
 * @version: 1.0
 */
@Configuration
@Conditional(LettuceCondition.class)
public class LettuceAutoConfiguration {
}
