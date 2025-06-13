package io.adana.infinite.framework.cache.lettuce;

import io.adana.infinite.framework.cache.lettuce.condition.LettuceCondition;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Conditional;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-13 16:09
 * @version: 1.0
 */
@AutoConfiguration
@Conditional(LettuceCondition.class)
public class LettuceCacheAutoConfiguration {
}
