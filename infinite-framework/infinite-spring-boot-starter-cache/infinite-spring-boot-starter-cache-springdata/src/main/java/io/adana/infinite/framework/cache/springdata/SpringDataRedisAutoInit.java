package io.adana.infinite.framework.cache.springdata;

import io.adana.infinite.framework.cache.common.config.init.ExternalCacheAutoInitialize;
import io.adana.infinite.framework.cache.core.builder.CacheBuilder;
import io.adana.infinite.framework.cache.core.builder.ExternalCacheBuilder;
import io.adana.infinite.framework.cache.core.constant.CacheConstant;
import io.adana.infinite.framework.cache.core.domain.ConfigProperty;
import io.adana.infinite.framework.cache.core.exception.CacheConfigException;
import io.adana.infinite.framework.cache.springdata.builder.RedisSpringDataCacheBuilder;
import java.util.List;
import java.util.Map;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.data.redis.connection.RedisConnectionFactory;

/**
 * @author stanley
 * @description:
 * @date 2026-03-04 15:42
 * @version 1.0
 */
public class SpringDataRedisAutoInit
        extends ExternalCacheAutoInitialize<RedisSpringDataCacheBuilder>
        implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    @Override
    public List<String> getCacheTypes() {
        return List.of(CacheConstant.SPRING_DATA);
    }

    @Override
    public CacheBuilder<RedisSpringDataCacheBuilder> initCache(
            ConfigProperty property, String prefix) {
        Map<String, RedisConnectionFactory> beans =
                applicationContext.getBeansOfType(RedisConnectionFactory.class);
        if (beans.isEmpty()) {
            throw new CacheConfigException("no RedisConnectionFactory in spring context");
        }
        RedisConnectionFactory factory = beans.values().iterator().next();
        if (beans.size() > 1) {
            String connectionFactoryName = property.getProperty("connectionFactory");
            if (connectionFactoryName == null) {
                throw new CacheConfigException(
                        "connectionFactory is required, because there is multiple RedisConnectionFactory in Spring context");
            }
            if (!beans.containsKey(connectionFactoryName)) {
                throw new CacheConfigException(
                        "there is no RedisConnectionFactory named "
                                + connectionFactoryName
                                + " in Spring context");
            }
            factory = beans.get(connectionFactoryName);
        }
        ExternalCacheBuilder<RedisSpringDataCacheBuilder> builder =
                RedisSpringDataCacheBuilder.newBuilder().connectionFactory(factory);
        parseGeneralConfig(builder, property);
        return builder;
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }
}
