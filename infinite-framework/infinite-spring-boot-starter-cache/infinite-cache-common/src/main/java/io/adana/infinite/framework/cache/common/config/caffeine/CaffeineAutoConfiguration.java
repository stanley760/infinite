package io.adana.infinite.framework.cache.common.config.caffeine;

import io.adana.infinite.framework.cache.common.core.condition.CaffeineCondition;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Component;

/**
 * @author stanley
 * @version v1.0
 * @description caffeine autoConfiguration class
 * @date 2025/05/07 10:57
 **/
@Component
@Conditional(CaffeineCondition.class)
public class CaffeineAutoConfiguration {
    // TODO:   add caffeine configuration
}
