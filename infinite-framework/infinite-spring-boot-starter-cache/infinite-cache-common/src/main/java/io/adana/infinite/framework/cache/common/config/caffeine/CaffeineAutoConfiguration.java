package io.adana.infinite.framework.cache.common.config.caffeine;

import io.adana.infinite.framework.cache.common.config.init.AbstractCacheInitialize;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.condition.CaffeineCondition;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.domain.ConfigProperty;
import org.springframework.context.annotation.Conditional;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author stanley
 * @version v1.0
 * @description caffeine autoConfiguration class
 * @date 2025/05/07 10:57
 **/
@Component
@Conditional(CaffeineCondition.class)
public class CaffeineAutoConfiguration extends AbstractCacheInitialize<EmbeddedCacheBuilder> {
    @Override
    public List<String> getCacheTypes() {
        return List.of(CacheConstant.CAFFEINE);
    }

    @Override
    public CacheBuilder<EmbeddedCacheBuilder> initCache(ConfigProperty property, String prefix) {
        EmbeddedCacheBuilder cacheBuilder = new EmbeddedCacheBuilder().withCaffeine();
        parseGeneralConfig(cacheBuilder, property);

        return cacheBuilder.limit(Integer.parseInt(property.getProperty("limit", String.valueOf(CacheConstant.DEFAULT_LOCAL_LIMIT))));
    }
}
