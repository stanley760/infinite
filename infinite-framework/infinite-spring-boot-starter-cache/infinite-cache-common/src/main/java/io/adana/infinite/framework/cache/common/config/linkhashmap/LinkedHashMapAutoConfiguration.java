package io.adana.infinite.framework.cache.common.config.linkhashmap;

import io.adana.infinite.framework.cache.common.config.init.AbstractCacheInitialize;
import io.adana.infinite.framework.cache.common.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.common.core.builder.EmbeddedCacheBuilder;
import io.adana.infinite.framework.cache.common.core.condition.LinkHashMapCondition;
import io.adana.infinite.framework.cache.common.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.common.core.domain.ConfigProperty;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * @author ywb
 * @description:
 * @datetime 2025-06-10 17:14
 * @version: 1.0
 */
@Configuration
@Conditional(LinkHashMapCondition.class)
public class LinkedHashMapAutoConfiguration extends AbstractCacheInitialize<EmbeddedCacheBuilder> {


    @Override
    public List<String> getCacheTypes() {
        return List.of(CacheConstant.LINKED_HASH_MAP);
    }

    @Override
    public CacheBuilder<EmbeddedCacheBuilder> initCache(ConfigProperty property, String prefix) {
        EmbeddedCacheBuilder builder = new EmbeddedCacheBuilder().withLinkedHashMap();;
        parseGeneralConfig(builder, property);
        return builder.limit(Integer.parseInt(property.getProperty("limit", String.valueOf(CacheConstant.DEFAULT_LOCAL_LIMIT))));
    }
}
